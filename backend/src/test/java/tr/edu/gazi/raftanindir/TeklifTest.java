package tr.edu.gazi.raftanindir;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.servis.IslemServisi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Teklif ve ilan durum diyagramlarındaki geçişler. */
class TeklifTest extends TemelTest {
    @Autowired
    IslemServisi islemler;
    Long algoritma;

    @BeforeEach
    void hazirla() {
        algoritma = ilan(mert, "Introduction to Algorithms");
    }

    @Test
    void kabulIlaniAyirirDigerTeklifleriAskiyaAlir() {
        Long a = teklif(elif, algoritma, "800");
        Long b = teklif(can, algoritma, "820");
        kabul(mert, b);
        assertThat(durum("ilan", algoritma)).isEqualTo("REZERVE");
        assertThat(durum("teklif", b)).isEqualTo("KABUL");
        assertThat(durum("teklif", a)).isEqualTo("ASKIDA");
        assertThat(durum("islem", islem(b))).isEqualTo("DEVAM");
        assertThatThrownBy(() -> teklif(zeynep, algoritma, "850")).isInstanceOf(IsKuraliHatasi.class);
    }

    @Test
    void iptalAskidakiTeklifiKalanSuresiyleGeriGetirir() {
        Long a = teklif(elif, algoritma, "800");
        Long b = teklif(can, algoritma, "820");
        kabul(mert, b);
        // Askıda 10 saat geçmiş, ilk sürenin bitmesine de 2 saat kalmış gibi yap
        db.update("update teklif set askiya_alinma = now() - interval '10 hours', son_gecerlilik = now() - interval '8 hours' where teklif_id = ?", a);
        teklifler.suresiGecenler().forEach(teklifler::suresiDoldu);
        assertThat(durum("teklif", a)).as("askıdayken süre işlemez").isEqualTo("ASKIDA");
        islemler.iptal(can, islem(b));
        assertThat(durum("ilan", algoritma)).isEqualTo("YAYINDA");
        assertThat(durum("teklif", a)).isEqualTo("BEKLEMEDE");
        Double saat = db.queryForObject("select extract(epoch from son_gecerlilik - now()) / 3600 from teklif where teklif_id = ?", Double.class, a);
        assertThat(saat).isBetween(1.9, 2.1);
    }

    @Test
    void ikiTarafOnaylayincaIlanKapanirAskidakiReddedilir() {
        Long a = teklif(elif, algoritma, "800");
        Long b = teklif(can, algoritma, "820");
        kabul(mert, b);
        Long s = islem(b);
        islemler.teslimOnayla(mert, s);
        assertThat(durum("islem", s)).isEqualTo("DEVAM");
        assertThatThrownBy(() -> islemler.degerlendir(can, s, new Istekler.Degerlendirme(5, null))).isInstanceOf(IsKuraliHatasi.class);
        islemler.teslimOnayla(can, s);
        assertThat(durum("islem", s)).isEqualTo("TAMAMLANDI");
        assertThat(durum("ilan", algoritma)).isEqualTo("KAPANDI");
        assertThat(durum("teklif", a)).isEqualTo("REDDEDILDI");
        islemler.degerlendir(can, s, new Istekler.Degerlendirme(5, "Teşekkürler"));
        assertThatThrownBy(() -> islemler.degerlendir(can, s, new Istekler.Degerlendirme(1, null))).isInstanceOf(IsKuraliHatasi.class);
    }

