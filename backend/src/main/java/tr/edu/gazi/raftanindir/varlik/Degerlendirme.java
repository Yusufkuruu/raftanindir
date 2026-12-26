package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class Degerlendirme {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long degerlendirmeId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "islem_id")
    private Islem islem;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "satici_id")
    private Kullanici satici;
    private int puan;
    private String yorum;
    private Instant zaman = Instant.now();
}
