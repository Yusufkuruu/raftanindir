package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.BulusmaBilgisi;
import tr.edu.gazi.raftanindir.dto.Yanitlar.IslemSatiri;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.ortak.Metin;
import tr.edu.gazi.raftanindir.varlik.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** UC06 Teslim Buluşması Planla, teslim onayı ve UC07 Satıcı Değerlendir. */
@Service
public class IslemServisi {
    private static final DateTimeFormatter ZAMAN = DateTimeFormatter.ofPattern("d MMMM EEEE HH:mm", Locale.forLanguageTag("tr"))
            .withZone(ZoneId.of("Europe/Istanbul"));

    private final IslemDepo islemler;
    private final BulusmaDepo bulusmalar;
    private final DegerlendirmeDepo degerlendirmeler;
    private final TalepDepo talepler;
    private final KullaniciDepo kullanicilar;
    private final IlanServisi ilanServisi;
    private final BildirimServisi bildirim;

    public IslemServisi(IslemDepo islemler, BulusmaDepo bulusmalar, DegerlendirmeDepo degerlendirmeler, TalepDepo talepler,
                        KullaniciDepo kullanicilar, IlanServisi ilanServisi, BildirimServisi bildirim) {
        this.islemler = islemler;
        this.bulusmalar = bulusmalar;
        this.degerlendirmeler = degerlendirmeler;
        this.talepler = talepler;
        this.kullanicilar = kullanicilar;
        this.ilanServisi = ilanServisi;
        this.bildirim = bildirim;
    }

    private Islem kilitliIslem(Long islemId) {
        var kimlik = islemler.ilanKimlikleri(islemId);
        if (kimlik.isEmpty()) throw IsKuraliHatasi.bulunamadi("Teslim kaydı bulunamadı.");
        ilanServisi.kilitle((Long) kimlik.get(0)[0], (Long) kimlik.get(0)[1]);
        return islemler.findById(islemId).orElseThrow();
    }

    private static boolean satici(Islem i, Long kisi) {
        return i.getIlan().getSatici().getKullaniciId().equals(kisi);
    }

    private static Kullanici karsiTaraf(Islem i, Long kisi) {
        return satici(i, kisi) ? i.getTeklif().getAlici() : i.getIlan().getSatici();
    }

    private Islem surenIslem(Long kisi, Long islemId) {
        Islem i = kilitliIslem(islemId);
        tarafMi(i, kisi);
        if (i.getDurum() != Islem.Durum.DEVAM) throw IsKuraliHatasi.cakisma("Bu teslim artık sürmüyor.");
        return i;
    }

    private static void tarafMi(Islem i, Long kisi) {
        if (!satici(i, kisi) && !i.getTeklif().getAlici().getKullaniciId().equals(kisi)) {
            throw IsKuraliHatasi.yetkisiz("Bu teslimin tarafı değilsin.");
        }
    }

    // ---- UC06 ----

    @Transactional
    public void bulusmaOner(Long kisi, Long islemId, Istekler.Bulusma istek) {
        Islem i = surenIslem(kisi, islemId);
        if (istek.zamani().isAfter(i.getRezerveBitis())) {
            throw IsKuraliHatasi.gecersiz("Kitap " + ZAMAN.format(i.getRezerveBitis()) + " tarihine kadar ayrıldı. Daha erken bir zaman seç.");
        }
        var b = bulusmalar.findByIslem_IslemId(islemId).orElseGet(Bulusma::new);
        b.setIslem(i);
        b.setOneren(kullanicilar.getReferenceById(kisi));
        b.setYer(istek.yer().trim());
        b.setZamani(istek.zamani());
        b.setDurum(Bulusma.Durum.ONERILDI);
        bulusmalar.save(b);
        bildirim.bildirimGonder(karsiTaraf(i, kisi), Bildirim.Tur.BULUSMA,
                "\"" + i.getIlan().getKitap().getAd() + "\" için buluşma önerildi: " + b.getYer() + ", " + ZAMAN.format(b.getZamani()), "/teslimler");
    }

