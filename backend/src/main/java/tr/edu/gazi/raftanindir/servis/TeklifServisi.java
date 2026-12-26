package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.ayar.RaftanAyarlari;
import tr.edu.gazi.raftanindir.depo.IslemDepo;
import tr.edu.gazi.raftanindir.depo.KullaniciDepo;
import tr.edu.gazi.raftanindir.depo.TeklifDepo;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.TeklifSatiri;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.ortak.Metin;
import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static tr.edu.gazi.raftanindir.varlik.Teklif.Durum.*;

/**
 * UC04 Teklif Gönder ve UC10 Teklife Yanıt Ver. Akış, "Teklif Gönder ve Teklife Yanıt Ver" sıralama diyagramını;
 * durumlar, teklif durum diyagramını izler. Bir metot tek veritabanı işlemidir: hata olursa tamamı geri alınır.
 */
@Service
public class TeklifServisi {
    private static final Set<Teklif.Durum> YANIT_BEKLEYEN = EnumSet.of(BEKLEMEDE, KARSI_TEKLIF);

    private final TeklifDepo teklifler;
    private final IslemDepo islemler;
    private final KullaniciDepo kullanicilar;
    private final IlanServisi ilanServisi;
    private final BildirimServisi bildirim;
    private final RaftanAyarlari ayar;

    public TeklifServisi(TeklifDepo teklifler, IslemDepo islemler, KullaniciDepo kullanicilar, IlanServisi ilanServisi,
                         BildirimServisi bildirim, RaftanAyarlari ayar) {
        this.teklifler = teklifler;
        this.islemler = islemler;
        this.kullanicilar = kullanicilar;
        this.ilanServisi = ilanServisi;
        this.bildirim = bildirim;
        this.ayar = ayar;
    }

    // ---- UC04 ----

    @Transactional
    public TeklifSatiri teklifGonder(Long aliciId, Istekler.Teklif istek) {
        var kilitli = ilanServisi.kilitle(istek.ilanId(), istek.takasIlaniId());
        Ilan ilan = kilitli.get(istek.ilanId());
        Ilan takas = istek.takasIlaniId() == null ? null : kilitli.get(istek.takasIlaniId());
        BigDecimal fiyat = teklifiDogrula(aliciId, ilan, takas, istek.fiyat());

        // Alıcının bu ilanda bekleyen teklifi varsa yenisi açılmaz, güncellenir
        Teklif t = teklifler.aciktakiTeklif(ilan.getIlanId(), aliciId, IlanServisi.ACIK_TEKLIFLER).orElseGet(Teklif::new);
        if (t.getTeklifId() != null && t.getDurum() == KARSI_TEKLIF && t.getSonGecerlilik().isAfter(Instant.now())) {
            throw IsKuraliHatasi.cakisma("Satıcı sana karşı teklif verdi. Önce ona yanıt ver.");
        }
        boolean yeni = t.getTeklifId() == null;
        t.setIlan(ilan);
        t.setAlici(kullanicilar.getReferenceById(aliciId));
        t.setTakasIlani(takas);
        t.setFiyat(fiyat);
        t.setNotu(Metin.bosIseNull(istek.not()));
        t.setDurum(BEKLEMEDE);
        t.setSonGecerlilik(Instant.now().plus(ayar.teklifSuresi()));
        teklifler.save(t);
        bildirim.bildirimGonder(ilan.getSatici(), Bildirim.Tur.TEKLIF,
                "\"" + ilan.getKitap().getAd() + "\" için " + (yeni ? "yeni teklif geldi: " : "teklif güncellendi: ") + anlat(t), "/teklifler");
        return TeklifSatiri.of(t);
    }

    private BigDecimal teklifiDogrula(Long aliciId, Ilan ilan, Ilan takas, BigDecimal fiyat) {
        if (ilan.getDurum() != Ilan.Durum.YAYINDA) throw IsKuraliHatasi.cakisma("İlan artık yayında değil.");
        if (ilan.getSatici().getKullaniciId().equals(aliciId)) throw IsKuraliHatasi.gecersiz("Kendi ilanına teklif veremezsin.");
        if (ilan.getTur() != Ilan.Tur.TAKAS && takas != null) throw IsKuraliHatasi.gecersiz("Bu ilan takasa açık değil.");
        switch (ilan.getTur()) {
            case SATIS -> {
                if (fiyat == null || fiyat.signum() <= 0) throw IsKuraliHatasi.gecersiz("Teklif tutarını yaz.");
                if (fiyat.compareTo(ilan.getFiyat()) > 0) throw IsKuraliHatasi.gecersiz("Teklif ilan fiyatından yüksek olamaz.");
                return fiyat;
            }
            case TAKAS -> {
                if (takas == null) throw IsKuraliHatasi.gecersiz("Takas için kendi ilanlarından birini seç.");
                if (!takas.getSatici().getKullaniciId().equals(aliciId)) throw IsKuraliHatasi.yetkisiz("Yalnızca kendi ilanını takas önerebilirsin.");
                if (takas.getDurum() != Ilan.Durum.YAYINDA) throw IsKuraliHatasi.cakisma("Takas için önerdiğin ilan yayında olmalı.");
            }
            case BAGIS -> {
            }
        }
        return BigDecimal.ZERO;
    }

