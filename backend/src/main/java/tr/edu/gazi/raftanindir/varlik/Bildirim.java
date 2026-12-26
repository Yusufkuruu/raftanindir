package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class Bildirim {
    public enum Tur {TEKLIF, ISLEM, BULUSMA, MESAJ, ILAN, TALEP, SIKAYET, ONERI}

    public enum EpostaDurumu {BEKLIYOR, GONDERILDI, BASARISIZ}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long bildirimId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;
    @Enumerated(EnumType.STRING)
    private Tur tur;
    private String icerik;
    /** Arayüzde açılacak sayfa. */
    private String baglanti;
    private boolean okundu;
    @Enumerated(EnumType.STRING)
    private EpostaDurumu epostaDurumu = EpostaDurumu.BEKLIYOR;
    private int denemeSayisi;
    private Instant zaman = Instant.now();
}
