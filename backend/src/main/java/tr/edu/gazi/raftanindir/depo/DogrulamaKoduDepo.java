package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.DogrulamaKodu;
import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.util.Optional;

public interface DogrulamaKoduDepo extends JpaRepository<DogrulamaKodu, Long> {
    Optional<DogrulamaKodu> findByKullaniciAndAmac(Kullanici kullanici, DogrulamaKodu.Amac amac);
}
