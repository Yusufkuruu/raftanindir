package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class Sikayet {
    public enum Sebep {YANLIS_BILGI, KORSAN_KOPYA, UYGUNSUZ_ICERIK, DOLANDIRICILIK, DIGER}

    public enum Durum {ACIK, KABUL, REDDEDILDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long sikayetId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ilan_id")
    private Ilan ilan;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sikayet_eden_id")
    private Kullanici sikayetEden;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "karar_veren_id")
    private Kullanici kararVeren;
    @Enumerated(EnumType.STRING)
    private Sebep sebep;
    private String aciklama;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.ACIK;
    private String karar;
    private Instant olusturma = Instant.now();
    private Instant kararZamani;
}
