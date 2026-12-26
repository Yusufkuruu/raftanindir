package tr.edu.gazi.raftanindir.ayar;

import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.ortak.Metin;
import tr.edu.gazi.raftanindir.servis.IlanServisi;
import tr.edu.gazi.raftanindir.servis.KatalogServisi;
import tr.edu.gazi.raftanindir.servis.TalepServisi;
import tr.edu.gazi.raftanindir.varlik.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** İlk açılışta dönem ve yönetici hesabını hazırlar; DEMO_VERISI=true ise örnek veri ekler. */
@Component
@Order(1)
public class BaslangicVerisi implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BaslangicVerisi.class);
    public static final String DEMO_PAROLA = "Demo1234";

    private final RaftanAyarlari ayar;
    private final KullaniciDepo kullanicilar;
    private final DonemDepo donemler;
    private final DersDepo dersler;
    private final KitapDepo kitaplar;
    private final KutuphaneKopyasiDepo kutuphane;
    private final KatalogServisi katalog;
    private final IlanServisi ilanServisi;
    private final TalepServisi talepServisi;
    private final PasswordEncoder kodlayici;
    private final EntityManager em;

    public BaslangicVerisi(RaftanAyarlari ayar, KullaniciDepo kullanicilar, DonemDepo donemler, DersDepo dersler, KitapDepo kitaplar,
                           KutuphaneKopyasiDepo kutuphane, KatalogServisi katalog, IlanServisi ilanServisi, TalepServisi talepServisi,
                           PasswordEncoder kodlayici, EntityManager em) {
        this.ayar = ayar;
        this.kullanicilar = kullanicilar;
        this.donemler = donemler;
        this.dersler = dersler;
        this.kitaplar = kitaplar;
        this.kutuphane = kutuphane;
        this.katalog = katalog;
        this.ilanServisi = ilanServisi;
        this.talepServisi = talepServisi;
        this.kodlayici = kodlayici;
        this.em = em;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (donemler.count() == 0) {
            var d = new Donem();
            d.setAd("2026-2027 Güz");
            d.setBaslangic(LocalDate.of(2026, 9, 21));
            d.setBitis(LocalDate.of(2027, 1, 22));
            donemler.save(d);
        }
        if (Metin.bosIseNull(ayar.yoneticiEposta()) != null && Metin.bosIseNull(ayar.yoneticiParola()) != null && !kullanicilar.existsByRol(Kullanici.Rol.YONETICI)) {
            kullanici("Sistem Yöneticisi", ayar.yoneticiEposta().trim().toLowerCase(Locale.ROOT), ayar.yoneticiParola(), Kullanici.Rol.YONETICI);
        }
        if (ayar.demoVerisi() && dersler.count() == 0) demo();
    }

    private Kullanici kullanici(String ad, String eposta, String parola, Kullanici.Rol rol) {
        var k = new Kullanici();
        k.setAdSoyad(ad);
        k.setEposta(eposta);
        k.setParolaOzeti(kodlayici.encode(parola));
        k.setRol(rol);
        k.setDurum(Kullanici.Durum.AKTIF);
        return kullanicilar.save(k);
    }

    /** Fiyatlar ve kişiler örnektir. Demo adresleri gerçek posta kutusu olmayan ".test" alan adını kullanır. */
    private void demo() {
        Long yonetici = kullanici("Demo Yönetici", "yonetici@demo.test", DEMO_PAROLA, Kullanici.Rol.YONETICI).getKullaniciId();
        Long elif = kullanici("Elif Demir", "elif@demo.test", DEMO_PAROLA, Kullanici.Rol.OGRENCI).getKullaniciId();
        Long mert = kullanici("Mert Kaya", "mert@demo.test", DEMO_PAROLA, Kullanici.Rol.OGRENCI).getKullaniciId();
        Long zeynep = kullanici("Zeynep Aydın", "zeynep@demo.test", DEMO_PAROLA, Kullanici.Rol.OGRENCI).getKullaniciId();
        Long can = kullanici("Can Yıldız", "can@demo.test", DEMO_PAROLA, Kullanici.Rol.OGRENCI).getKullaniciId();

        String b = "Bilgisayar Mühendisliği";
        String csv = String.join("\n",
                "BMT-315;Yazılım Mühendisliği;" + b + ";9780133943030;Software Engineering;Ian Sommerville;10;1450;ZORUNLU",
                "BMT-315;Yazılım Mühendisliği;" + b + ";9780201633610;Design Patterns;Erich Gamma, Richard Helm, Ralph Johnson, John Vlissides;1;1200;YARDIMCI",
                "BMT-311;Veri Tabanı Yönetim Sistemleri;" + b + ";9780078022159;Database System Concepts;Abraham Silberschatz, Henry Korth, S. Sudarshan;7;1600;ZORUNLU",
                "BMT-317;Algoritmalar;" + b + ";9780262033848;Introduction to Algorithms;Thomas Cormen, Charles Leiserson, Ronald Rivest, Clifford Stein;3;1800;ZORUNLU",
                "BMT-305;Biçimsel Diller ve Otomata;" + b + ";9781133187790;Introduction to the Theory of Computation;Michael Sipser;3;1350;ZORUNLU",
                "BMT-321;Bilgisayar Ağları;" + b + ";9780133594140;Computer Networking: A Top-Down Approach;James Kurose, Keith Ross;7;1500;ZORUNLU",
                "BMT-210;Nesne Tabanlı Programlama;" + b + ";9780132350884;Clean Code;Robert C. Martin;1;950;ZORUNLU",
                "BMT-210;Nesne Tabanlı Programlama;" + b + ";9780134685991;Effective Java;Joshua Bloch;3;1100;YARDIMCI",
                "BMT-322;İşletim Sistemleri;" + b + ";9780133591620;Modern Operating Systems;Andrew Tanenbaum, Herbert Bos;4;1700;ZORUNLU",
                "BMT-315;Yazılım Mühendisliği;" + b + ";9780132350884;Clean Code;Robert C. Martin;1;950;YARDIMCI");
        var sonuc = katalog.csvYukle(yonetici, csv);
        if (!sonuc.hatalar().isEmpty()) throw new IllegalStateException(sonuc.hatalar().toString());

        kopya("9780133943030", 3, "QA76.758 .S657");
        kopya("9780262033848", 5, "QA76.6 .I5858");
        kopya("9780078022159", 0, "QA76.9.D3 S5637");

        katalog.dersleriSec(elif, List.of("BMT-315", "BMT-311", "BMT-317"));
        katalog.dersleriSec(mert, List.of("BMT-315", "BMT-305", "BMT-321"));
        katalog.dersleriSec(zeynep, List.of("BMT-311", "BMT-322"));
        katalog.dersleriSec(can, List.of("BMT-317", "BMT-210"));

        ilan(mert, "9780262033848", "BMT-317", Ilan.Tur.SATIS, KitapDurumu.IYI, "850", "İlk beş bölümde kurşun kalemle notlar var, sayfaları eksiksiz.");
        ilan(zeynep, "9780133943030", "BMT-315", Ilan.Tur.SATIS, KitapDurumu.YENI_GIBI, "980", "Bir dönem kullandım, altı çizili yer yok.");
        ilan(can, "9780133943030", "BMT-315", Ilan.Tur.SATIS, KitapDurumu.ORTA, "480", "Kapak köşeleri yıpranmış, içinde fosforlu kalem var.");
        ilan(mert, "9780132350884", "BMT-210", Ilan.Tur.TAKAS, KitapDurumu.IYI, null, "Effective Java ya da işletim sistemleri kitabıyla takas olur.");
        ilan(zeynep, "9780134685991", "BMT-210", Ilan.Tur.SATIS, KitapDurumu.IYI, "520", "Temiz kullanıldı.");
        ilan(can, "9781133187790", "BMT-305", Ilan.Tur.BAGIS, KitapDurumu.YIPRANMIS, null, "Cildi gevşek ama okunuyor. İhtiyacı olan alsın.");
        ilan(zeynep, "9780133594140", "BMT-321", Ilan.Tur.SATIS, KitapDurumu.IYI, "700", "Bölüm sonu soruları çözülmemiş.");

        talepServisi.talepEt(elif, new Istekler.Talep(kitapId("9780078022159"), new BigDecimal("900")));
        talepServisi.talepEt(can, new Istekler.Talep(kitapId("9780078022159"), null));
        gecmisSatis(zeynep, elif, "9780133591620", "BMT-322", "750", 5, "Kitap anlattığı gibiydi, buluşmaya zamanında geldi.");
        gecmisSatis(mert, can, "9780201633610", "BMT-315", "600", 4, "Sorunsuz teslim.");
        em.flush();
        log.info("Demo verisi eklendi. Hesaplar: elif / mert / zeynep / can / yonetici @demo.test, parola: {}", DEMO_PAROLA);
    }

    private Long kitapId(String isbn) {
        return kitaplar.findByIsbn(isbn).orElseThrow().getKitapId();
    }

    private void kopya(String isbn, int sayi, String yer) {
        var k = new KutuphaneKopyasi();
        k.setKitapId(kitapId(isbn));
        k.setKopyaSayisi(sayi);
        k.setYerNo(yer);
        k.setGuncellenmeTarihi(Instant.now());
        kutuphane.save(k);
    }

    private void ilan(Long satici, String isbn, String ders, Ilan.Tur tur, KitapDurumu durum, String fiyat, String aciklama) {
        ilanServisi.olustur(satici, new Istekler.Ilan(kitapId(isbn), ders, tur, durum, fiyat == null ? null : new BigDecimal(fiyat), aciklama), true);
    }

    private void gecmisSatis(Long satici, Long alici, String isbn, String ders, String tutar, int puan, String yorum) {
        var i = new Ilan();
        i.setSatici(kullanicilar.getReferenceById(satici));
        i.setKitap(kitaplar.findById(kitapId(isbn)).orElseThrow());
        i.setDers(dersler.findById(ders).orElseThrow());
        i.setTur(Ilan.Tur.SATIS);
        i.setKitapDurumu(KitapDurumu.IYI);
        i.setFiyat(new BigDecimal(tutar));
        i.setDurum(Ilan.Durum.KAPANDI);
        i.setSonlanma(Instant.now());
        em.persist(i);
        var t = new Teklif();
        t.setIlan(i);
        t.setAlici(kullanicilar.getReferenceById(alici));
        t.setFiyat(i.getFiyat());
        t.setDurum(Teklif.Durum.KABUL);
        t.setSonGecerlilik(Instant.now());
        em.persist(t);
        var s = new Islem();
        s.setTeklif(t);
        s.setIlan(i);
        s.setTutar(i.getFiyat());
        s.setDurum(Islem.Durum.TAMAMLANDI);
        s.setAliciOnay(true);
        s.setSaticiOnay(true);
        s.setRezerveBitis(Instant.now());
        s.setTamamlanma(Instant.now());
        em.persist(s);
        var d = new Degerlendirme();
        d.setIslem(s);
        d.setSatici(i.getSatici());
        d.setPuan(puan);
        d.setYorum(yorum);
        em.persist(d);
    }
}
