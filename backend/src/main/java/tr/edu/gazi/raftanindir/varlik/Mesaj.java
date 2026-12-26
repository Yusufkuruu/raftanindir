package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class Mesaj {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long mesajId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ilan_id")
    private Ilan ilan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gonderen_id")
    private Kullanici gonderen;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alici_id")
    private Kullanici alici;
    private String metin;
    private Instant zaman = Instant.now();
    private boolean okundu;
}
