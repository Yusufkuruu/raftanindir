package tr.edu.gazi.raftanindir.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.*;
import tr.edu.gazi.raftanindir.servis.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Yalnızca YONETICI rolü erişir (GuvenlikAyari). */
@RestController
@RequestMapping("/api/yonetim")
public class YonetimDenetleyici {
    private final KatalogServisi katalog;
    private final SikayetServisi sikayetler;
    private final DonemIslemi donem;
    private final RaporServisi raporlar;
    private final DenetimServisi denetim;

    public YonetimDenetleyici(KatalogServisi katalog, SikayetServisi sikayetler, DonemIslemi donem, RaporServisi raporlar, DenetimServisi denetim) {
        this.katalog = katalog;
        this.sikayetler = sikayetler;
        this.donem = donem;
        this.raporlar = raporlar;
        this.denetim = denetim;
    }

    @GetMapping("/dersler")
    List<DersOzeti> dersler() {
        return katalog.tumDersler();
    }

    @PostMapping("/dersler")
    DersOzeti dersKaydet(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.Ders istek) {
        return katalog.dersKaydet(o.id(), istek);
    }

    @GetMapping("/kitaplar")
    List<KatalogKitabi> kitaplar() {
        return katalog.tumKitaplar();
    }

    @PostMapping("/kitaplar")
    KitapOzeti kitapEkle(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.KitapBildir istek) {
        return katalog.kitapEkle(o.id(), istek, true);
    }

    @PutMapping("/kitaplar/{id}")
    KitapOzeti kitapDuzelt(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.KitapDuzelt istek) {
        return katalog.kitapDuzelt(o.id(), id, istek);
    }

    @PostMapping("/ders-kitap")
    void bagKaydet(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.DersKitapBagi istek) {
        katalog.bagKaydet(o.id(), istek);
    }

    @DeleteMapping("/ders-kitap/{dersKodu}/{kitapId}")
    void bagSil(@AuthenticationPrincipal Oturum o, @PathVariable String dersKodu, @PathVariable Long kitapId) {
        katalog.bagSil(o.id(), dersKodu, kitapId);
    }

    @PostMapping("/katalog/csv")
    CsvSonucu csv(@AuthenticationPrincipal Oturum o, @RequestParam MultipartFile dosya) throws IOException {
        return katalog.csvYukle(o.id(), new String(dosya.getBytes(), StandardCharsets.UTF_8));
    }

    @PutMapping("/kitaplar/{id}/kutuphane")
    void kutuphane(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.Kutuphane istek) {
        katalog.kutuphaneKaydet(o.id(), id, istek);
    }

    @GetMapping("/sikayetler")
    List<SikayetSatiri> sikayetler() {
        return sikayetler.listele();
    }

    @PostMapping("/sikayetler/{id}/karar")
    void karar(@AuthenticationPrincipal Oturum o, @PathVariable Long id, @Valid @RequestBody Istekler.SikayetKarari istek) {
        sikayetler.kararVer(o.id(), id, istek);
    }

    @GetMapping("/donem")
    DonemOnizleme donemOnizle() {
        return donem.onizle();
    }

    @PostMapping("/donem/bitir")
    DonemSonucu donemBitir(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.DonemBitir istek) {
        return donem.bitir(o.id(), istek);
    }

    @GetMapping("/raporlar")
    Map<String, Object> raporlar() {
        return raporlar.rapor();
    }

    @GetMapping(value = "/raporlar/dersler.csv", produces = "text/csv;charset=UTF-8")
    ResponseEntity<String> raporCsv() {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ders-raporu.csv\"").body(raporlar.dersCsv());
    }

    @GetMapping("/denetim")
    List<DenetimSatiri> denetim() {
        return denetim.listele();
    }
}
