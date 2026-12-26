package tr.edu.gazi.raftanindir.servis;

import tools.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import tr.edu.gazi.raftanindir.depo.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.*;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.ortak.Metin;
import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/** UC01 Aldığı Dersleri Seç, UC02 Ders Koduna Göre Kitap Ara, UC12 Kataloğu Yönet, UC13 Kütüphane Kopyası Bilgisi Gir. */
@Service
public class KatalogServisi {
    private static final Logger log = LoggerFactory.getLogger(KatalogServisi.class);

    private final DersDepo dersler;
    private final KitapDepo kitaplar;
    private final DersKitapDepo baglar;
    private final KutuphaneKopyasiDepo kutuphane;
    private final KullaniciDersDepo kullaniciDersleri;
    private final KullaniciDepo kullanicilar;
    private final DonemDepo donemler;
    private final IlanDepo ilanlar;
    private final TalepDepo talepler;
    private final IlanServisi ilanServisi;
    private final DenetimServisi denetim;
    private final RestClient kitapBilgiServisi;

    public KatalogServisi(DersDepo dersler, KitapDepo kitaplar, DersKitapDepo baglar, KutuphaneKopyasiDepo kutuphane,
                          KullaniciDersDepo kullaniciDersleri, KullaniciDepo kullanicilar, DonemDepo donemler, IlanDepo ilanlar,
                          TalepDepo talepler, IlanServisi ilanServisi, DenetimServisi denetim) {
        this.dersler = dersler;
        this.kitaplar = kitaplar;
        this.baglar = baglar;
        this.kutuphane = kutuphane;
        this.kullaniciDersleri = kullaniciDersleri;
        this.kullanicilar = kullanicilar;
        this.donemler = donemler;
        this.ilanlar = ilanlar;
        this.talepler = talepler;
        this.ilanServisi = ilanServisi;
        this.denetim = denetim;
        var istek = new SimpleClientHttpRequestFactory();
        istek.setConnectTimeout(3000);
        istek.setReadTimeout(5000);
        this.kitapBilgiServisi = RestClient.builder().baseUrl("https://openlibrary.org").requestFactory(istek).build();
    }

    // ---- UC01 ----

    @Transactional(readOnly = true)
    public List<DersOzeti> dersler() {
        return dersler.findByAktifTrueOrderByDersKodu().stream().map(DersOzeti::of).toList();
    }

    @Transactional(readOnly = true)
    public List<AlinanDers> derslerim(Long kisi) {
        return kullaniciDersleri.findByKullanici_KullaniciIdOrderByDonem_BaslangicDescDers_DersKodu(kisi).stream()
                .map(d -> new AlinanDers(DersOzeti.of(d.getDers()), DonemOzeti.of(d.getDonem()), d.getDurum())).toList();
    }

    @Transactional
    public void dersleriSec(Long kisi, List<String> kodlar) {
        Donem donem = donemler.findByDurum(Donem.Durum.AKTIF).orElseThrow(() -> IsKuraliHatasi.cakisma("Açık dönem yok. Yönetici yeni dönemi açınca ders seçebilirsin."));
        Set<String> secilen = new LinkedHashSet<>(kodlar);
        for (var d : kullaniciDersleri.findByKullanici_KullaniciIdOrderByDonem_BaslangicDescDers_DersKodu(kisi)) {
            if (!d.getDonem().getDonemId().equals(donem.getDonemId())) continue;
            if (!secilen.remove(d.getDers().getDersKodu())) kullaniciDersleri.delete(d);
        }
        for (String kod : secilen) {
            Ders ders = dersler.findById(kod).filter(Ders::isAktif).orElseThrow(() -> IsKuraliHatasi.bulunamadi(kod + " kodlu ders bulunamadı."));
            var d = new KullaniciDers();
            d.setKullanici(kullanicilar.getReferenceById(kisi));
            d.setDers(ders);
            d.setDonem(donem);
            kullaniciDersleri.save(d);
        }
    }

    // ---- UC02 ----

    public record Filtre(Ilan.Tur tur, KitapDurumu enAzDurum, BigDecimal azamiFiyat, String sirala) {
    }

