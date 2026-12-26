package tr.edu.gazi.raftanindir.depo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.SatisOnerisi;

import java.util.List;
import java.util.Optional;

public interface SatisOnerisiDepo extends JpaRepository<SatisOnerisi, Long> {
    @EntityGraph(attributePaths = {"kitap", "ders", "donem"})
    List<SatisOnerisi> findByKullanici_KullaniciIdAndDurum(Long kullaniciId, SatisOnerisi.Durum durum);

    List<SatisOnerisi> findByDurum(SatisOnerisi.Durum durum);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SatisOnerisi s where s.oneriId = :id")
    Optional<SatisOnerisi> kilitle(Long id);
}
