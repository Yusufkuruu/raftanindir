package tr.edu.gazi.raftanindir;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.servis.*;
import tr.edu.gazi.raftanindir.varlik.Ilan;
import tr.edu.gazi.raftanindir.varlik.KitapDurumu;
import tr.edu.gazi.raftanindir.varlik.Sikayet;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Şikâyet, dönem bitirme, katalog, arama ve hesap silme kuralları. */
class YonetimTest extends TemelTest {
    @Autowired
    SikayetServisi sikayetler;
    @Autowired
    DonemIslemi donem;
    @Autowired
    OneriServisi oneriler;
    @Autowired
    KatalogServisi katalog;
    @Autowired
    IlanServisi ilanlar;
    @Autowired
    HesapServisi hesap;
    @Autowired
    RaporServisi raporlar;
    @Autowired
    TalepServisi talepler;
    @Autowired
    MesajServisi mesajlar;

    private void sikayet(Long kisi, Long ilan) {
        sikayetler.sikayetEt(kisi, ilan, new Istekler.Sikayet(Sikayet.Sebep.YANLIS_BILGI, null));
    }

    private void ucSikayet(Long ilan) {
        sikayet(elif, ilan);
        assertThatThrownBy(() -> sikayet(elif, ilan)).as("aynı kişi iki kez").isInstanceOf(IsKuraliHatasi.class);
        sikayet(can, ilan);
        assertThat(durum("ilan", ilan)).isEqualTo("YAYINDA");
        sikayet(zeynep, ilan);
        assertThat(durum("ilan", ilan)).isEqualTo("INCELEMEDE");
    }

    @Test
    void ucSikayetIncelemeyeAlirHepsiReddedilinceYayinaDoner() {
        Long i = ilan(mert, "Introduction to Algorithms");
        ucSikayet(i);
        var liste = sikayetler.listele();
        for (int n = 0; n < 3; n++) {
            assertThat(durum("ilan", i)).isEqualTo("INCELEMEDE");
            sikayetler.kararVer(yonetici, liste.get(n).sikayetId(), new Istekler.SikayetKarari(false, "Bilgiler doğru"));
        }
        assertThat(durum("ilan", i)).isEqualTo("YAYINDA");
    }

    @Test
    void kaldirmaKarariIlaniVeTeklifleriKapatir() {
        Long i = ilan(mert, "Introduction to Algorithms");
        Long t = teklif(elif, i, "800");
        ucSikayet(i);
        sikayetler.kararVer(yonetici, sikayetler.listele().get(0).sikayetId(), new Istekler.SikayetKarari(true, "Korsan kopya"));
        assertThat(durum("ilan", i)).isEqualTo("KALDIRILDI");
        assertThat(durum("teklif", t)).isEqualTo("REDDEDILDI");
        assertThat(sikayetler.listele()).allMatch(s -> s.durum() == Sikayet.Durum.KABUL);
    }

    private Istekler.DonemBitir bahar(Long id, String ad) {
        return new Istekler.DonemBitir(id, ad, LocalDate.of(2027, 2, 8), LocalDate.of(2027, 6, 11));
    }

    @Test
    void donemBitirOneriUretirTalepKapatirYeniDonemAcar() {
        var once = donem.onizle();
        assertThat(once.ogrenciSayisi()).isEqualTo(4);
        var s = donem.bitir(yonetici, bahar(once.donem().donemId(), "2026-2027 Bahar"));
        assertThat(s.oneriSayisi()).isEqualTo((int) once.oneriSayisi());
        assertThat(s.kapananTalep()).isEqualTo(2);
        assertThat(s.gonderilenEposta()).isEqualTo(4);
        assertThat(s.basarisizEposta()).isZero();
        assertThat(db.queryForObject("select count(*) from kullanici_ders where durum = 'ALIYOR'", Integer.class)).isZero();
        assertThat(donem.onizle().donem().ad()).isEqualTo("2026-2027 Bahar");
        // Elif üç ders alıyordu, hiçbirinin kitabını satışa koymamıştı
        assertThat(oneriler.listele(elif)).hasSize(3);
        // Mert Computer Networking önerisi alır; Clean Code dışında satışta olanlar önerilmez
        assertThat(oneriler.listele(mert)).extracting(o -> o.kitap().ad()).doesNotContain("Introduction to Algorithms");
        assertThatThrownBy(() -> donem.bitir(yonetici, bahar(once.donem().donemId(), "2027-2028 Güz"))).as("ikinci kez").isInstanceOf(IsKuraliHatasi.class);

        var o = oneriler.listele(elif).get(0);
        Long ilan = oneriler.onayla(elif, o.oneriId(), new Istekler.OneriOnayi(KitapDurumu.IYI, o.onerilenFiyat(), null));
        assertThat(durum("ilan", ilan)).isEqualTo("YAYINDA");
        assertThatThrownBy(() -> oneriler.reddet(elif, o.oneriId())).isInstanceOf(IsKuraliHatasi.class);
    }

    @Test
    void donemBitirmeYaridaKalirsaHicbirSeyDegismez() {
        var once = donem.onizle();
        // Yeni dönemin açılması (son adım) veritabanında hata versin
        db.execute("alter table donem add constraint deneme check (ad <> 'HATA')");
        try {
            assertThatThrownBy(() -> donem.bitir(yonetici, bahar(once.donem().donemId(), "HATA"))).isInstanceOf(Exception.class);
        } finally {
            db.execute("alter table donem drop constraint deneme");
        }
        assertThat(donem.onizle()).isEqualTo(once);
        assertThat(db.queryForObject("select count(*) from satis_onerisi", Integer.class)).isZero();
    }

