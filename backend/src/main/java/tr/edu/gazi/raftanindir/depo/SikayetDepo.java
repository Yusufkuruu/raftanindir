package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Sikayet;

import java.util.List;

public interface SikayetDepo extends JpaRepository<Sikayet, Long> {
    @EntityGraph(attributePaths = {"ilan", "ilan.kitap", "ilan.satici", "sikayetEden"})
    List<Sikayet> findAllByOrderByOlusturmaDesc();

    List<Sikayet> findByIlan_IlanIdAndDurum(Long ilanId, Sikayet.Durum durum);

    long countByIlan_IlanIdAndDurum(Long ilanId, Sikayet.Durum durum);

    boolean existsByIlan_IlanIdAndSikayetEden_KullaniciId(Long ilanId, Long kullaniciId);
}
