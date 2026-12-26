package tr.edu.gazi.raftanindir.varlik;

import java.math.BigDecimal;

/** İK-1 fiyat önerisindeki durum katsayıları. */
public enum KitapDurumu {
    YENI_GIBI("0.70", "Yeni gibi"), IYI("0.50", "İyi"), ORTA("0.35", "Orta"), YIPRANMIS("0.20", "Yıpranmış");

    public final BigDecimal katsayi;
    public final String etiket;

    KitapDurumu(String katsayi, String etiket) {
        this.katsayi = new BigDecimal(katsayi);
        this.etiket = etiket;
    }
}
