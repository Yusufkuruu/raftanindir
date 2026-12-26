package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.IlanDepo;
import tr.edu.gazi.raftanindir.depo.KitapDepo;
import tr.edu.gazi.raftanindir.depo.KullaniciDepo;
import tr.edu.gazi.raftanindir.depo.TalepDepo;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.KitapOzeti;
import tr.edu.gazi.raftanindir.dto.Yanitlar.TalepSatiri;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.varlik.Ilan;
import tr.edu.gazi.raftanindir.varlik.Talep;

import java.util.List;

/** UC03 Kitap Talep Et. Uygun ilan yayımlanınca IlanServisi talep sahibine haber verir. */
@Service
public class TalepServisi {
    private final TalepDepo talepler;
    private final KitapDepo kitaplar;
    private final KullaniciDepo kullanicilar;
    private final IlanDepo ilanlar;

    public TalepServisi(TalepDepo talepler, KitapDepo kitaplar, KullaniciDepo kullanicilar, IlanDepo ilanlar) {
        this.talepler = talepler;
        this.kitaplar = kitaplar;
        this.kullanicilar = kullanicilar;
        this.ilanlar = ilanlar;
    }

    @Transactional
    public void talepEt(Long kisi, Istekler.Talep istek) {
        var kitap = kitaplar.findById(istek.kitapId()).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kitap bulunamadı."));
        // Açık talep varsa üst fiyatı güncellenir
        var t = talepler.findByKullanici_KullaniciIdAndKitap_KitapIdAndDurum(kisi, istek.kitapId(), Talep.Durum.ACIK).orElseGet(Talep::new);
        t.setKullanici(kullanicilar.getReferenceById(kisi));
        t.setKitap(kitap);
        t.setUstFiyat(istek.ustFiyat());
        talepler.save(t);
    }

    @Transactional
    public void kapat(Long kisi, Long talepId) {
        var t = talepler.findById(talepId).filter(x -> x.getKullanici().getKullaniciId().equals(kisi))
                .orElseThrow(() -> IsKuraliHatasi.bulunamadi("Talep bulunamadı."));
        if (t.getDurum() != Talep.Durum.ACIK) throw IsKuraliHatasi.cakisma("Bu talep zaten kapalı.");
        t.setDurum(Talep.Durum.KAPANDI);
    }

    @Transactional(readOnly = true)
    public List<TalepSatiri> listele(Long kisi) {
        return talepler.findByKullanici_KullaniciIdOrderByOlusturmaDesc(kisi).stream()
                .map(t -> new TalepSatiri(t.getTalepId(), KitapOzeti.of(t.getKitap()), t.getUstFiyat(), t.getDurum(), t.getOlusturma(),
                        ilanlar.countByKitap_KitapIdAndDurum(t.getKitap().getKitapId(), Ilan.Durum.YAYINDA))).toList();
    }
}