    /** Beklemede -> Geri Çekildi */
    @Transactional
    public void geriCek(Long aliciId, Long teklifId) {
        Teklif t = kilitliTeklif(teklifId);
        if (!t.getAlici().getKullaniciId().equals(aliciId)) throw IsKuraliHatasi.yetkisiz("Bu teklif sana ait değil.");
        if (t.getDurum() != BEKLEMEDE) throw IsKuraliHatasi.cakisma("Yalnızca bekleyen teklif geri çekilebilir.");
        t.setDurum(GERI_CEKILDI);
    }

    // ---- UC10: satıcının yanıtı ----

    @Transactional
    public TeklifSatiri yanitla(Long saticiId, Long teklifId, Istekler.TeklifYaniti istek) {
        Teklif t = kilitliTeklif(teklifId);
        if (!t.getIlan().getSatici().getKullaniciId().equals(saticiId)) throw IsKuraliHatasi.yetkisiz("Bu teklife yalnızca satıcı yanıt verebilir.");
        yanitlanabilir(t, BEKLEMEDE);
        String kitap = "\"" + t.getIlan().getKitap().getAd() + "\"";
        switch (istek.yanit()) {
            case KABUL -> {
                kabulEt(t);
                bildirim.bildirimGonder(t.getAlici(), Bildirim.Tur.TEKLIF, kitap + " teklifin kabul edildi. Teslim için buluşma planla.", "/teslimler");
            }
            case RET -> {
                t.setDurum(REDDEDILDI);
                bildirim.bildirimGonder(t.getAlici(), Bildirim.Tur.TEKLIF, kitap + " teklifin reddedildi.", "/teklifler");
            }
            case KARSI_TEKLIF -> {
                karsiTeklifVer(t, istek.karsiFiyat());
                bildirim.bildirimGonder(t.getAlici(), Bildirim.Tur.TEKLIF, kitap + " için satıcı karşı teklif verdi: " + tl(t.getKarsiFiyat()), "/teklifler");
            }
        }
        return TeklifSatiri.of(t);
    }

    /** Beklemede -> Karşı Teklif [satış ilanı, yayında, ilk karşı teklif] */
    private void karsiTeklifVer(Teklif t, BigDecimal karsiFiyat) {
        if (t.getIlan().getTur() != Ilan.Tur.SATIS) throw IsKuraliHatasi.gecersiz("Karşı teklif yalnızca satış ilanında verilebilir.");
        if (t.isKarsiTeklifVerildi()) throw IsKuraliHatasi.cakisma("Bu teklife zaten bir kez karşı teklif verdin.");
        if (karsiFiyat == null || karsiFiyat.compareTo(t.getFiyat()) <= 0 || karsiFiyat.compareTo(t.getIlan().getFiyat()) > 0) {
            throw IsKuraliHatasi.gecersiz("Karşı fiyat, alıcının teklifinden yüksek olmalı ve ilan fiyatını aşmamalı.");
        }
        t.setKarsiFiyat(karsiFiyat);
        t.setKarsiTeklifVerildi(true);
        t.setDurum(KARSI_TEKLIF);
        t.setSonGecerlilik(Instant.now().plus(ayar.teklifSuresi()));
    }

    // ---- UC10: alıcının karşı teklife yanıtı ----

    @Transactional
    public TeklifSatiri karsiTeklifeYanitVer(Long aliciId, Long teklifId, boolean kabul) {
        Teklif t = kilitliTeklif(teklifId);
        if (!t.getAlici().getKullaniciId().equals(aliciId)) throw IsKuraliHatasi.yetkisiz("Bu karşı teklife yalnızca alıcı yanıt verebilir.");
        yanitlanabilir(t, KARSI_TEKLIF);
        if (kabul) kabulEt(t);
        else t.setDurum(REDDEDILDI);
        bildirim.bildirimGonder(t.getIlan().getSatici(), Bildirim.Tur.TEKLIF,
                "\"" + t.getIlan().getKitap().getAd() + "\" için karşı teklifin " + (kabul ? "kabul edildi. Teslim için buluşma planla." : "reddedildi."),
                kabul ? "/teslimler" : "/teklifler");
        return TeklifSatiri.of(t);
    }

