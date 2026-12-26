package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Durum geçişleri teklif durum diyagramına göre TeklifServisi'nde yapılır. */
@Entity
@Getter
@Setter
public class Teklif {
    public enum Durum {BEKLEMEDE, KARSI_TEKLIF, KABUL, REDDEDILDI, ASKIDA, SURESI_DOLDU, GERI_CEKILDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long teklifId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ilan_id")
    private Ilan ilan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alici_id")
    private Kullanici alici;
    /** Takas teklifinde alıcının karşılık olarak verdiği kendi ilanı. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "takas_ilani_id")
    private Ilan takasIlani;
    private BigDecimal fiyat;
    private String notu;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.BEKLEMEDE;
    private Instant olusturma = Instant.now();
    private Instant sonGecerlilik;
    /** Askıdayken 72 saatlik süre durur; geri dönünce kalan süre eklenir. */
    private Instant askiyaAlinma;
    private BigDecimal karsiFiyat;
    private boolean karsiTeklifVerildi;
}
