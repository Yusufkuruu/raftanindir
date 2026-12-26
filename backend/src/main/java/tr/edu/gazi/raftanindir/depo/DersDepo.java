package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Ders;

import java.util.List;
import java.util.Optional;

public interface DersDepo extends JpaRepository<Ders, String> {
    List<Ders> findAllByOrderByDersKodu();

    List<Ders> findByAktifTrueOrderByDersKodu();

    List<Ders> findByAktifTrueAndAramaKoduStartingWithOrderByDersKodu(String aramaKodu);

    Optional<Ders> findByAramaKodu(String aramaKodu);
}