    /** FR-49: kabul, rezerve ve diğer teklifleri askıya alma tek veritabanı işlemindedir. */
    private void kabulEt(Teklif t) {
        Ilan ilan = t.getIlan();
        BigDecimal tutar = t.getDurum() == KARSI_TEKLIF ? t.getKarsiFiyat() : t.getFiyat();
        ilanServisi.rezerveEt(ilan);
        List<Long> ayrilanlar = new ArrayList<>(List.of(ilan.getIlanId()));
        if (t.getTakasIlani() != null) {
            ilanServisi.rezerveEt(t.getTakasIlani());
            ayrilanlar.add(t.getTakasIlani().getIlanId());
        }
        t.setDurum(KABUL);
        for (Teklif diger : teklifler.ilgiliTeklifler(ayrilanlar, YANIT_BEKLEYEN)) {
            if (diger.getTeklifId().equals(t.getTeklifId())) continue;
            diger.setDurum(ASKIDA);
            diger.setAskiyaAlinma(Instant.now());
            bildirim.bildirimGonder(diger.getAlici(), Bildirim.Tur.TEKLIF,
                    "\"" + diger.getIlan().getKitap().getAd() + "\" başka bir alıcıya ayrıldı. Teklifin askıda, süresi durdu.", "/teklifler");
        }
        var islem = new Islem();
        islem.setTeklif(t);
        islem.setIlan(ilan);
        islem.setTutar(tutar);
        islem.setRezerveBitis(Instant.now().plus(ayar.rezerveSuresi()));
        islemler.save(islem);
    }

    // ---- Süre ve toplu kapatma ----

    @Transactional(readOnly = true)
    public List<Long> suresiGecenler() {
        return teklifler.suresiGecenler(YANIT_BEKLEYEN, Instant.now());
    }

    /** Beklemede/Karşı Teklif -> Süresi Doldu, after(72h) */
    @Transactional
    public void suresiDoldu(Long teklifId) {
        Teklif t = kilitliTeklif(teklifId);
        if (!YANIT_BEKLEYEN.contains(t.getDurum()) || t.getSonGecerlilik().isAfter(Instant.now())) return;
        t.setDurum(SURESI_DOLDU);
        bildirim.bildirimGonder(t.getAlici(), Bildirim.Tur.TEKLIF, "\"" + t.getIlan().getKitap().getAd() + "\" teklifinin süresi doldu.", "/teklifler");
    }

    @Transactional
    public void aliciTeklifleriniKapat(Long aliciId) {
        for (Long id : teklifler.aliciTeklifleri(aliciId, IlanServisi.ACIK_TEKLIFLER)) {
            Teklif t = kilitliTeklif(id);
            if (t.getDurum() == BEKLEMEDE) t.setDurum(GERI_CEKILDI);
            else if (IlanServisi.ACIK_TEKLIFLER.contains(t.getDurum())) t.setDurum(REDDEDILDI);
        }
    }

    // ---- Görüntüleme ----

    @Transactional(readOnly = true)
    public Map<String, List<TeklifSatiri>> listele(Long kisi) {
        return Map.of("verdiklerim", teklifler.findByAlici_KullaniciIdOrderByOlusturmaDesc(kisi).stream().map(TeklifSatiri::of).toList(),
                "aldiklarim", teklifler.findByIlan_Satici_KullaniciIdOrderByOlusturmaDesc(kisi).stream().map(TeklifSatiri::of).toList());
    }

    // ---- Yardımcılar ----

    /** Önce ilan(lar)ı kilitler, sonra teklifi okur; böylece okunan durum günceldir. */
    private Teklif kilitliTeklif(Long teklifId) {
        var kimlik = teklifler.ilanKimlikleri(teklifId);
        if (kimlik.isEmpty()) throw IsKuraliHatasi.bulunamadi("Teklif bulunamadı.");
        ilanServisi.kilitle((Long) kimlik.get(0)[0], (Long) kimlik.get(0)[1]);
        return teklifler.findById(teklifId).orElseThrow();
    }

    private static void yanitlanabilir(Teklif t, Teklif.Durum beklenen) {
        if (t.getDurum() != beklenen) throw IsKuraliHatasi.cakisma("Bu teklif artık yanıt beklemiyor.");
        if (t.getSonGecerlilik().isBefore(Instant.now())) throw IsKuraliHatasi.cakisma("Teklifin süresi doldu.");
    }

    private static String anlat(Teklif t) {
        return switch (t.getIlan().getTur()) {
            case SATIS -> tl(t.getFiyat());
            case TAKAS -> "\"" + t.getTakasIlani().getKitap().getAd() + "\" ile takas";
            case BAGIS -> "bağış isteği";
        };
    }

    static String tl(BigDecimal s) {
        return s.stripTrailingZeros().toPlainString().replace('.', ',') + " TL";
    }
}
