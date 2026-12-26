package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tr.edu.gazi.raftanindir.depo.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.DonemOnizleme;
import tr.edu.gazi.raftanindir.dto.Yanitlar.DonemOzeti;
import tr.edu.gazi.raftanindir.dto.Yanitlar.DonemSonucu;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * UC15 Dönemi Bitir. Adımlar "Dönemi Bitir" aktivite diyagramındaki sırayla yürür:
 * dört veri değişikliği tek işlemde yapılır, e-postalar ancak işlem kalıcı olunca gönderilir.
 */
@Service
public class DonemIslemi {
    private static final Set<Ilan.Durum> SATISTA = EnumSet.of(Ilan.Durum.TASLAK, Ilan.Durum.YAYINDA, Ilan.Durum.REZERVE, Ilan.Durum.INCELEMEDE);

    private final DonemDepo donemler;
    private final KullaniciDersDepo kullaniciDersleri;
    private final DersKitapDepo dersKitaplari;
    private final SatisOnerisiDepo oneriler;
    private final TalepDepo talepler;
    private final IlanDepo ilanlar;
    private final KullaniciDepo kullanicilar;
    private final FiyatOnerici fiyatOnerici;
    private final BildirimServisi bildirim;
    private final DenetimServisi denetim;
    private final TransactionTemplate islem;

    public DonemIslemi(DonemDepo donemler, KullaniciDersDepo kullaniciDersleri, DersKitapDepo dersKitaplari, SatisOnerisiDepo oneriler,
                       TalepDepo talepler, IlanDepo ilanlar, KullaniciDepo kullanicilar, FiyatOnerici fiyatOnerici,
                       BildirimServisi bildirim, DenetimServisi denetim, TransactionTemplate islem) {
        this.donemler = donemler;
        this.kullaniciDersleri = kullaniciDersleri;
        this.dersKitaplari = dersKitaplari;
        this.oneriler = oneriler;
        this.talepler = talepler;
        this.ilanlar = ilanlar;
        this.kullanicilar = kullanicilar;
        this.fiyatOnerici = fiyatOnerici;
        this.bildirim = bildirim;
        this.denetim = denetim;
        this.islem = islem;
    }

    private record Aday(Kullanici kullanici, Ders ders, Kitap kitap) {
    }

    /** İK-5: dönemde alınan dersin zorunlu kitabı, öğrencinin satışta ilanı ya da bekleyen önerisi yoksa önerilir. */
    private List<Aday> adaylar(List<KullaniciDers> alinanlar) {
        if (alinanlar.isEmpty()) return List.of();
        var kodlar = alinanlar.stream().map(d -> d.getDers().getDersKodu()).collect(Collectors.toSet());
        var zorunlu = dersKitaplari.findByDers_DersKoduIn(kodlar).stream().filter(b -> b.getKaynakTuru() == DersKitap.KaynakTuru.ZORUNLU)
                .collect(Collectors.groupingBy(b -> b.getDers().getDersKodu()));
        Set<List<Long>> atla = new HashSet<>();
        ilanlar.saticiKitapCiftleri(SATISTA).forEach(c -> atla.add(List.of((Long) c[0], (Long) c[1])));
        oneriler.findByDurum(SatisOnerisi.Durum.BEKLIYOR).forEach(o -> atla.add(List.of(o.getKullanici().getKullaniciId(), o.getKitap().getKitapId())));
        List<Aday> sonuc = new ArrayList<>();
        for (var d : alinanlar) {
            for (var b : zorunlu.getOrDefault(d.getDers().getDersKodu(), List.of())) {
                if (atla.add(List.of(d.getKullanici().getKullaniciId(), b.getKitap().getKitapId()))) {
                    sonuc.add(new Aday(d.getKullanici(), d.getDers(), b.getKitap()));
                }
            }
        }
        return sonuc;
    }

    @Transactional(readOnly = true)
    public DonemOnizleme onizle() {
        Donem d = donemler.findByDurum(Donem.Durum.AKTIF).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Aktif dönem yok."));
        var alinanlar = kullaniciDersleri.findByDonemAndDurum(d, KullaniciDers.Durum.ALIYOR);
        return new DonemOnizleme(DonemOzeti.of(d), alinanlar.stream().map(x -> x.getKullanici().getKullaniciId()).distinct().count(),
                adaylar(alinanlar).size(), talepler.countByDurum(Talep.Durum.ACIK));
    }

