package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Fotograf;

public interface FotografDepo extends JpaRepository<Fotograf, Long> {
}
