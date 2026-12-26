package tr.edu.gazi.raftanindir.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.Ben;
import tr.edu.gazi.raftanindir.servis.HesapServisi;
import tr.edu.gazi.raftanindir.servis.Oturum;
import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.util.List;

@RestController
@RequestMapping("/api/hesap")
public class HesapDenetleyici {
    private final HesapServisi servis;
    private final SecurityContextRepository depo;

    public HesapDenetleyici(HesapServisi servis, SecurityContextRepository depo) {
        this.servis = servis;
        this.depo = depo;
    }

    @PostMapping("/kayit")
    void kayit(@Valid @RequestBody Istekler.Kayit istek) {
        servis.kayit(istek);
    }

    @PostMapping("/kod-yenile")
    void kodYenile(@Valid @RequestBody Istekler.Eposta istek) {
        servis.kodYenile(istek.eposta());
    }

    @PostMapping("/dogrula")
    Ben dogrula(@Valid @RequestBody Istekler.Kod istek, HttpServletRequest i, HttpServletResponse y) {
        return oturumAc(servis.dogrula(istek), i, y);
    }

    @PostMapping("/giris")
    Ben giris(@Valid @RequestBody Istekler.Giris istek, HttpServletRequest i, HttpServletResponse y) {
        return oturumAc(servis.giris(istek), i, y);
    }

    private Ben oturumAc(Kullanici k, HttpServletRequest istek, HttpServletResponse yanit) {
        var eski = istek.getSession(false);
        if (eski != null) eski.invalidate(); // oturum sabitleme saldırısına karşı yeni kimlik
        var kimlik = UsernamePasswordAuthenticationToken.authenticated(new Oturum(k.getKullaniciId(), k.getRol()), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + k.getRol())));
        var baglam = SecurityContextHolder.createEmptyContext();
        baglam.setAuthentication(kimlik);
        SecurityContextHolder.setContext(baglam);
        depo.saveContext(baglam, istek, yanit);
        return servis.ben(k.getKullaniciId());
    }

    @PostMapping("/cikis")
    void cikis(HttpServletRequest istek) {
        var o = istek.getSession(false);
        if (o != null) o.invalidate();
        SecurityContextHolder.clearContext();
    }

    /** Oturum yoksa 204 döner. */
    @GetMapping("/ben")
    ResponseEntity<Ben> ben(@AuthenticationPrincipal Object o) {
        Ben b = o instanceof Oturum k ? servis.ben(k.id()) : null;
        return b == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(b);
    }

    @PostMapping("/parola-kodu")
    void parolaKodu(@Valid @RequestBody Istekler.Eposta istek) {
        servis.parolaKodu(istek.eposta());
    }

    @PostMapping("/parola-sifirla")
    void parolaSifirla(@Valid @RequestBody Istekler.ParolaSifirla istek) {
        servis.parolaSifirla(istek);
    }

    @PostMapping("/sil")
    void sil(@AuthenticationPrincipal Oturum o, @Valid @RequestBody Istekler.HesapSil istek, HttpServletRequest i) {
        servis.hesapSil(o.id(), istek.parola());
        cikis(i);
    }
}