    @Transactional(readOnly = true)
    public Arama ara(Long kisi, String sorgu, Filtre f) {
        String kod = Metin.kod(sorgu);
        String metin = Metin.sade(sorgu);
        if (metin.length() < 2) return new Arama(List.of(), List.of(), List.of());
        var bulunanDersler = kod.length() < 2 ? List.<Ders>of() : dersler.findByAktifTrueAndAramaKoduStartingWithOrderByDersKodu(kod);
        Map<Long, Kitap> bulunan = new LinkedHashMap<>();
        if (!bulunanDersler.isEmpty()) {
            baglar.findByDers_DersKoduIn(bulunanDersler.stream().map(Ders::getDersKodu).toList()).stream()
                    .sorted(Comparator.comparing((DersKitap b) -> b.getDers().getDersKodu()).thenComparing(b -> b.getKaynakTuru().ordinal()).thenComparing(b -> b.getKitap().getAd()))
                    .forEach(b -> bulunan.putIfAbsent(b.getKitap().getKitapId(), b.getKitap()));
        }
        kitaplar.findTop50ByAramaMetniContainingOrderByAd(metin).forEach(k -> bulunan.putIfAbsent(k.getKitapId(), k));
        if (bulunan.isEmpty()) return new Arama(bulunanDersler.stream().map(DersOzeti::of).toList(), List.of(), List.of());

        var tumIlanlar = ilanlar.findByDurumAndKitap_KitapIdInOrderByOlusturmaDesc(Ilan.Durum.YAYINDA, bulunan.keySet());
        var ilanlariKitaba = tumIlanlar.stream().collect(Collectors.groupingBy(i -> i.getKitap().getKitapId()));
        var bagKitaba = baglar.findByKitap_KitapIdIn(bulunan.keySet()).stream().collect(Collectors.groupingBy(b -> b.getKitap().getKitapId()));
        var kopya = kutuphane.findAllById(bulunan.keySet()).stream().collect(Collectors.toMap(KutuphaneKopyasi::getKitapId, k -> k));
        var talepli = talepler.findByKullanici_KullaniciIdOrderByOlusturmaDesc(kisi).stream()
                .filter(t -> t.getDurum() == Talep.Durum.ACIK).map(t -> t.getKitap().getKitapId()).collect(Collectors.toSet());

        var kitapSonuclari = bulunan.values().stream().map(k -> {
            var ki = ilanlariKitaba.getOrDefault(k.getKitapId(), List.of());
            return new KitapSonucu(KitapOzeti.of(k), dersBaglari(bagKitaba.get(k.getKitapId())), kopyaBilgisi(kopya.get(k.getKitapId())), ki.size(),
                    ki.stream().filter(i -> i.getTur() == Ilan.Tur.SATIS).map(Ilan::getFiyat).min(Comparator.naturalOrder()).orElse(null),
                    talepli.contains(k.getKitapId()));
        }).toList();

        Comparator<Ilan> sira = switch (f.sirala() == null ? "" : f.sirala()) {
            case "fiyat" -> Comparator.comparing(Ilan::getFiyat);
            case "durum" -> Comparator.comparing(i -> i.getKitapDurumu().ordinal());
            default -> Comparator.comparing(Ilan::getOlusturma).reversed();
        };
        var suzulmus = tumIlanlar.stream()
                .filter(i -> f.tur() == null || i.getTur() == f.tur())
                .filter(i -> f.enAzDurum() == null || i.getKitapDurumu().ordinal() <= f.enAzDurum().ordinal())
                .filter(i -> f.azamiFiyat() == null || i.getFiyat().compareTo(f.azamiFiyat()) <= 0)
                .sorted(sira).limit(200).toList();
        return new Arama(bulunanDersler.stream().map(DersOzeti::of).toList(), kitapSonuclari, ilanServisi.ozetler(suzulmus));
    }

    private static List<DersBagi> dersBaglari(List<DersKitap> liste) {
        return liste == null ? List.of() : liste.stream().map(b -> new DersBagi(b.getDers().getDersKodu(), b.getKaynakTuru()))
                .sorted(Comparator.comparing(DersBagi::dersKodu)).toList();
    }

    private static KutuphaneBilgisi kopyaBilgisi(KutuphaneKopyasi k) {
        return k == null ? null : new KutuphaneBilgisi(k.getKopyaSayisi(), k.getYerNo(), k.getGuncellenmeTarihi());
    }

