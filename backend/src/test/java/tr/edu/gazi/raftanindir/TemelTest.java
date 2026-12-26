package tr.edu.gazi.raftanindir;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tr.edu.gazi.raftanindir.ayar.BaslangicVerisi;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.servis.TeklifServisi;

import java.math.BigDecimal;

/** Her test, demo verisiyle yeniden doldurulmuş gerçek bir PostgreSQL veritabanında başlar. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class TemelTest {
    @Autowired
    JdbcTemplate db;
    @Autowired
    BaslangicVerisi veri;
    @Autowired
    TeklifServisi teklifler;

    Long elif, mert, zeynep, can, yonetici;

    @BeforeEach
    void sifirla() {
        db.execute("""
                truncate kullanici, dogrulama_kodu, ders, kitap, ders_kitap, kutuphane_kopyasi, donem, kullanici_ders, ilan, fotograf, talep,
                satis_onerisi, teklif, islem, bulusma, degerlendirme, mesaj, sikayet, bildirim, denetim_kaydi restart identity cascade""");
        veri.run(null);
        elif = kisi("elif");
        mert = kisi("mert");
        zeynep = kisi("zeynep");
        can = kisi("can");
        yonetici = kisi("yonetici");
    }

    private Long kisi(String ad) {
        return db.queryForObject("select kullanici_id from kullanici where eposta = ?", Long.class, ad + "@demo.test");
    }

    /** Satıcının, adı verilen kitap için ilanı. */
    Long ilan(Long satici, String kitap) {
        return db.queryForObject("select ilan_id from ilan join kitap using (kitap_id) where satici_id = ? and ad = ?", Long.class, satici, kitap);
    }

    String durum(String tablo, Long id) {
        return db.queryForObject("select durum from " + tablo + " where " + tablo + "_id = ?", String.class, id);
    }

    Long teklif(Long alici, Long ilan, String fiyat) {
        return teklifler.teklifGonder(alici, new Istekler.Teklif(ilan, new BigDecimal(fiyat), null, null)).teklifId();
    }

    void kabul(Long satici, Long teklif) {
        teklifler.yanitla(satici, teklif, new Istekler.TeklifYaniti(Istekler.Yanit.KABUL, null));
    }

    Long islem(Long teklif) {
        return db.queryForObject("select islem_id from islem where teklif_id = ?", Long.class, teklif);
    }
}
