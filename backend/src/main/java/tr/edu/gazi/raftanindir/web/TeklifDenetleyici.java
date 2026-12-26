package tr.edu.gazi.raftanindir.web;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.IslemSatiri;
import tr.edu.gazi.raftanindir.dto.Yanitlar.TeklifSatiri;
import tr.edu.gazi.raftanindir.servis.IslemServisi;
import tr.edu.gazi.raftanindir.servis.Oturum;
import tr.edu.gazi.raftanindir.servis.TeklifServisi;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TeklifDenetleyici {
    private final TeklifServisi teklifler;
    private final IslemServisi islemler;

    public TeklifDenetleyici(TeklifServisi teklifler, IslemServisi islemler) {
        this.teklifler = teklifler;
        this.islemler = islemler;
    }

    @GetMapping("/teklifler")
    Map<String, List<TeklifSatiri>> listele(@AuthenticationPrincipal Oturum o) {
        return teklifler.listele(o.id());
    }

    @PostMapping("/teklifler")
    TeklifSatiri teklifGonder(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.Teklif istek) {
        return teklifler.teklifGonder(o.id(), istek);
    }

    @PostMapping("/teklifler/{id}/yanit")
    TeklifSatiri yanitla(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.TeklifYaniti istek) {
        return teklifler.yanitla(o.id(), id, istek);
    }

    @PostMapping("/teklifler/{id}/karsi-yanit")
    TeklifSatiri karsiTeklifeYanitVer(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @RequestBody Istekler.Onay istek) {
        return teklifler.karsiTeklifeYanitVer(o.id(), id, istek.onay());
    }

    @PostMapping("/teklifler/{id}/geri-cek")
    void geriCek(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        teklifler.geriCek(o.id(), id);
    }

    @GetMapping("/teslimler")
    List<IslemSatiri> teslimler(@AuthenticationPrincipal Oturum o) {
        return islemler.listele(o.id());
    }

    @PutMapping("/teslimler/{id}/bulusma")
    void bulusmaOner(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.Bulusma istek) {
        islemler.bulusmaOner(o.id(), id, istek);
    }

    @PostMapping("/teslimler/{id}/bulusma/yanit")
    void bulusmaYanitla(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @RequestBody Istekler.Onay istek) {
        islemler.bulusmaYanitla(o.id(), id, istek.onay());
    }

    @PostMapping("/teslimler/{id}/onayla")
    void teslimOnayla(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        islemler.teslimOnayla(o.id(), id);
    }

    @PostMapping("/teslimler/{id}/iptal")
    void iptal(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        islemler.iptal(o.id(), id);
    }

    @PostMapping("/teslimler/{id}/degerlendir")
    void degerlendir(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.Degerlendirme istek) {
        islemler.degerlendir(o.id(), id, istek);
    }
}