    @Transactional(readOnly = true)
    public List<KatalogKitabi> dersinKitaplari(String dersKodu) {
        return baglar.findByDers_DersKoduIn(List.of(dersKodu)).stream()
                .sorted(Comparator.comparing((DersKitap b) -> b.getKaynakTuru().ordinal()).thenComparing(b -> b.getKitap().getAd()))
                .map(b -> new KatalogKitabi(KitapOzeti.of(b.getKitap()), List.of(new DersBagi(dersKodu, b.getKaynakTuru())), null)).toList();
    }

    // ---- UC09: Kitap Bilgi Servisi ----

    /** Önce katalogda arar, yoksa Open Library'ye sorar. Servis yanıt vermezse kullanıcı bilgileri elle girer. */
    public KitapBilgisi isbnSorgula(String girdi) {
        String isbn = Metin.isbn13(girdi);
        if (isbn == null) throw IsKuraliHatasi.gecersiz("ISBN geçersiz. Kitabın arka kapağındaki 10 ya da 13 haneli numarayı yaz.");
        var k = kitaplar.findByIsbn(isbn).orElse(null);
        if (k != null) return new KitapBilgisi(isbn, k.getAd(), k.getYazar(), k.getKitapId(), "KATALOG");
        try {
            JsonNode yanit = kitapBilgiServisi.get().uri("/api/books?bibkeys=ISBN:{i}&format=json&jscmd=data", isbn).retrieve().body(JsonNode.class);
            JsonNode kitap = yanit == null ? null : yanit.get("ISBN:" + isbn);
            if (kitap != null) {
                String yazar = StreamSupport.stream(kitap.path("authors").spliterator(), false).map(a -> a.path("name").asString()).collect(Collectors.joining(", "));
                return new KitapBilgisi(isbn, kitap.path("title").asString(""), yazar, null, "KITAP_BILGI_SERVISI");
            }
            return new KitapBilgisi(isbn, "", "", null, "BULUNAMADI");
        } catch (Exception h) {
            log.warn("Kitap bilgi servisine ulaşılamadı: {}", h.getMessage());
            return new KitapBilgisi(isbn, "", "", null, "ULASILAMADI");
        }
    }

