package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tr.edu.gazi.raftanindir.varlik.Donem;
import tr.edu.gazi.raftanindir.varlik.KullaniciDers;

import java.util.List;

public interface KullaniciDersDepo extends JpaRepository<KullaniciDers, KullaniciDers.Anahtar> {
    @EntityGraph(attributePaths = {"ders", "donem"})
    List<KullaniciDers> findByKullanici_KullaniciIdOrderByDonem_BaslangicDescDers_DersKodu(Long kullaniciId);

    @EntityGraph(attributePaths = {"ders", "kullanici"})
    List<KullaniciDers> findByDonemAndDurum(Donem donem, KullaniciDers.Durum durum);

    void deleteByKullanici_KullaniciId(Long kullaniciId);
}
