package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Entity
@Getter
@Setter
public class KullaniciDers {
    public enum Durum {ALIYOR, TAMAMLADI}

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Anahtar implements Serializable {
        private Long kullaniciId;
        private String dersKodu;
        private Long donemId;
    }

    @EmbeddedId
    private Anahtar id = new Anahtar();
    @MapsId("kullaniciId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;
    @MapsId("dersKodu")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ders_kodu")
    private Ders ders;
    @MapsId("donemId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donem_id")
    private Donem donem;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.ALIYOR;
}
