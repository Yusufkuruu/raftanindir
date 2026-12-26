package tr.edu.gazi.raftanindir.web;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.*;
import tr.edu.gazi.raftanindir.servis.KatalogServisi;
import tr.edu.gazi.raftanindir.servis.Oturum;
import tr.edu.gazi.raftanindir.servis.TalepServisi;
import tr.edu.gazi.raftanindir.varlik.Ilan;
import tr.edu.gazi.raftanindir.varlik.KitapDurumu;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class KatalogDenetleyici {
    private final KatalogServisi katalog;
    private final TalepServisi talepler;

    public KatalogDenetleyici(KatalogServisi katalog, TalepServisi talepler) {
        this.katalog = katalog;
        this.talepler = talepler;
    }

    @GetMapping("/dersler")
    List<DersOzeti> dersler() {
        return katalog.dersler();
    }

    @GetMapping("/dersler/{dersKodu}/kitaplar")
    List<KatalogKitabi> dersinKitaplari(@PathVariable String dersKodu) {
        return katalog.dersinKitaplari(dersKodu);
    }

    @GetMapping("/derslerim")
    List<AlinanDers> derslerim(@AuthenticationPrincipal Oturum o) {
        return katalog.derslerim(o.id());
    }

    @PutMapping("/derslerim")
    void dersleriSec(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.Derslerim istek) {
        katalog.dersleriSec(o.id(), istek.dersKodlari());
    }

    @GetMapping("/ara")
    Arama ara(@AuthenticationPrincipal Oturum o, @RequestParam String q, @RequestParam(required = false) Ilan.Tur tur,
              @RequestParam(required = false) KitapDurumu enAzDurum, @RequestParam(required = false) BigDecimal azamiFiyat,
              @RequestParam(required = false) String sirala) {
        return katalog.ara(o.id(), q, new KatalogServisi.Filtre(tur, enAzDurum, azamiFiyat, sirala));
    }

    @GetMapping("/kitap-bilgi/{isbn}")
    KitapBilgisi kitapBilgi(@PathVariable String isbn) {
        return katalog.isbnSorgula(isbn);
    }

    @PostMapping("/kitaplar")
    KitapOzeti kitapEkle(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.KitapBildir istek) {
        return katalog.kitapEkle(o.id(), istek, false);
    }

    @GetMapping("/talepler")
    List<TalepSatiri> taleplerim(@AuthenticationPrincipal Oturum o) {
        return talepler.listele(o.id());
    }

    @PostMapping("/talepler")
    void talepEt(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.Talep istek) {
        talepler.talepEt(o.id(), istek);
    }

    @DeleteMapping("/talepler/{id}")
    void talepKapat(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        talepler.kapat(o.id(), id);
    }
}
