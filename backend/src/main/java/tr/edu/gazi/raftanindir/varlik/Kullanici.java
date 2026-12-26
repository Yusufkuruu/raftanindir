package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class Kullanici {
    public enum Rol {OGRENCI, YONETICI}

    public enum Durum {DOGRULANMADI, AKTIF, SILINDI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long kullaniciId;
    private String adSoyad;
    private String eposta;
    private String parolaOzeti;
    @Enumerated(EnumType.STRING)
    private Rol rol = Rol.OGRENCI;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.DOGRULANMADI;
    private Instant kayitTarihi = Instant.now();
    private Instant aydinlatmaOnayi;
    private int hataliGiris;
    private Instant kilitBitis;
}
