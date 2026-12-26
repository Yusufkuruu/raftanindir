package tr.edu.gazi.raftanindir.web;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.*;
import tr.edu.gazi.raftanindir.servis.IlanServisi;
import tr.edu.gazi.raftanindir.servis.OneriServisi;
import tr.edu.gazi.raftanindir.servis.Oturum;
import tr.edu.gazi.raftanindir.servis.SikayetServisi;
import tr.edu.gazi.raftanindir.varlik.KitapDurumu;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class IlanDenetleyici {
    private final IlanServisi ilanlar;
    private final OneriServisi oneriler;
    private final SikayetServisi sikayetler;

    public IlanDenetleyici(IlanServisi ilanlar, OneriServisi oneriler, SikayetServisi sikayetler) {
        this.ilanlar = ilanlar;
        this.oneriler = oneriler;
        this.sikayetler = sikayetler;
    }

    @GetMapping("/ilanlar/son")
    List<IlanOzeti> son() {
        return ilanlar.sonIlanlar();
    }

    @GetMapping("/ilanlar/benim")
    List<IlanOzeti> benim(@AuthenticationPrincipal Oturum o) {
        return ilanlar.ilanlarim(o.id());
    }

    @GetMapping("/ilanlar/{id:\\d+}")
    IlanDetayi detay(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        return ilanlar.detay(o, id);
    }

    @GetMapping("/fiyat-onerisi")
    FiyatOnerisi fiyat(@RequestParam Long kitapId, @RequestParam KitapDurumu durum) {
        return ilanlar.fiyatOner(kitapId, durum);
    }

    @PostMapping("/ilanlar")
    Map<String, Long> olustur(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.Ilan istek) {
        return Map.of("ilanId", ilanlar.olustur(o.id(), istek, false));
    }

    @PutMapping("/ilanlar/{id}")
    void guncelle(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.Ilan istek) {
        ilanlar.guncelle(o.id(), id, istek);
    }

    @PostMapping("/ilanlar/{id}/yayimla")
    void yayimla(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        ilanlar.yayimla(o.id(), id);
    }

    @PostMapping("/ilanlar/{id}/satildi")
    void satildi(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        ilanlar.satildi(o.id(), id);
    }

    @DeleteMapping("/ilanlar/{id}")
    void kaldir(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        ilanlar.saticiKaldir(o.id(), id);
    }

    @PostMapping("/ilanlar/{id}/fotograflar")
    Map<String, Long> fotografEkle(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @RequestParam MultipartFile dosya) throws IOException {
        return Map.of("fotografId", ilanlar.fotografEkle(o.id(), id, dosya.getBytes()));
    }

    @DeleteMapping("/ilanlar/{id}/fotograflar/{fotografId}")
    void fotografSil(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @PathVariable Long fotografId) {
        ilanlar.fotografSil(o.id(), id, fotografId);
    }

    @GetMapping("/fotograflar/{id}")
    ResponseEntity<byte[]> fotograf(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate()).body(ilanlar.fotograf(id));
    }

    @PostMapping("/ilanlar/{id}/sikayet")
    void sikayet(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.Sikayet istek) {
        sikayetler.sikayetEt(o.id(), id, istek);
    }

    @GetMapping("/oneriler")
    List<OneriSatiri> oneriler(@AuthenticationPrincipal Oturum o) {
        return oneriler.listele(o.id());
    }

    @PostMapping("/oneriler/{id}/onayla")
    Map<String, Long> oneriOnayla(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.OneriOnayi istek) {
        return Map.of("ilanId", oneriler.onayla(o.id(), id, istek));
    }

    @PostMapping("/oneriler/{id}/reddet")
    void oneriReddet(@AuthenticationPrincipal Oturum o, @PathVariable Long id) {
        oneriler.reddet(o.id(), id);
    }
}
