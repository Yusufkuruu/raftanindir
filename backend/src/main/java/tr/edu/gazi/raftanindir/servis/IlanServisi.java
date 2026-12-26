package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.*;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.ortak.Metin;
import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static tr.edu.gazi.raftanindir.varlik.Ilan.Durum.*;

/**
 * UC09 Kitap İlanı Ver, UC20 İlanlarını Yönet ve İlan Durum Diyagramı'ndaki tüm geçişler.
 * Durum değiştiren her metot ilan satırını önce kilitler.
 */
@Service
public class IlanServisi {
    static final int INCELEME_ESIGI = 3;
    static final int AZAMI_FOTOGRAF = 4;
    static final Set<Teklif.Durum> ACIK_TEKLIFLER = EnumSet.of(Teklif.Durum.BEKLEMEDE, Teklif.Durum.KARSI_TEKLIF, Teklif.Durum.ASKIDA);

    private final IlanDepo ilanlar;
    private final KullaniciDepo kullanicilar;
    private final KitapDepo kitaplar;
    private final DersDepo dersler;
    private final DersKitapDepo dersKitaplari;
    private final TalepDepo talepler;
    private final TeklifDepo teklifler;
    private final SikayetDepo sikayetler;
    private final MesajDepo mesajlar;
    private final FotografDepo fotograflar;
    private final DegerlendirmeDepo degerlendirmeler;
    private final FotografDeposu fotografDeposu;
    private final FiyatOnerici fiyatOnerici;
    private final GuvenSkoruHesaplayici guvenSkoru;
    private final BildirimServisi bildirim;

    public IlanServisi(IlanDepo ilanlar, KullaniciDepo kullanicilar, KitapDepo kitaplar, DersDepo dersler, DersKitapDepo dersKitaplari,
                       TalepDepo talepler, TeklifDepo teklifler, SikayetDepo sikayetler, MesajDepo mesajlar, FotografDepo fotograflar,
                       DegerlendirmeDepo degerlendirmeler, FotografDeposu fotografDeposu, FiyatOnerici fiyatOnerici,
                       GuvenSkoruHesaplayici guvenSkoru, BildirimServisi bildirim) {
        this.ilanlar = ilanlar;
        this.kullanicilar = kullanicilar;
        this.kitaplar = kitaplar;
        this.dersler = dersler;
        this.dersKitaplari = dersKitaplari;
        this.talepler = talepler;
        this.teklifler = teklifler;
        this.sikayetler = sikayetler;
        this.mesajlar = mesajlar;
        this.fotograflar = fotograflar;
        this.degerlendirmeler = degerlendirmeler;
        this.fotografDeposu = fotografDeposu;
        this.fiyatOnerici = fiyatOnerici;
        this.guvenSkoru = guvenSkoru;
        this.bildirim = bildirim;
    }

    // ---- Kilit ve yetki ----

    Map<Long, Ilan> kilitle(Long... idler) {
        var liste = Arrays.stream(idler).filter(Objects::nonNull).distinct().toList();
        Map<Long, Ilan> sonuc = new HashMap<>();
        ilanlar.kilitle(liste).forEach(i -> sonuc.put(i.getIlanId(), i));
        if (sonuc.size() != liste.size()) throw IsKuraliHatasi.bulunamadi("İlan bulunamadı.");
        return sonuc;
    }

    private Ilan benimIlanim(Long saticiId, Long ilanId) {
        Ilan i = kilitle(ilanId).get(ilanId);
        if (!i.getSatici().getKullaniciId().equals(saticiId)) throw IsKuraliHatasi.yetkisiz("Bu ilan sana ait değil.");
        return i;
    }

    // ---- UC09 ----

    @Transactional
    public Long olustur(Long saticiId, Istekler.Ilan istek, boolean yayimla) {
        var i = new Ilan();
        i.setSatici(kullanicilar.getReferenceById(saticiId));
        doldur(i, istek);
        ilanlar.save(i);
        if (yayimla) yayinaAl(i);
        return i.getIlanId();
    }