    @Test
    void aramaDersKoduYaziminaBakmaz() {
        var f = new KatalogServisi.Filtre(null, null, null, "fiyat");
        for (String q : new String[]{"BMT-315", "bmt 315", "bmt315"}) {
            var a = katalog.ara(elif, q, f);
            assertThat(a.dersler()).hasSize(1);
            assertThat(a.kitaplar().get(0).kitap().ad()).isEqualTo("Software Engineering");
            assertThat(a.kitaplar().get(0).ilanSayisi()).isEqualTo(2);
            assertThat(a.ilanlar().get(1).fiyat()).isEqualByComparingTo("480"); // ilk sırada takas (0 TL)
        }
        assertThat(katalog.ara(elif, "sommerville", f).kitaplar()).hasSize(1);
        var suzulmus = katalog.ara(elif, "bmt315", new KatalogServisi.Filtre(Ilan.Tur.SATIS, KitapDurumu.IYI, new BigDecimal("1000"), null));
        assertThat(suzulmus.ilanlar()).hasSize(1);
    }

    @Test
    void fiyatOnerisiTalebeGoreDegisir() {
        Long kitap = db.queryForObject("select kitap_id from kitap where ad = 'Database System Concepts'", Long.class);
        // 1600 x 0,50 x (1 + 0,05 x 2 talep) = 880
        assertThat(ilanlar.fiyatOner(kitap, KitapDurumu.IYI).fiyat()).isEqualByComparingTo("880");
    }

    @Test
    void uygunIlanTalepSahibineHaberVerir() {
        Long kitap = db.queryForObject("select kitap_id from kitap where ad = 'Database System Concepts'", Long.class);
        ilanlar.olustur(mert, new Istekler.Ilan(kitap, "BMT-311", Ilan.Tur.SATIS, KitapDurumu.IYI, new BigDecimal("950"), null), true);
        // Elif'in üst sınırı 900, Can'ın sınırı yok
        assertThat(db.queryForList("select kullanici_id from bildirim where tur = 'TALEP'", Long.class)).containsExactly(can);
    }

    @Test
    void csvHataliSatiriAtlarDigerleriniEkler() {
        var s = katalog.csvYukle(yonetici, """
                dersKodu;dersAdi;bolum;isbn;kitapAdi;yazar;baski;yeniFiyat;kaynakTuru
                MAT 201;Diferansiyel Denklemler;Bilgisayar Mühendisliği;;Diferansiyel Denklemler;Örnek Yazar;2;420,50;zorunlu
                MAT-202;Lineer Cebir;Bilgisayar Mühendisliği;1234567890123;Lineer Cebir;Örnek Yazar;;400;ZORUNLU
                """);
        assertThat(s.eklenenKitap()).isEqualTo(1);
        assertThat(s.hatalar()).hasSize(1).first().asString().contains("Satır 3", "ISBN");
        assertThat(katalog.ara(elif, "mat201", new KatalogServisi.Filtre(null, null, null, null)).kitaplar()).hasSize(1);
    }

    @Test
    void hesapSilmeKisiselVeriyiTemizler() {
        Long i = ilan(mert, "Introduction to Algorithms");
        Long t = teklif(can, i, "800");
        mesajlar.gonder(can, i, mert, "Merhaba");
        assertThatThrownBy(() -> hesap.hesapSil(can, "yanlis")).isInstanceOf(IsKuraliHatasi.class);
        hesap.hesapSil(can, "Demo1234");
        assertThat(db.queryForMap("select ad_soyad, durum from kullanici where kullanici_id = ?", can))
                .containsEntry("ad_soyad", "Silinmiş kullanıcı").containsEntry("durum", "SILINDI");
        assertThat(db.queryForObject("select count(*) from ilan where satici_id = ? and durum = 'YAYINDA'", Integer.class, can)).isZero();
        assertThat(durum("teklif", t)).isEqualTo("GERI_CEKILDI");
        assertThat(db.queryForList("select metin from mesaj", String.class)).containsExactly("Bu mesaj silindi.");
        assertThat(hesap.ben(can)).isNull();
    }

    @Test
    void surenTeslimVarkenHesapSilinemez() {
        Long t = teklif(elif, ilan(mert, "Introduction to Algorithms"), "850");
        kabul(mert, t);
        assertThatThrownBy(() -> hesap.hesapSil(elif, "Demo1234")).isInstanceOf(IsKuraliHatasi.class);
    }

    @Test
    void saticiTanimadigiKisiyeYazamaz() {
        Long i = ilan(mert, "Introduction to Algorithms");
        assertThatThrownBy(() -> mesajlar.gonder(mert, i, elif, "Kitabı ister misin?")).isInstanceOf(IsKuraliHatasi.class);
        mesajlar.gonder(elif, i, mert, "Kitap duruyor mu?");
        mesajlar.gonder(mert, i, elif, "Duruyor.");
        assertThatThrownBy(() -> mesajlar.gorusme(zeynep, i, elif)).isInstanceOf(IsKuraliHatasi.class);
        assertThat(mesajlar.gorusme(elif, i, mert).mesajlar()).hasSize(2);
    }

    @Test
    void raporlarCalisir() {
        var r = raporlar.rapor();
        assertThat(r.get("enCokTalep").toString()).contains("Database System Concepts");
        assertThat(raporlar.dersCsv()).contains("BMT-322");
    }
}
