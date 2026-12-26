package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Durum geçişleri "İlan Durum Diyagramı"na göre IlanServisi'nde yapılır. */
@Entity
@Getter
@Setter
public class Ilan {
    public enum Tur {SATIS, TAKAS, BAGIS}

    public enum Durum {TASLAK, YAYINDA, REZERVE, INCELEMEDE, KAPANDI, KALDIRILDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ilanId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "satici_id")
    private Kullanici satici;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kitap_id")
    private Kitap kitap;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ders_kodu")
    private Ders ders;
    @Enumerated(EnumType.STRING)
    private Tur tur;
    @Enumerated(EnumType.STRING)
    private KitapDurumu kitapDurumu;
    private BigDecimal fiyat;
    private BigDecimal onerilenFiyat;
    private String aciklama;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.TASLAK;
    private Instant olusturma = Instant.now();
    /** Kapandığı ya da kaldırıldığı an; arşiv süresi buradan sayılır. */
    private Instant sonlanma;
    private boolean arsivlendi;
    @OneToMany(mappedBy = "ilan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sira")
    private List<Fotograf> fotograflar = new ArrayList<>();
}