    private void doldur(Ilan i, Istekler.Ilan istek) {
        Kitap kitap = kitaplar.findById(istek.kitapId()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kitap katalogda bulunamadı."));
        Ders ders = dersler.findById(istek.dersKodu()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Ders bulunamadı."));
        if (!dersKitaplari.existsById(new DersKitap.Anahtar(ders.getDersKodu(), kitap.getKitapId()))) {
            throw IsKuraliHatasi.gecersiz("Bu kitap seçtiğin dersin kaynakları arasında değil.");
        }
        i.setKitap(kitap);
        i.setDers(ders);
        i.setTur(istek.tur());
        i.setKitapDurumu(istek.kitapDurumu());
        i.setFiyat(istek.tur() == Ilan.Tur.SATIS ? istek.fiyat() : BigDecimal.ZERO);
        i.setAciklama(Metin.bosIseNull(istek.aciklama()));
        i.setOnerilenFiyat(istek.kitapDurumu() == null ? null : fiyatOnerici.hesapla(kitap, istek.kitapDurumu()));
    }

    @Transactional
    public void yayimla(Long saticiId, Long ilanId) {
        yayinaAl(benimIlanim(saticiId, ilanId));
    }

    /** Taslak -> Yayında [zorunlu alanlar dolu] */
    private void yayinaAl(Ilan i) {
        if (i.getDurum() != TASLAK) throw IsKuraliHatasi.cakisma("Yalnızca taslak ilan yayımlanabilir.");
        zorunluAlanlar(i);
        i.setDurum(YAYINDA);
        for (Talep t : talepler.findByKitap_KitapIdAndDurum(i.getKitap().getKitapId(), Talep.Durum.ACIK)) {
            boolean uygun = t.getUstFiyat() == null || i.getFiyat().compareTo(t.getUstFiyat()) <= 0;
            if (uygun && !t.getKullanici().getKullaniciId().equals(i.getSatici().getKullaniciId())) {
                bildirim.bildirimGonder(t.getKullanici(), Bildirim.Tur.TALEP,
                        "Beklediğin kitap için yeni ilan var: " + i.getKitap().getAd(), "/ilan/" + i.getIlanId());
            }
        }
    }

    private static void zorunluAlanlar(Ilan i) {
        if (i.getKitapDurumu() == null) throw IsKuraliHatasi.gecersiz("Yayımlamak için kitabın durumunu seç.");
        if (i.getTur() == Ilan.Tur.SATIS && (i.getFiyat() == null || i.getFiyat().signum() <= 0)) {
            throw IsKuraliHatasi.gecersiz("Yayımlamak için fiyat yaz.");
        }
    }

    // ---- UC20 ----

    @Transactional
    public void guncelle(Long saticiId, Long ilanId, Istekler.Ilan istek) {
        Ilan i = benimIlanim(saticiId, ilanId);
        if (i.getDurum() != TASLAK && i.getDurum() != YAYINDA) throw IsKuraliHatasi.cakisma("Bu ilan artık düzenlenemez.");
        if (i.getDurum() == YAYINDA && (i.getTur() != istek.tur() || !i.getKitap().getKitapId().equals(istek.kitapId()))) {
            throw IsKuraliHatasi.cakisma("Yayındaki ilanın kitabı ve türü değiştirilemez. İlanı kaldırıp yenisini ver.");
        }
        doldur(i, istek);
        if (i.getDurum() == YAYINDA) zorunluAlanlar(i);
    }

    /** Yayında -> Kapandı (satıcı satıldı der) */
    @Transactional
    public void satildi(Long saticiId, Long ilanId) {
        Ilan i = benimIlanim(saticiId, ilanId);
        if (i.getDurum() != YAYINDA) throw IsKuraliHatasi.cakisma("Yalnızca yayındaki ilan satıldı olarak kapatılabilir.");
        kapat(i);
    }

    /** Yayında -> Kaldırıldı; taslak ise tamamen silinir. */
    @Transactional
    public void saticiKaldir(Long saticiId, Long ilanId) {
        Ilan i = benimIlanim(saticiId, ilanId);
        switch (i.getDurum()) {
            case TASLAK -> {
                i.getFotograflar().forEach(f -> fotografDeposu.sil(f.getDosyaYolu()));
                ilanlar.delete(i);
            }
            case YAYINDA -> kaldir(i);
            case REZERVE -> throw IsKuraliHatasi.cakisma("Bu ilan bir alıcıya ayrıldı. Önce teslimi iptal et.");
            case INCELEMEDE -> throw IsKuraliHatasi.cakisma("İlan yönetici incelemesinde. Karar çıkana kadar kaldırılamaz.");
            default -> throw IsKuraliHatasi.cakisma("İlan zaten yayında değil.");
        }
    }

    /** Hesap silinirken çağrılır; incelemedeki ilanlar da kaldırılır. */
    @Transactional
    public void saticiIlanlariniKaldir(Long saticiId) {
        var idler = ilanlar.findBySatici_KullaniciIdAndArsivlendiFalseOrderByOlusturmaDesc(saticiId).stream()
                .filter(i -> EnumSet.of(TASLAK, YAYINDA, INCELEMEDE).contains(i.getDurum())).map(Ilan::getIlanId).toArray(Long[]::new);
        if (idler.length > 0) kilitle(idler).values().forEach(this::kaldir);
    }

    @Transactional
    public Long fotografEkle(Long saticiId, Long ilanId, byte[] veri) {
        Ilan i = benimIlanim(saticiId, ilanId);
        if (i.getDurum() != TASLAK && i.getDurum() != YAYINDA) throw IsKuraliHatasi.cakisma("Bu ilana fotoğraf eklenemez.");
        if (i.getFotograflar().size() >= AZAMI_FOTOGRAF) throw IsKuraliHatasi.gecersiz("Bir ilana en fazla 4 fotoğraf eklenebilir.");
        var dolu = i.getFotograflar().stream().map(Fotograf::getSira).toList();
        var f = new Fotograf();
        f.setIlan(i);
        f.setSira(java.util.stream.IntStream.rangeClosed(1, AZAMI_FOTOGRAF).filter(s -> !dolu.contains(s)).findFirst().orElseThrow());
        f.setDosyaYolu(fotografDeposu.kaydet(veri));
        return fotograflar.save(f).getFotografId();
    }

    @Transactional
    public void fotografSil(Long saticiId, Long ilanId, Long fotografId) {
        Ilan i = benimIlanim(saticiId, ilanId);
        var f = i.getFotograflar().stream().filter(x -> x.getFotografId().equals(fotografId)).findFirst()
                .orElseThrow(() -> IsKuraliHatasi.bulunamadi("Fotoğraf bulunamadı."));
        i.getFotograflar().remove(f);
        fotografDeposu.sil(f.getDosyaYolu());
    }

    @Transactional(readOnly = true)
    public byte[] fotograf(Long fotografId) {
        return fotografDeposu.getir(fotograflar.findById(fotografId)
                .orElseThrow(() -> IsKuraliHatasi.bulunamadi("Fotoğraf bulunamadı.")).getDosyaYolu());
    }

    // ---- Diğer servislerin kullandığı geçişler (ilan önceden kilitlenmiş olmalı) ----

    /** Yayında -> Rezerve (teklif kabul edildi) */
    void rezerveEt(Ilan i) {
        if (i.getDurum() != YAYINDA) throw IsKuraliHatasi.cakisma("İlan artık yayında değil.");
        i.setDurum(REZERVE);
    }

    /** Rezerve/İncelemede -> Yayında. Askıdaki teklifler kaldıkları yerden devam eder. */
    void yayinaDondur(Ilan i) {
        i.setDurum(YAYINDA);
        if (incelemeGerekirse(i)) return;
        for (Teklif t : teklifler.ilgiliTeklifler(List.of(i.getIlanId()), EnumSet.of(Teklif.Durum.ASKIDA))) {
            if (t.getIlan().getDurum() != YAYINDA || (t.getTakasIlani() != null && t.getTakasIlani().getDurum() != YAYINDA)) continue;
            t.setDurum(Teklif.Durum.BEKLEMEDE);
            t.setSonGecerlilik(t.getSonGecerlilik().plus(Duration.between(t.getAskiyaAlinma(), Instant.now())));
            t.setAskiyaAlinma(null);
            bildirim.bildirimGonder(t.getAlici(), Bildirim.Tur.TEKLIF,
                    "\"" + t.getIlan().getKitap().getAd() + "\" yeniden yayında. Teklifin tekrar satıcının önünde.", "/teklifler");
        }
    }

    /** Yayında -> İncelemede [3 farklı kullanıcı] */
    boolean incelemeGerekirse(Ilan i) {
        if (i.getDurum() != YAYINDA || sikayetler.countByIlan_IlanIdAndDurum(i.getIlanId(), Sikayet.Durum.ACIK) < INCELEME_ESIGI) return false;
        i.setDurum(INCELEMEDE);
        bildirim.bildirimGonder(i.getSatici(), Bildirim.Tur.SIKAYET,
                "\"" + i.getKitap().getAd() + "\" ilanın şikâyetler nedeniyle incelemeye alındı. Karar çıkana kadar aramada görünmez.", "/ilanlarim");
        return true;
    }

    void kapat(Ilan i) {
        sonlandir(i, KAPANDI);
    }

    void kaldir(Ilan i) {
        sonlandir(i, KALDIRILDI);
    }

    private void sonlandir(Ilan i, Ilan.Durum durum) {
        i.setDurum(durum);
        i.setSonlanma(Instant.now());
        for (Teklif t : teklifler.ilgiliTeklifler(List.of(i.getIlanId()), ACIK_TEKLIFLER)) {
            t.setDurum(Teklif.Durum.REDDEDILDI);
            bildirim.bildirimGonder(t.getAlici(), Bildirim.Tur.TEKLIF,
                    "\"" + t.getIlan().getKitap().getAd() + "\" için teklifin kapandı, ilan artık yayında değil.", "/teklifler");
        }
    }

    /** Kapandı/Kaldırıldı -> son (1 yıl doldu): fotoğraf ve mesajlar silinir, satır raporlar için kalır. */
    @Transactional
    public void arsivle(Long ilanId) {
        Ilan i = kilitle(ilanId).get(ilanId);
        i.getFotograflar().forEach(f -> fotografDeposu.sil(f.getDosyaYolu()));
        i.getFotograflar().clear();
        i.setAciklama(null);
        i.setArsivlendi(true);
        mesajlar.deleteByIlan_IlanId(ilanId);
    }

    // ---- Görüntüleme ----

    List<IlanOzeti> ozetler(List<Ilan> liste) {
        var skorlar = guvenSkoru.hesapla(liste.stream().map(i -> i.getSatici().getKullaniciId()).distinct().toList());
        return liste.stream().map(i -> ozet(i, guvenSkoru.ozet(i.getSatici(), skorlar))).toList();
    }

    private IlanOzeti ozet(Ilan i, SaticiOzeti satici) {
        return new IlanOzeti(i.getIlanId(), KitapOzeti.of(i.getKitap()), i.getDers().getDersKodu(), i.getTur(), i.getKitapDurumu(), i.getFiyat(),
                i.getDurum(), i.getOlusturma(), i.getFotograflar().isEmpty() ? null : i.getFotograflar().get(0).getFotografId(), satici);
    }

    @Transactional(readOnly = true)
    public List<IlanOzeti> ilanlarim(Long saticiId) {
        return ozetler(ilanlar.findBySatici_KullaniciIdAndArsivlendiFalseOrderByOlusturmaDesc(saticiId));
    }

    @Transactional(readOnly = true)
    public List<IlanOzeti> sonIlanlar() {
        return ozetler(ilanlar.findTop12ByDurumOrderByOlusturmaDesc(YAYINDA));
    }

    @Transactional(readOnly = true)
    public IlanDetayi detay(Oturum oturum, Long ilanId) {
        Ilan i = ilanlar.findById(ilanId).filter(x -> !x.isArsivlendi()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("İlan bulunamadı ya da kaldırıldı."));
        boolean benim = i.getSatici().getKullaniciId().equals(oturum.id());
        boolean tarafim = benim || oturum.rol() == Kullanici.Rol.YONETICI || teklifler.existsByIlan_IlanIdAndAlici_KullaniciId(ilanId, oturum.id());
        if (!tarafim && i.getDurum() != YAYINDA && i.getDurum() != REZERVE) throw IsKuraliHatasi.bulunamadi("İlan bulunamadı ya da kaldırıldı.");
        var yorumlar = degerlendirmeler.findTop10BySatici_KullaniciIdOrderByZamanDesc(i.getSatici().getKullaniciId()).stream()
                .map(d -> new Yorum(d.getPuan(), d.getYorum(), d.getZaman())).toList();
        return new IlanDetayi(ozet(i, guvenSkoru.ozet(i.getSatici())), i.getDers().getAd(), i.getAciklama(), i.getOnerilenFiyat(),
                i.getFotograflar().stream().map(Fotograf::getFotografId).toList(), yorumlar, benim,
                sikayetler.existsByIlan_IlanIdAndSikayetEden_KullaniciId(ilanId, oturum.id()),
                teklifler.aciktakiTeklif(ilanId, oturum.id(), ACIK_TEKLIFLER).map(TeklifSatiri::of).orElse(null));
    }

    @Transactional(readOnly = true)
    public FiyatOnerisi fiyatOner(Long kitapId, KitapDurumu durum) {
        return fiyatOnerici.oner(kitaplar.findById(kitapId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kitap bulunamadı.")), durum);
    }
}
