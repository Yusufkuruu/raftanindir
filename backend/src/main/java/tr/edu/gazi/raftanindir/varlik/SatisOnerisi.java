package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
public class SatisOnerisi {
    public enum Durum {BEKLIYOR, ONAYLANDI, REDDEDILDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long oneriId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donem_id")
    private Donem donem;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kitap_id")
    private Kitap kitap;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ders_kodu")
    private Ders ders;
    private BigDecimal onerilenFiyat;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.BEKLIYOR;
}
