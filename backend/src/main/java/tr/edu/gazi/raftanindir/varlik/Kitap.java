package tr.edu.gazi.raftanindir.varlik;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
public class Kitap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long kitapId;
    private String isbn;
    private String ad;
    private String yazar;
    private Integer baski;
    private BigDecimal yeniFiyat;
    private String aramaMetni;
}
