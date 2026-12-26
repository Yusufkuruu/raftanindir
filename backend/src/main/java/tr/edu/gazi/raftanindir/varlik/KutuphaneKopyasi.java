package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Kitap ile bire (sıfır veya bir); anahtarı kitabın anahtarıdır. */
@Entity
@Getter
@Setter
public class KutuphaneKopyasi {
    @Id
    private Long kitapId;
    private int kopyaSayisi;
    private String yerNo;
    private Instant guncellenmeTarihi;
}
