package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Entity
@Getter
@Setter
public class DersKitap {
    public enum KaynakTuru {ZORUNLU, YARDIMCI}

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Anahtar implements Serializable {
        private String dersKodu;
        private Long kitapId;
    }

    @EmbeddedId
    private Anahtar id = new Anahtar();
    @MapsId("dersKodu")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ders_kodu")
    private Ders ders;
    @MapsId("kitapId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kitap_id")
    private Kitap kitap;
    @Enumerated(EnumType.STRING)
    private KaynakTuru kaynakTuru;
}
