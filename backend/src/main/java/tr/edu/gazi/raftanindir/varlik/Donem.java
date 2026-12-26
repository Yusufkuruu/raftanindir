package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class Donem {
    public enum Durum {AKTIF, BITTI}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long donemId;
    private String ad;
    private LocalDate baslangic;
    private LocalDate bitis;
    @Enumerated(EnumType.STRING)
    private Durum durum = Durum.AKTIF;
}
