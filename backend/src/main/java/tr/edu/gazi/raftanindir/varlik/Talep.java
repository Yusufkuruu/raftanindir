package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter
@Setter
public class Talep {
    public enum Durum {ACIK, KARSILANDI, KAPANDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long talepId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kitap_id")
    private Kitap kitap;
    private BigDecimal ustFiyat;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.ACIK;
    private Instant olusturma = Instant.now();
}
