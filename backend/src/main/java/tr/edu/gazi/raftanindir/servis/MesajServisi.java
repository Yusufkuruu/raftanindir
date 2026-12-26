package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.IlanDepo;
import tr.edu.gazi.raftanindir.depo.KullaniciDepo;
import tr.edu.gazi.raftanindir.depo.MesajDepo;
import tr.edu.gazi.raftanindir.depo.TeklifDepo;
import tr.edu.gazi.raftanindir.dto.Yanitlar.Gorusme;
import tr.edu.gazi.raftanindir.dto.Yanitlar.GorusmeDetayi;
import tr.edu.gazi.raftanindir.dto.Yanitlar.MesajSatiri;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.varlik.*;

import java.util.*;

/** UC05 Mesajlaş. Her görüşme bir ilana bağlıdır ve taraflardan biri ilanın satıcısıdır. */
@Service
public class MesajServisi {
    private final MesajDepo mesajlar;
    private final IlanDepo ilanlar;
    private final KullaniciDepo kullanicilar;
    private final TeklifDepo teklifler;
    private final BildirimServisi bildirim;

    public MesajServisi(MesajDepo mesajlar, IlanDepo ilanlar, KullaniciDepo kullanicilar, TeklifDepo teklifler, BildirimServisi bildirim) {
        this.mesajlar = mesajlar;
        this.ilanlar = ilanlar;
        this.kullanicilar = kullanicilar;
        this.teklifler = teklifler;
        this.bildirim = bildirim;
    }

    @Transactional
    public void gonder(Long kisi, Long ilanId, Long karsiId, String metin) {
        Ilan ilan = ilan(ilanId);
        Kullanici karsi = tarafKontrol(kisi, ilan, karsiId);
        if (karsi.getDurum() != Kullanici.Durum.AKTIF) throw IsKuraliHatasi.cakisma("Bu kullanıcı hesabını sildi, mesaj gönderilemez.");
        // Karşı taraf önceki mesajı okumadıysa ikinci bir e-posta gitmez
        boolean ilkOkunmamis = !mesajlar.existsByIlan_IlanIdAndGonderen_KullaniciIdAndAlici_KullaniciIdAndOkunduFalse(ilanId, kisi, karsiId);
        var gonderen = kullanicilar.findById(kisi).orElseThrow();
        var m = new Mesaj();
        m.setIlan(ilan);
        m.setGonderen(gonderen);
        m.setAlici(karsi);
        m.setMetin(metin.trim());
        mesajlar.save(m);
        if (ilkOkunmamis) {
            bildirim.bildirimGonder(karsi, Bildirim.Tur.MESAJ, gonderen.getAdSoyad() + " sana \"" + ilan.getKitap().getAd() + "\" hakkında yazdı.",
                    "/mesajlar/" + ilanId + "/" + kisi);
        }
    }

    private Ilan ilan(Long ilanId) {
        return ilanlar.findById(ilanId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("İlan bulunamadı."));
    }

    private Kullanici tarafKontrol(Long kisi, Ilan ilan, Long karsiId) {
        Long satici = ilan.getSatici().getKullaniciId();
        if (kisi.equals(karsiId) || (!satici.equals(kisi) && !satici.equals(karsiId))) throw IsKuraliHatasi.yetkisiz("Bu görüşmenin tarafı değilsin.");
        if (satici.equals(kisi)) {
            // Satıcı yalnızca kendisine yazan ya da teklif veren kişiye yazabilir
            boolean tanisiyor = mesajlar.existsByIlan_IlanIdAndGonderen_KullaniciIdAndAlici_KullaniciId(ilan.getIlanId(), karsiId, kisi)
                    || teklifler.existsByIlan_IlanIdAndAlici_KullaniciId(ilan.getIlanId(), karsiId);
            if (!tanisiyor) throw IsKuraliHatasi.yetkisiz("Yalnızca bu ilanla ilgilenen kişilere yazabilirsin.");
        } else if (ilan.getDurum() == Ilan.Durum.TASLAK) {
            throw IsKuraliHatasi.bulunamadi("İlan bulunamadı.");
        }
        return kullanicilar.findById(karsiId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Kullanıcı bulunamadı."));
    }

    @Transactional
    public GorusmeDetayi gorusme(Long kisi, Long ilanId, Long karsiId) {
        Ilan ilan = ilan(ilanId);
        Kullanici karsi = tarafKontrol(kisi, ilan, karsiId);
        String kitap = ilan.getKitap().getAd();
        String ad = karsi.getAdSoyad();
        mesajlar.okunduYap(ilanId, karsiId, kisi);
        var liste = mesajlar.gorusme(ilanId, kisi, karsiId).stream()
                .map(m -> new MesajSatiri(m.getMesajId(), m.getGonderen().getKullaniciId().equals(kisi), m.getMetin(), m.getZaman(), m.isOkundu())).toList();
        return new GorusmeDetayi(ilanId, kitap, karsiId, ad, liste);
    }

    @Transactional(readOnly = true)
    public List<Gorusme> gorusmeler(Long kisi) {
        record Anahtar(Long ilan, Long karsi) {
        }
        Map<Anahtar, List<Mesaj>> grup = new LinkedHashMap<>();
        for (Mesaj m : mesajlar.kisininMesajlari(kisi)) {
            Kullanici k = m.getGonderen().getKullaniciId().equals(kisi) ? m.getAlici() : m.getGonderen();
            grup.computeIfAbsent(new Anahtar(m.getIlan().getIlanId(), k.getKullaniciId()), x -> new ArrayList<>()).add(m);
        }
        return grup.values().stream().map(l -> {
            Mesaj son = l.get(0);
            Kullanici k = son.getGonderen().getKullaniciId().equals(kisi) ? son.getAlici() : son.getGonderen();
            long okunmamis = l.stream().filter(m -> !m.isOkundu() && m.getAlici().getKullaniciId().equals(kisi)).count();
            return new Gorusme(son.getIlan().getIlanId(), son.getIlan().getKitap().getAd(), k.getKullaniciId(), k.getAdSoyad(), son.getMetin(), son.getZaman(), okunmamis);
        }).toList();
    }
}
