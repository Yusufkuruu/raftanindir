package tr.edu.gazi.raftanindir;

import org.junit.jupiter.api.Test;
import tr.edu.gazi.raftanindir.ortak.Metin;

import static org.assertj.core.api.Assertions.assertThat;

class MetinTest {
    @Test
    void isbn() {
        assertThat(Metin.isbn13("978-0-262-03384-8")).isEqualTo("9780262033848");
        assertThat(Metin.isbn13("0262033844")).isEqualTo("9780262033848");
        assertThat(Metin.isbn13("9780262033849")).isNull();
    }

    @Test
    void sadelestirme() {
        assertThat(Metin.sade("İŞLETİM  Sistemleri")).isEqualTo("isletim sistemleri");
        assertThat(Metin.kod("bmt 315")).isEqualTo("BMT315");
    }
}