    /** Katalogda olmayan kitabı bir derse ekler. ISBN zaten varsa yalnızca ders bağı kurulur. */
    @Transactional
    public KitapOzeti kitapEkle(Long kisi, Istekler.KitapBildir istek, boolean yonetici) {
        Ders ders = dersler.findById(istek.dersKodu()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Ders bulunamadı."));
        String isbn = isbnDogrula(istek.isbn());
        Kitap k = isbn == null ? null : kitaplar.findByIsbn(isbn).orElse(null);
        if (k == null) {
            k = new Kitap();
            k.setYeniFiyat(istek.yeniFiyat());
            kitapYaz(k, istek.ad(), istek.yazar(), isbn, istek.baski());
            kitaplar.save(k);
        }
        // Öğrencinin eklediği kitap yardımcı kaynak sayılır; zorunlu işaretini yönetici verir
        var tur = yonetici && istek.kaynakTuru() != null ? istek.kaynakTuru() : DersKitap.KaynakTuru.YARDIMCI;
        bagKur(ders, k, tur, yonetici);
        denetim.yaz(kullanicilar.getReferenceById(kisi), "KITAP_EKLENDI", ders.getDersKodu() + ": " + k.getAd());
        return KitapOzeti.of(k);
    }

    private static String isbnDogrula(String girdi) {
        if (Metin.bosIseNull(girdi) == null) return null;
        String isbn = Metin.isbn13(girdi);
        if (isbn == null) throw IsKuraliHatasi.gecersiz("ISBN geçersiz. Boş bırakabilir ya da doğru numarayı yazabilirsin.");
        return isbn;
    }

    private static void kitapYaz(Kitap k, String ad, String yazar, String isbn, Integer baski) {
        k.setAd(ad.trim());
        k.setYazar(yazar.trim());
        k.setIsbn(isbn);
        k.setBaski(baski);
        String m = Metin.sade(ad + " " + yazar) + (isbn == null ? "" : " " + isbn);
        k.setAramaMetni(m.length() > 500 ? m.substring(0, 500) : m);
    }

    private boolean bagKur(Ders ders, Kitap k, DersKitap.KaynakTuru tur, boolean turuDegistir) {
        var mevcut = baglar.findById(new DersKitap.Anahtar(ders.getDersKodu(), k.getKitapId()));
        if (mevcut.isPresent()) {
            if (turuDegistir) mevcut.get().setKaynakTuru(tur);
            return false;
        }
        var b = new DersKitap();
        b.setDers(ders);
        b.setKitap(k);
        b.setKaynakTuru(tur);
        baglar.save(b);
        return true;
    }

    // ---- UC12 ----

    @Transactional(readOnly = true)
    public List<DersOzeti> tumDersler() {
        return dersler.findAllByOrderByDersKodu().stream().map(DersOzeti::of).toList();
    }

    @Transactional(readOnly = true)
    public List<KatalogKitabi> tumKitaplar() {
        var bag = baglar.findAll().stream().collect(Collectors.groupingBy(b -> b.getId().getKitapId()));
        var kopya = kutuphane.findAll().stream().collect(Collectors.toMap(KutuphaneKopyasi::getKitapId, k -> k));
        return kitaplar.findAllByOrderByAd().stream()
                .map(k -> new KatalogKitabi(KitapOzeti.of(k), dersBaglari(bag.get(k.getKitapId())), kopyaBilgisi(kopya.get(k.getKitapId())))).toList();
    }

    @Transactional
    public DersOzeti dersKaydet(Long yonetici, Istekler.Ders istek) {
        Ders d = dersKaydet(istek.dersKodu(), istek.ad(), istek.bolum());
        d.setAktif(istek.aktif());
        denetim.yaz(kullanicilar.getReferenceById(yonetici), "DERS_KAYDEDILDI", d.getDersKodu() + (d.isAktif() ? "" : " (pasif)"));
        return DersOzeti.of(d);
    }

    private Ders dersKaydet(String girdi, String ad, String bolum) {
        String kod = Metin.kod(girdi);
        Ders d = dersler.findByAramaKodu(kod).orElseGet(() -> {
            var y = new Ders();
            y.setAramaKodu(kod);
            y.setDersKodu(kod.replaceFirst("^(\\D+)(\\d+)$", "$1-$2"));
            return y;
        });
        d.setAd(ad.trim());
        d.setBolum(bolum.trim());
        return dersler.save(d);
    }

    @Transactional
    public KitapOzeti kitapDuzelt(Long yonetici, Long kitapId, Istekler.KitapDuzelt istek) {
        Kitap k = kitaplar.findById(kitapId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kitap bulunamadı."));
        kitapYaz(k, istek.ad(), istek.yazar(), isbnDogrula(istek.isbn()), istek.baski());
        k.setYeniFiyat(istek.yeniFiyat());
        denetim.yaz(kullanicilar.getReferenceById(yonetici), "KITAP_DUZELTILDI", k.getAd());
        return KitapOzeti.of(k);
    }

    @Transactional
    public void bagKaydet(Long yonetici, Istekler.DersKitapBagi istek) {
        Ders d = dersler.findById(istek.dersKodu()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Ders bulunamadı."));
        Kitap k = kitaplar.findById(istek.kitapId()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kitap bulunamadı."));
        bagKur(d, k, istek.kaynakTuru(), true);
        denetim.yaz(kullanicilar.getReferenceById(yonetici), "DERS_KITAP_BAGLANDI", d.getDersKodu() + ": " + k.getAd());
    }

    @Transactional
    public void bagSil(Long yonetici, String dersKodu, Long kitapId) {
        baglar.deleteById(new DersKitap.Anahtar(dersKodu, kitapId));
        denetim.yaz(kullanicilar.getReferenceById(yonetici), "DERS_KITAP_AYRILDI", dersKodu + ": kitap " + kitapId);
    }

    /**
     * Sütunlar: dersKodu;dersAdi;bolum;isbn;kitapAdi;yazar;baski;yeniFiyat;kaynakTuru
     * Ayırıcı noktalı virgüldür (Excel'in Türkçe varsayılanı). Hatalı satır atlanır ve raporlanır.
     */
    @Transactional
    public CsvSonucu csvYukle(Long yonetici, String icerik) {
        int yeniDers = 0, yeniKitap = 0, yeniBag = 0, no = 0;
        List<String> hatalar = new ArrayList<>();
        for (String satir : icerik.replace("\uFEFF", "").split("\\R")) {
            no++;
            if (satir.isBlank() || (no == 1 && Metin.kod(satir).startsWith("DERSKODU"))) continue;
            String[] s = Arrays.stream(satir.split(";", -1)).map(x -> x.trim().replaceAll("^\"|\"$", "").trim()).toArray(String[]::new);
            String hata = csvHatasi(s);
            if (hata != null) {
                hatalar.add("Satır " + no + ": " + hata);
                continue;
            }
            if (dersler.findByAramaKodu(Metin.kod(s[0])).isEmpty()) yeniDers++;
            Ders d = dersKaydet(s[0], s[1], s[2]);
            String isbn = Metin.isbn13(s[3]);
            String metin = Metin.sade(s[4] + " " + s[5]);
            Kitap k = isbn != null ? kitaplar.findByIsbn(isbn).orElse(null)
                    : kitaplar.findTop50ByAramaMetniContainingOrderByAd(metin).stream().filter(x -> x.getAramaMetni().startsWith(metin)).findFirst().orElse(null);
            if (k == null) {
                k = new Kitap();
                yeniKitap++;
            }
            kitapYaz(k, s[4], s[5], isbn != null ? isbn : k.getIsbn(), s[6].isEmpty() ? null : Integer.valueOf(s[6]));
            k.setYeniFiyat(new BigDecimal(s[7].replace(',', '.')));
            kitaplar.save(k);
            if (bagKur(d, k, DersKitap.KaynakTuru.valueOf(Metin.kod(s[8])), true)) yeniBag++;
        }
        denetim.yaz(kullanicilar.getReferenceById(yonetici), "CSV_YUKLENDI", yeniDers + " ders, " + yeniKitap + " kitap, " + yeniBag + " bağ");
        return new CsvSonucu(yeniDers, yeniKitap, yeniBag, hatalar);
    }

    private static String csvHatasi(String[] s) {
        if (s.length != 9) return "9 sütun olmalı, " + s.length + " sütun var.";
        if (!s[0].matches("\\p{L}{2,5}[- ]?\\d{3,4}")) return "ders kodu BMT-315 biçiminde olmalı.";
        if (s[1].isEmpty() || s[1].length() > 160 || s[2].isEmpty() || s[2].length() > 120) return "ders adı ya da bölüm eksik veya çok uzun.";
        if (!s[3].isEmpty() && Metin.isbn13(s[3]) == null) return "ISBN geçersiz.";
        if (s[4].isEmpty() || s[4].length() > 240 || s[5].isEmpty() || s[5].length() > 240) return "kitap adı ya da yazar eksik veya çok uzun.";
        if (!s[6].isEmpty() && !s[6].matches("[1-9]\\d{0,2}")) return "baskı pozitif tam sayı olmalı.";
        if (!s[7].matches("[1-9]\\d{0,5}([.,]\\d{1,2})?")) return "yeni fiyat geçersiz.";
        if (!Set.of("ZORUNLU", "YARDIMCI").contains(Metin.kod(s[8]))) return "kaynak türü ZORUNLU ya da YARDIMCI olmalı.";
        return null;
    }

    // ---- UC13 ----

    @Transactional
    public void kutuphaneKaydet(Long yonetici, Long kitapId, Istekler.Kutuphane istek) {
        Kitap kitap = kitaplar.findById(kitapId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kitap bulunamadı."));
        var k = kutuphane.findById(kitapId).orElseGet(KutuphaneKopyasi::new);
        k.setKitapId(kitapId);
        k.setKopyaSayisi(istek.kopyaSayisi());
        k.setYerNo(Metin.bosIseNull(istek.yerNo()));
        k.setGuncellenmeTarihi(Instant.now());
        kutuphane.save(k);
        denetim.yaz(kullanicilar.getReferenceById(yonetici), "KUTUPHANE_GUNCELLENDI", kitap.getAd() + ": " + istek.kopyaSayisi() + " kopya");
    }
}
