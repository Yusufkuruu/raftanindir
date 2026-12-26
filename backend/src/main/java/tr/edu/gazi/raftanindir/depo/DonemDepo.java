package tr.edu.gazi.raftanindir.depo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Donem;

import java.util.List;
import java.util.Optional;

public interface DonemDepo extends JpaRepository<Donem, Long> {
    Optional<Donem> findByDurum(Donem.Durum durum);

    boolean existsByAd(String ad);

    List<Donem> findAllByOrderByBaslangicDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Donem d where d.donemId = :id")
    Optional<Donem> kilitle(Long id);
}
