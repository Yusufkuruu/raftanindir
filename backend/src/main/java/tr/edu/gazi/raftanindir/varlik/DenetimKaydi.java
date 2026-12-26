package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class DenetimKaydi {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long kayitId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;
    private String islem;
    private String hedef;
    private Instant zaman = Instant.now();
}
