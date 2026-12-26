package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Talep;

import java.util.List;
import java.util.Optional;

public interface TalepDepo extends JpaRepository<Talep, Long> {
    long countByKitap_KitapIdAndDurum(Long kitapId, Talep.Durum durum);

    long countByDurum(Talep.Durum durum);

    Optional<Talep> findByKullanici_KullaniciIdAndKitap_KitapIdAndDurum(Long kullaniciId, Long kitapId, Talep.Durum durum);

    @EntityGraph(attributePaths = "kullanici")
    List<Talep> findByKitap_KitapIdAndDurum(Long kitapId, Talep.Durum durum);

    @EntityGraph(attributePaths = "kitap")
    List<Talep> findByKullanici_KullaniciIdOrderByOlusturmaDesc(Long kullaniciId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Talep t set t.durum = tr.edu.gazi.raftanindir.varlik.Talep.Durum.KAPANDI "
            + "where t.durum = tr.edu.gazi.raftanindir.varlik.Talep.Durum.ACIK")
    int acikTalepleriKapat();
}
