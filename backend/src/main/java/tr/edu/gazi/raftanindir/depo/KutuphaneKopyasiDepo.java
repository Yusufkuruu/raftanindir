package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.KutuphaneKopyasi;

public interface KutuphaneKopyasiDepo extends JpaRepository<KutuphaneKopyasi, Long> {
}
