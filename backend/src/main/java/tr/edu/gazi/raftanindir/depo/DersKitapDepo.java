package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.DersKitap;

import java.util.Collection;
import java.util.List;

public interface DersKitapDepo extends JpaRepository<DersKitap, DersKitap.Anahtar> {
    @EntityGraph(attributePaths = {"ders", "kitap"})
    List<DersKitap> findByDers_DersKoduIn(Collection<String> dersKodlari);

    @EntityGraph(attributePaths = {"ders", "kitap"})
    List<DersKitap> findByKitap_KitapIdIn(Collection<Long> kitaplar);
}
