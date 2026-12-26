package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.util.Optional;

public interface KullaniciDepo extends JpaRepository<Kullanici, Long> {
    Optional<Kullanici> findByEposta(String eposta);

    boolean existsByRol(Kullanici.Rol rol);
}
