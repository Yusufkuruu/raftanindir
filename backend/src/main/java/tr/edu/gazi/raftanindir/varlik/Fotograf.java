package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Fotograf {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long fotografId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ilan_id")
    private Ilan ilan;
    private String dosyaYolu;
    private int sira;
}
