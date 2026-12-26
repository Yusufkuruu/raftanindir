package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Component;
import tr.edu.gazi.raftanindir.depo.IlanDepo;
import tr.edu.gazi.raftanindir.depo.TalepDepo;
import tr.edu.gazi.raftanindir.dto.Yanitlar.FiyatOnerisi;
import tr.edu.gazi.raftanindir.varlik.Ilan;
import tr.edu.gazi.raftanindir.varlik.Kitap;
import tr.edu.gazi.raftanindir.varlik.KitapDurumu;
import tr.edu.gazi.raftanindir.varlik.Talep;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * İK-1: öneri = yeni fiyat x durum katsayısı x talep çarpanı.
 * Talep çarpanı, açık talep ile yayındaki ilan farkının her biri için %5 değişir ve 0,80 - 1,20 arasında kalır.
 */
@Component
public class FiyatOnerici {
    private static final BigDecimal ALT = new BigDecimal("0.80");
    private static final BigDecimal UST = new BigDecimal("1.20");
    private static final BigDecimal ADIM = new BigDecimal("0.05");

    private final TalepDepo talepler;
    private final IlanDepo ilanlar;

    public FiyatOnerici(TalepDepo talepler, IlanDepo ilanlar) {
        this.talepler = talepler;
        this.ilanlar = ilanlar;
    }

    public BigDecimal hesapla(Kitap kitap, KitapDurumu durum) {
        return oner(kitap, durum).fiyat();
    }

    public FiyatOnerisi oner(Kitap kitap, KitapDurumu durum) {
        long talep = talepler.countByKitap_KitapIdAndDurum(kitap.getKitapId(), Talep.Durum.ACIK);
        long arz = ilanlar.countByKitap_KitapIdAndDurum(kitap.getKitapId(), Ilan.Durum.YAYINDA);
        BigDecimal carpan = carpan(talep, arz);
        BigDecimal fiyat = kitap.getYeniFiyat().multiply(durum.katsayi).multiply(carpan)
                .setScale(0, RoundingMode.HALF_UP).max(BigDecimal.ONE);
        String gerekce = "Yeni fiyatı %s TL, durum katsayısı %s (%s), talep çarpanı %s (%d açık talep, %d yayında ilan)".formatted(
                tr(kitap.getYeniFiyat()), tr(durum.katsayi), durum.etiket.toLowerCase(java.util.Locale.forLanguageTag("tr")), tr(carpan), talep, arz);
        return new FiyatOnerisi(fiyat, gerekce);
    }

    static BigDecimal carpan(long talep, long arz) {
        return BigDecimal.ONE.add(ADIM.multiply(BigDecimal.valueOf(talep - arz))).max(ALT).min(UST);
    }

    private static String tr(BigDecimal s) {
        return s.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',').replaceAll(",00$", "");
    }
}
