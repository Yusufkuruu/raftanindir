package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Teklif;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TeklifDepo extends JpaRepository<Teklif, Long> {
    /** Kilit alınmadan önce varlığı yüklememek için yalnızca kimlikleri okur. */
    @Query("select t.ilan.ilanId, t.takasIlani.ilanId from Teklif t where t.teklifId = :id")
    List<Object[]> ilanKimlikleri(Long id);

    @Query("select t from Teklif t where t.durum in :durumlar and (t.ilan.ilanId in :ilanlar or t.takasIlani.ilanId in :ilanlar)")
    List<Teklif> ilgiliTeklifler(Collection<Long> ilanlar, Collection<Teklif.Durum> durumlar);

    @Query("select t from Teklif t where t.ilan.ilanId = :ilanId and t.alici.kullaniciId = :aliciId and t.durum in :durumlar")
    Optional<Teklif> aciktakiTeklif(Long ilanId, Long aliciId, Collection<Teklif.Durum> durumlar);

    @EntityGraph(attributePaths = {"ilan", "ilan.kitap", "ilan.satici", "alici"})
    List<Teklif> findByAlici_KullaniciIdOrderByOlusturmaDesc(Long aliciId);

    @EntityGraph(attributePaths = {"ilan", "ilan.kitap", "ilan.satici", "alici"})
    List<Teklif> findByIlan_Satici_KullaniciIdOrderByOlusturmaDesc(Long saticiId);

    boolean existsByIlan_IlanIdAndAlici_KullaniciId(Long ilanId, Long aliciId);

    @Query("select t.teklifId from Teklif t where t.durum in :durumlar and t.sonGecerlilik < :an")
    List<Long> suresiGecenler(Collection<Teklif.Durum> durumlar, Instant an);

    @Query("select t.teklifId from Teklif t where t.alici.kullaniciId = :aliciId and t.durum in :durumlar")
    List<Long> aliciTeklifleri(Long aliciId, Collection<Teklif.Durum> durumlar);
}
