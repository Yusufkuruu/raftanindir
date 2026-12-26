package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Mesaj;

import java.util.List;

public interface MesajDepo extends JpaRepository<Mesaj, Long> {
    @EntityGraph(attributePaths = {"ilan", "ilan.kitap", "gonderen", "alici"})
    @Query("select m from Mesaj m where m.gonderen.kullaniciId = :kisi or m.alici.kullaniciId = :kisi order by m.zaman desc")
    List<Mesaj> kisininMesajlari(Long kisi);

    @Query("select m from Mesaj m where m.ilan.ilanId = :ilan and ((m.gonderen.kullaniciId = :a and m.alici.kullaniciId = :b) "
            + "or (m.gonderen.kullaniciId = :b and m.alici.kullaniciId = :a)) order by m.zaman")
    List<Mesaj> gorusme(Long ilan, Long a, Long b);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Mesaj m set m.okundu = true where m.ilan.ilanId = :ilan and m.gonderen.kullaniciId = :gonderen "
            + "and m.alici.kullaniciId = :alici and m.okundu = false")
    void okunduYap(Long ilan, Long gonderen, Long alici);

    long countByAlici_KullaniciIdAndOkunduFalse(Long aliciId);

    boolean existsByIlan_IlanIdAndGonderen_KullaniciIdAndAlici_KullaniciId(Long ilanId, Long gonderenId, Long aliciId);

    boolean existsByIlan_IlanIdAndGonderen_KullaniciIdAndAlici_KullaniciIdAndOkunduFalse(Long ilanId, Long gonderenId, Long aliciId);

    void deleteByIlan_IlanId(Long ilanId);
}