    @Test
    void ayniAndaIkiKabuldenYalnizBiriGecer() throws Exception {
        Long a = teklif(elif, algoritma, "800");
        Long b = teklif(can, algoritma, "820");
        var havuz = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Boolean>> isler = List.of(a, b).stream().<Callable<Boolean>>map(t -> () -> {
                try {
                    kabul(mert, t);
                    return true;
                } catch (IsKuraliHatasi h) {
                    return false;
                }
            }).toList();
            int basarili = 0;
            for (var f : havuz.invokeAll(isler)) if (f.get()) basarili++;
            assertThat(basarili).isEqualTo(1);
        } finally {
            havuz.shutdown();
        }
        assertThat(db.queryForObject("select count(*) from islem where ilan_id = ?", Integer.class, algoritma)).isEqualTo(1);
    }

    @Test
    void karsiTeklifYalnizBirKezVerilirVeTutarOlur() {
        Long a = teklif(elif, algoritma, "700");
        var karsi = new Istekler.TeklifYaniti(Istekler.Yanit.KARSI_TEKLIF, new BigDecimal("790"));
        assertThatThrownBy(() -> teklifler.yanitla(mert, a, new Istekler.TeklifYaniti(Istekler.Yanit.KARSI_TEKLIF, new BigDecimal("900"))))
                .as("ilan fiyatını aşamaz").isInstanceOf(IsKuraliHatasi.class);
        teklifler.yanitla(mert, a, karsi);
        assertThat(durum("teklif", a)).isEqualTo("KARSI_TEKLIF");
        assertThatThrownBy(() -> teklifler.yanitla(mert, a, karsi)).isInstanceOf(IsKuraliHatasi.class);
        assertThatThrownBy(() -> teklifler.karsiTeklifeYanitVer(mert, a, true)).as("yalnız alıcı").isInstanceOf(IsKuraliHatasi.class);
        teklifler.karsiTeklifeYanitVer(elif, a, true);
        assertThat(db.queryForObject("select tutar from islem where teklif_id = ?", BigDecimal.class, a)).isEqualByComparingTo("790");
    }

    @Test
    void ikinciTeklifYeniKayitAcmazGunceller() {
        Long a = teklif(elif, algoritma, "700");
        assertThat(teklif(elif, algoritma, "750")).isEqualTo(a);
        assertThat(db.queryForObject("select fiyat from teklif where teklif_id = ?", BigDecimal.class, a)).isEqualByComparingTo("750");
    }

    @Test
    void suresiDolanTeklifKabulEdilemez() {
        Long a = teklif(elif, algoritma, "700");
        db.update("update teklif set son_gecerlilik = now() - interval '1 minute' where teklif_id = ?", a);
        assertThatThrownBy(() -> kabul(mert, a)).isInstanceOf(IsKuraliHatasi.class);
        teklifler.suresiGecenler().forEach(teklifler::suresiDoldu);
        assertThat(durum("teklif", a)).isEqualTo("SURESI_DOLDU");
    }

    @Test
    void yediGunDoluncaIlanYayinaDoner() {
        Long a = teklif(elif, algoritma, "850");
        kabul(mert, a);
        db.update("update islem set rezerve_bitis = now() - interval '1 minute'");
        islemler.suresiGecenler().forEach(islemler::suresiDoldu);
        assertThat(durum("ilan", algoritma)).isEqualTo("YAYINDA");
        assertThat(durum("islem", islem(a))).isEqualTo("IPTAL");
    }

    @Test
    void takasIkiIlaniBirlikteAyirirVeKapatir() {
        Long cleanCode = ilan(mert, "Clean Code");
        Long effectiveJava = ilan(zeynep, "Effective Java");
        Long bekleyen = teklif(elif, effectiveJava, "500");
        Long t = teklifler.teklifGonder(zeynep, new Istekler.Teklif(cleanCode, null, null, effectiveJava)).teklifId();
        kabul(mert, t);
        assertThat(durum("ilan", effectiveJava)).isEqualTo("REZERVE");
        assertThat(durum("teklif", bekleyen)).isEqualTo("ASKIDA");
        islemler.iptal(mert, islem(t));
        assertThat(List.of(durum("ilan", cleanCode), durum("ilan", effectiveJava))).containsOnly("YAYINDA");
        assertThat(durum("teklif", bekleyen)).isEqualTo("BEKLEMEDE");
        Long t2 = teklifler.teklifGonder(zeynep, new Istekler.Teklif(cleanCode, null, null, effectiveJava)).teklifId();
        kabul(mert, t2);
        islemler.teslimOnayla(zeynep, islem(t2));
        islemler.teslimOnayla(mert, islem(t2));
        assertThat(List.of(durum("ilan", cleanCode), durum("ilan", effectiveJava))).containsOnly("KAPANDI");
        assertThat(durum("teklif", bekleyen)).isEqualTo("REDDEDILDI");
    }

    @Test
    void bulusmayiKarsiTarafOnaylar() {
        Long a = teklif(elif, algoritma, "850");
        kabul(mert, a);
        Long s = islem(a);
        var b = new Istekler.Bulusma("Merkez kütüphane girişi", Instant.now().plus(1, ChronoUnit.DAYS));
        islemler.bulusmaOner(elif, s, b);
        assertThatThrownBy(() -> islemler.bulusmaYanitla(elif, s, true)).isInstanceOf(IsKuraliHatasi.class);
        islemler.bulusmaYanitla(mert, s, true);
        assertThat(islemler.listele(elif).get(0).bulusma().durum().name()).isEqualTo("ONAYLANDI");
        assertThatThrownBy(() -> islemler.bulusmaOner(zeynep, s, b)).as("taraf olmayan").isInstanceOf(IsKuraliHatasi.class);
        assertThatThrownBy(() -> islemler.bulusmaOner(elif, s, new Istekler.Bulusma("Kantin", Instant.now().plus(8, ChronoUnit.DAYS))))
                .as("ayırma süresinden sonra").isInstanceOf(IsKuraliHatasi.class);
    }
}
