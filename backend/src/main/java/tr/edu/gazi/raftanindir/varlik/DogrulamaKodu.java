package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class DogrulamaKodu {
    public enum Amac {KAYIT, PAROLA}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long kodId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;
    @Enumerated(EnumType.STRING)
    private Amac amac;
    private String kodOzeti;
    private Instant sonGecerlilik;
    private int deneme;
}
