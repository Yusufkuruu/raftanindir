package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
public class Islem {
    public enum Durum {DEVAM, TAMAMLANDI, IPTAL}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long islemId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teklif_id")
    private Teklif teklif;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ilan_id")
    private Ilan ilan;
    private BigDecimal tutar;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.DEVAM;
    private boolean aliciOnay;
    private boolean saticiOnay;
    private Instant rezerveBitis;
    private Instant tamamlanma;
}
