package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class Bulusma {
    public enum Durum {ONERILDI, ONAYLANDI, REDDEDILDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long bulusmaId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "islem_id")
    private Islem islem;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "oneren_id")
    private Kullanici oneren;
    private String yer;
    private Instant zamani;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.ONERILDI;
}