    private record AraSonuc(String biten, String yeni, int ogrenci, int oneri, int talep, List<Long> epostalar) {
    }

    public DonemSonucu bitir(Long yoneticiId, Istekler.DonemBitir istek) {
        AraSonuc s = islem.execute(t -> veritabaniIslemi(yoneticiId, istek)); // hata olursa tüm değişiklikler geri alınır
        int gonderilen = 0;
        for (Long id : s.epostalar()) {
            if (bildirim.epostaYolla(id)) gonderilen++; // başarısızlar yeniden deneme kaydı olarak kalır
        }
        return new DonemSonucu(s.biten(), s.yeni(), s.ogrenci(), s.oneri(), s.talep(), gonderilen, s.epostalar().size() - gonderilen);
    }

    private AraSonuc veritabaniIslemi(Long yoneticiId, Istekler.DonemBitir istek) {
        Donem donem = donemler.kilitle(istek.donemId()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Dönem bulunamadı."));
        if (donem.getDurum() != Donem.Durum.AKTIF) throw IsKuraliHatasi.cakisma("Bu dönem daha önce bitirildi.");
        if (!istek.bitis().isAfter(istek.baslangic())) throw IsKuraliHatasi.gecersiz("Yeni dönemin bitişi başlangıcından sonra olmalı.");
        String yeniAd = istek.yeniAd().trim();
        if (donemler.existsByAd(yeniAd)) throw IsKuraliHatasi.cakisma("Bu adda bir dönem zaten var.");

        // 1. Dersleri tamamladım olarak işaretle
        var alinanlar = kullaniciDersleri.findByDonemAndDurum(donem, KullaniciDers.Durum.ALIYOR);
        alinanlar.forEach(d -> d.setDurum(KullaniciDers.Durum.TAMAMLADI));

        // 2. Satış önerilerini üret (talepler kapanmadan, fiyat talebi görsün)
        Map<Long, BigDecimal> fiyatlar = new HashMap<>();
        Map<Kullanici, Integer> ogrenciOnerileri = new LinkedHashMap<>();
        var adaylar = adaylar(alinanlar);
        for (Aday a : adaylar) {
            var o = new SatisOnerisi();
            o.setKullanici(a.kullanici());
            o.setDonem(donem);
            o.setDers(a.ders());
            o.setKitap(a.kitap());
            o.setOnerilenFiyat(fiyatlar.computeIfAbsent(a.kitap().getKitapId(), k -> fiyatOnerici.hesapla(a.kitap(), KitapDurumu.IYI)));
            oneriler.save(o);
            ogrenciOnerileri.merge(a.kullanici(), 1, Integer::sum);
        }
        List<Long> epostalar = new ArrayList<>();
        ogrenciOnerileri.forEach((k, n) -> epostalar.add(bildirim.kaydet(k, Bildirim.Tur.ONERI,
                donem.getAd() + " dönemi bitti. Artık kullanmayacağın " + n + " kitap için satış önerin hazır.", "/oneriler")));
        denetim.yaz(kullanicilar.getReferenceById(yoneticiId), "DONEM_BITIRILDI", donem.getAd() + ", yeni dönem: " + yeniAd);
        donem.setDurum(Donem.Durum.BITTI);
        int ogrenci = (int) alinanlar.stream().map(d -> d.getKullanici().getKullaniciId()).distinct().count();
        String biten = donem.getAd();

        // 3. Açık talepleri kapat
        int kapanan = talepler.acikTalepleriKapat();

        // 4. Yeni dönemi aç
        var yeni = new Donem();
        yeni.setAd(yeniAd);
        yeni.setBaslangic(istek.baslangic());
        yeni.setBitis(istek.bitis());
        donemler.saveAndFlush(yeni);
        return new AraSonuc(biten, yeniAd, ogrenci, adaylar.size(), kapanan, epostalar);
    }
}