    @Transactional
    public void bulusmaYanitla(Long kisi, Long islemId, boolean onay) {
        Islem i = surenIslem(kisi, islemId);
        var b = bulusmalar.findByIslem_IslemId(islemId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Buluşma önerisi yok."));
        if (b.getDurum() != Bulusma.Durum.ONERILDI) throw IsKuraliHatasi.cakisma("Bu öneri zaten yanıtlandı.");
        if (b.getOneren().getKullaniciId().equals(kisi)) throw IsKuraliHatasi.yetkisiz("Kendi önerini yanıtlayamazsın, karşı tarafı bekle.");
        b.setDurum(onay ? Bulusma.Durum.ONAYLANDI : Bulusma.Durum.REDDEDILDI);
        bildirim.bildirimGonder(b.getOneren(), Bildirim.Tur.BULUSMA,
                "\"" + i.getIlan().getKitap().getAd() + "\" buluşma önerin " + (onay ? "onaylandı: " + b.getYer() + ", " + ZAMAN.format(b.getZamani())
                        : "reddedildi. Yeni bir zaman öner."), "/teslimler");
    }

    // ---- Teslim ----

    /** İki taraf da onaylayınca işlem tamamlanır: Rezerve -> Kapandı (teslim onaylandı) */
    @Transactional
    public void teslimOnayla(Long kisi, Long islemId) {
        Islem i = surenIslem(kisi, islemId);
        boolean saticiyim = satici(i, kisi);
        if (saticiyim ? i.isSaticiOnay() : i.isAliciOnay()) throw IsKuraliHatasi.cakisma("Teslimi zaten onayladın.");
        if (saticiyim) i.setSaticiOnay(true);
        else i.setAliciOnay(true);
        String kitap = "\"" + i.getIlan().getKitap().getAd() + "\"";
        if (!i.isAliciOnay() || !i.isSaticiOnay()) {
            bildirim.bildirimGonder(karsiTaraf(i, kisi), Bildirim.Tur.ISLEM, kitap + " teslimini karşı taraf onayladı. Sen de onayla.", "/teslimler");
            return;
        }
        i.setDurum(Islem.Durum.TAMAMLANDI);
        i.setTamamlanma(Instant.now());
        Ilan takas = i.getTeklif().getTakasIlani();
        ilanServisi.kapat(i.getIlan());
        talebiKarsila(i.getTeklif().getAlici(), i.getIlan().getKitap());
        if (takas != null) {
            ilanServisi.kapat(takas);
            talebiKarsila(i.getIlan().getSatici(), takas.getKitap());
        }
        bildirim.bildirimGonder(i.getTeklif().getAlici(), Bildirim.Tur.ISLEM, kitap + " teslimi tamamlandı. Satıcıyı değerlendirebilirsin.", "/teslimler");
        bildirim.bildirimGonder(i.getIlan().getSatici(), Bildirim.Tur.ISLEM, kitap + " teslimi tamamlandı.", "/teslimler");
    }

    private void talebiKarsila(Kullanici k, Kitap kitap) {
        talepler.findByKullanici_KullaniciIdAndKitap_KitapIdAndDurum(k.getKullaniciId(), kitap.getKitapId(), Talep.Durum.ACIK)
                .ifPresent(t -> t.setDurum(Talep.Durum.KARSILANDI));
    }

    /** Rezerve -> Yayında (iptal edildi) */
    @Transactional
    public void iptal(Long kisi, Long islemId) {
        Islem i = surenIslem(kisi, islemId);
        iptalEt(i);
        bildirim.bildirimGonder(karsiTaraf(i, kisi), Bildirim.Tur.ISLEM,
                "\"" + i.getIlan().getKitap().getAd() + "\" teslimi karşı taraf iptal etti. İlan yeniden yayında.", "/teslimler");
    }

    private void iptalEt(Islem i) {
        i.setDurum(Islem.Durum.IPTAL);
        ilanServisi.yayinaDondur(i.getIlan());
        if (i.getTeklif().getTakasIlani() != null) {
            ilanServisi.yayinaDondur(i.getTeklif().getTakasIlani());
            // Takas ilanı da yayına dönünce, her iki ilana bağlı askıdaki teklifler yeniden değerlendirilir
            if (i.getIlan().getDurum() == Ilan.Durum.YAYINDA) ilanServisi.yayinaDondur(i.getIlan());
        }
    }

    @Transactional(readOnly = true)
    public List<Long> suresiGecenler() {
        return islemler.suresiGecenler(Instant.now());
    }

    /** Rezerve -> Yayında (7 gün doldu) */
    @Transactional
    public void suresiDoldu(Long islemId) {
        Islem i = kilitliIslem(islemId);
        if (i.getDurum() != Islem.Durum.DEVAM || i.getRezerveBitis().isAfter(Instant.now())) return;
        iptalEt(i);
        String metin = "\"" + i.getIlan().getKitap().getAd() + "\" süresi içinde teslim edilmedi. Ayırma kalktı, ilan yeniden yayında.";
        bildirim.bildirimGonder(i.getTeklif().getAlici(), Bildirim.Tur.ISLEM, metin, "/teslimler");
        bildirim.bildirimGonder(i.getIlan().getSatici(), Bildirim.Tur.ISLEM, metin, "/teslimler");
    }

    // ---- UC07 ----

    @Transactional
    public void degerlendir(Long aliciId, Long islemId, Istekler.Degerlendirme istek) {
        Islem i = kilitliIslem(islemId);
        if (!i.getTeklif().getAlici().getKullaniciId().equals(aliciId)) throw IsKuraliHatasi.yetkisiz("Satıcıyı yalnızca alıcı değerlendirebilir.");
        if (i.getDurum() != Islem.Durum.TAMAMLANDI) throw IsKuraliHatasi.cakisma("Değerlendirme teslim tamamlanınca yapılır.");
        if (degerlendirmeler.existsByIslem_IslemId(islemId)) throw IsKuraliHatasi.cakisma("Bu teslimi zaten değerlendirdin.");
        var d = new Degerlendirme();
        d.setIslem(i);
        d.setSatici(i.getIlan().getSatici());
        d.setPuan(istek.puan());
        d.setYorum(Metin.bosIseNull(istek.yorum()));
        degerlendirmeler.save(d);
    }

    @Transactional(readOnly = true)
    public List<IslemSatiri> listele(Long kisi) {
        var liste = islemler.kisininIslemleri(kisi);
        var idler = liste.stream().map(Islem::getIslemId).toList();
        Map<Long, Bulusma> b = new HashMap<>();
        Map<Long, Integer> puan = new HashMap<>();
        if (!idler.isEmpty()) {
            bulusmalar.findByIslem_IslemIdIn(idler).forEach(x -> b.put(x.getIslem().getIslemId(), x));
            degerlendirmeler.findByIslem_IslemIdIn(idler).forEach(x -> puan.put(x.getIslem().getIslemId(), x.getPuan()));
        }
        return liste.stream().map(i -> {
            boolean s = satici(i, kisi);
            var bl = b.get(i.getIslemId());
            var takas = i.getTeklif().getTakasIlani();
            return new IslemSatiri(i.getIslemId(), i.getIlan().getIlanId(), i.getIlan().getKitap().getAd(), i.getIlan().getTur(), i.getTutar(), i.getDurum(), s,
                    karsiTaraf(i, kisi).getKullaniciId(), karsiTaraf(i, kisi).getAdSoyad(), s ? i.isSaticiOnay() : i.isAliciOnay(),
                    s ? i.isAliciOnay() : i.isSaticiOnay(), i.getRezerveBitis(), i.getTamamlanma(),
                    bl == null ? null : new BulusmaBilgisi(bl.getYer(), bl.getZamani(), bl.getDurum(), bl.getOneren().getKullaniciId().equals(kisi)),
                    puan.get(i.getIslemId()), takas == null ? null : takas.getKitap().getAd());
        }).toList();
    }
}
