package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.varlik.Bildirim;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BildirimDepo extends JpaRepository<Bildirim, Long> {
    List<Bildirim> findTop50ByKullanici_KullaniciIdOrderByZamanDesc(Long kullaniciId);

    long countByKullanici_KullaniciIdAndOkunduFalse(Long kullaniciId);

    @EntityGraph(attributePaths = "kullanici")
    Optional<Bildirim> findWithKullaniciByBildirimId(Long id);

    @Modifying
    @Query("update Bildirim b set b.okundu = true where b.kullanici.kullaniciId = :kisi and b.okundu = false")
    void tumunuOku(Long kisi);

    @Transactional
    @Modifying
    @Query("update Bildirim b set b.epostaDurumu = :durum, b.denemeSayisi = b.denemeSayisi + 1 where b.bildirimId = :id")
    void epostaSonucu(Long id, Bildirim.EpostaDurumu durum);

    @Query("select b.bildirimId from Bildirim b where b.denemeSayisi < 5 and b.zaman < :sinir "
            + "and b.epostaDurumu <> tr.edu.gazi.raftanindir.varlik.Bildirim.EpostaDurumu.GONDERILDI")
    List<Long> yenidenDenenecekler(Instant sinir);

    void deleteByKullanici_KullaniciId(Long kullaniciId);
}
