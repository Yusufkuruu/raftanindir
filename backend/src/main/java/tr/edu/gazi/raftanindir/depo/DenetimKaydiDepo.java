package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.DenetimKaydi;

import java.util.List;

public interface DenetimKaydiDepo extends JpaRepository<DenetimKaydi, Long> {
    @EntityGraph(attributePaths = "kullanici")
    List<DenetimKaydi> findTop100ByOrderByZamanDesc();
}
