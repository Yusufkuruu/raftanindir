package tr.edu.gazi.raftanindir.depo;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Ilan;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface IlanDepo extends JpaRepository<Ilan, Long> {
    /** Satırları kimlik sırasıyla kilitler; sabit sıra karşılıklı beklemeyi (deadlock) önler. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Ilan i where i.ilanId in :idler order by i.ilanId")
    List<Ilan> kilitle(Collection<Long> idler);

    @EntityGraph(attributePaths = {"kitap", "ders", "satici"})
    List<Ilan> findByDurumAndKitap_KitapIdInOrderByOlusturmaDesc(Ilan.Durum durum, Collection<Long> kitaplar);

    @EntityGraph(attributePaths = {"kitap", "ders", "satici"})
    List<Ilan> findTop12ByDurumOrderByOlusturmaDesc(Ilan.Durum durum);

    @EntityGraph(attributePaths = {"kitap", "ders", "satici"})
    List<Ilan> findBySatici_KullaniciIdAndArsivlendiFalseOrderByOlusturmaDesc(Long saticiId);

    long countByKitap_KitapIdAndDurum(Long kitapId, Ilan.Durum durum);

    @Query("select i.ilanId from Ilan i where i.arsivlendi = false and i.sonlanma < :sinir")
    List<Long> arsivlenecekler(Instant sinir);

    @Query("select i.satici.kullaniciId, i.kitap.kitapId from Ilan i where i.durum in :durumlar")
    List<Object[]> saticiKitapCiftleri(Collection<Ilan.Durum> durumlar);
}
