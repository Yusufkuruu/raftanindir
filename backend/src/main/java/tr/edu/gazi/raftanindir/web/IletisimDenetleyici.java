package tr.edu.gazi.raftanindir.web;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.BildirimSatiri;
import tr.edu.gazi.raftanindir.dto.Yanitlar.Gorusme;
import tr.edu.gazi.raftanindir.dto.Yanitlar.GorusmeDetayi;
import tr.edu.gazi.raftanindir.servis.BildirimServisi;
import tr.edu.gazi.raftanindir.servis.MesajServisi;
import tr.edu.gazi.raftanindir.servis.Oturum;

import java.util.List;

@RestController
@RequestMapping("/api")
public class IletisimDenetleyici {
    private final MesajServisi mesajlar;
    private final BildirimServisi bildirimler;

    public IletisimDenetleyici(MesajServisi mesajlar, BildirimServisi bildirimler) {
        this.mesajlar = mesajlar;
        this.bildirimler = bildirimler;
    }

    @GetMapping("/mesajlar")
    List<Gorusme> gorusmeler(@AuthenticationPrincipal Oturum o) {
        return mesajlar.gorusmeler(o.id());
    }

    @GetMapping("/mesajlar/{ilanId}/{karsiId}")
    GorusmeDetayi gorusme(@AuthenticationPrincipal Oturum o, @PathVariable Long ilanId, @PathVariable Long karsiId) {
        return mesajlar.gorusme(o.id(), ilanId, karsiId);
    }

    @PostMapping("/mesajlar/{ilanId}/{karsiId}")
    void gonder(@AuthenticationPrincipal Oturum o, @PathVariable Long ilanId, @PathVariable Long karsiId, @Valid @RequestBody Istekler.Mesaj istek) {
        mesajlar.gonder(o.id(), ilanId, karsiId, istek.metin());
    }

    @GetMapping("/bildirimler")
    List<BildirimSatiri> bildirimler(@AuthenticationPrincipal Oturum o) {
        return bildirimler.listele(o.id());
    }

    @PostMapping("/bildirimler/okundu")
    void okundu(@AuthenticationPrincipal Oturum o) {
        bildirimler.tumunuOku(o.id());
    }
}
