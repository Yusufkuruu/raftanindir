package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Ders {
    @Id
    private String dersKodu;
    private String aramaKodu;
    private String ad;
    private String bolum;
    private boolean aktif = true;
}
