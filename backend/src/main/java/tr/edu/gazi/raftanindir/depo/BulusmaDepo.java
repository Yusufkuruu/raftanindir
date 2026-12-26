package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Bulusma;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BulusmaDepo extends JpaRepository<Bulusma, Long> {
    Optional<Bulusma> findByIslem_IslemId(Long islemId);

    List<Bulusma> findByIslem_IslemIdIn(Collection<Long> islemler);
}
