package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Degerlendirme;

import java.util.Collection;
import java.util.List;

public interface DegerlendirmeDepo extends JpaRepository<Degerlendirme, Long> {
    @Query("select d.satici.kullaniciId, avg(d.puan), count(d) from Degerlendirme d "
            + "where d.satici.kullaniciId in :saticilar group by d.satici.kullaniciId")
    List<Object[]> ortalamalar(Collection<Long> saticilar);

    List<Degerlendirme> findTop10BySatici_KullaniciIdOrderByZamanDesc(Long saticiId);

    List<Degerlendirme> findByIslem_IslemIdIn(Collection<Long> islemler);

    boolean existsByIslem_IslemId(Long islemId);
}
