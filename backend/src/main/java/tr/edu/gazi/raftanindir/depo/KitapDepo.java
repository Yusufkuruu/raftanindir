package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Kitap;

import java.util.List;
import java.util.Optional;

public interface KitapDepo extends JpaRepository<Kitap, Long> {
    Optional<Kitap> findByIsbn(String isbn);

    List<Kitap> findAllByOrderByAd();

    List<Kitap> findTop50ByAramaMetniContainingOrderByAd(String metin);
}
