package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.SatisOnerisiDepo;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.KitapOzeti;
import tr.edu.gazi.raftanindir.dto.Yanitlar.OneriSatiri;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.varlik.Ilan;
import tr.edu.gazi.raftanindir.varlik.SatisOnerisi;

import java.util.List;

/** UC11 Satış Önerisini Onayla; onay, UC09 Kitap İlanı Ver'i içerir (include). */
@Service
public class OneriServisi {
    private final SatisOnerisiDepo oneriler;
    private final IlanServisi ilanServisi;

    public OneriServisi(SatisOnerisiDepo oneriler, IlanServisi ilanServisi) {
        this.oneriler = oneriler;
        this.ilanServisi = ilanServisi;
    }

    @Transactional(readOnly = true)
    public List<OneriSatiri> listele(Long kisi) {
        return oneriler.findByKullanici_KullaniciIdAndDurum(kisi, SatisOnerisi.Durum.BEKLIYOR).stream()
                .map(o -> new OneriSatiri(o.getOneriId(), KitapOzeti.of(o.getKitap()), o.getDers().getDersKodu(), o.getDers().getAd(),
                        o.getDonem().getAd(), o.getOnerilenFiyat())).toList();
    }

    @Transactional
    public Long onayla(Long kisi, Long oneriId, Istekler.OneriOnayi istek) {
        SatisOnerisi o = benimOnerim(kisi, oneriId);
        o.setDurum(SatisOnerisi.Durum.ONAYLANDI);
        return ilanServisi.olustur(kisi, new Istekler.Ilan(o.getKitap().getKitapId(), o.getDers().getDersKodu(), Ilan.Tur.SATIS,
                istek.kitapDurumu(), istek.fiyat(), istek.aciklama()), true);
    }

    @Transactional
    public void reddet(Long kisi, Long oneriId) {
        benimOnerim(kisi, oneriId).setDurum(SatisOnerisi.Durum.REDDEDILDI);
    }

    private SatisOnerisi benimOnerim(Long kisi, Long oneriId) {
        var o = oneriler.kilitle(oneriId).filter(x -> x.getKullanici().getKullaniciId().equals(kisi))
                .orElseThrow(() -> IsKuraliHatasi.bulunamadi("Öneri bulunamadı."));
        if (o.getDurum() != SatisOnerisi.Durum.BEKLIYOR) throw IsKuraliHatasi.cakisma("Bu öneriyi zaten yanıtladın.");
        return o;
    }
}
