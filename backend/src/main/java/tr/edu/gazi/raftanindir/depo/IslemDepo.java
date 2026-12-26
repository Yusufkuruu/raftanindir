package tr.edu.gazi.raftanindir.depo;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tr.edu.gazi.raftanindir.varlik.Islem;

import java.time.Instant;
import java.util.List;

public interface IslemDepo extends JpaRepository<Islem, Long> {
    @Query("select i.teklif.ilan.ilanId, i.teklif.takasIlani.ilanId from Islem i where i.islemId = :id")
    List<Object[]> ilanKimlikleri(Long id);

    @EntityGraph(attributePaths = {"ilan", "ilan.kitap", "ilan.satici", "teklif", "teklif.alici"})
    @Query("select i from Islem i where i.teklif.alici.kullaniciId = :kisi or i.ilan.satici.kullaniciId = :kisi order by i.islemId desc")
    List<Islem> kisininIslemleri(Long kisi);

    @Query("select i.islemId from Islem i where i.durum = tr.edu.gazi.raftanindir.varlik.Islem.Durum.DEVAM and i.rezerveBitis < :an")
    List<Long> suresiGecenler(Instant an);

    @Query("select count(i) from Islem i where i.durum = tr.edu.gazi.raftanindir.varlik.Islem.Durum.DEVAM "
            + "and (i.teklif.alici.kullaniciId = :kisi or i.ilan.satici.kullaniciId = :kisi)")
    long surenIslemSayisi(Long kisi);
}
