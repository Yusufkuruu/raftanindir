package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.DenetimKaydiDepo;
import tr.edu.gazi.raftanindir.dto.Yanitlar.DenetimSatiri;
import tr.edu.gazi.raftanindir.varlik.DenetimKaydi;
import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.util.List;

@Service
public class DenetimServisi {
    private final DenetimKaydiDepo depo;

    public DenetimServisi(DenetimKaydiDepo depo) {
        this.depo = depo;
    }

    public void yaz(Kullanici kullanici, String islem, String hedef) {
        var k = new DenetimKaydi();
        k.setKullanici(kullanici);
        k.setIslem(islem);
        k.setHedef(hedef.length() > 200 ? hedef.substring(0, 200) : hedef);
        depo.save(k);
    }

    @Transactional(readOnly = true)
    public List<DenetimSatiri> listele() {
        return depo.findTop100ByOrderByZamanDesc().stream()
                .map(k -> new DenetimSatiri(k.getKullanici().getAdSoyad(), k.getIslem(), k.getHedef(), k.getZaman())).toList();
    }
}
