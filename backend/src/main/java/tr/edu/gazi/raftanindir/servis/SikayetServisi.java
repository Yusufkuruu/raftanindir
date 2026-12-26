package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.depo.KullaniciDepo;
import tr.edu.gazi.raftanindir.depo.SikayetDepo;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.SikayetSatiri;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.ortak.Metin;
import tr.edu.gazi.raftanindir.varlik.*;

import java.time.Instant;
import java.util.List;

/** UC08 İlanı Şikâyet Et ve UC14 Şikâyeti İncele. */
@Service
public class SikayetServisi {
    private final SikayetDepo sikayetler;
    private final KullaniciDepo kullanicilar;
    private final IlanServisi ilanServisi;
    private final BildirimServisi bildirim;
    private final DenetimServisi denetim;

    public SikayetServisi(SikayetDepo sikayetler, KullaniciDepo kullanicilar, IlanServisi ilanServisi, BildirimServisi bildirim, DenetimServisi denetim) {
        this.sikayetler = sikayetler;
        this.kullanicilar = kullanicilar;
        this.ilanServisi = ilanServisi;
        this.bildirim = bildirim;
        this.denetim = denetim;
    }

    @Transactional
    public void sikayetEt(Long kisi, Long ilanId, Istekler.Sikayet istek) {
        Ilan ilan = ilanServisi.kilitle(ilanId).get(ilanId);
        if (ilan.getDurum() != Ilan.Durum.YAYINDA && ilan.getDurum() != Ilan.Durum.REZERVE) throw IsKuraliHatasi.cakisma("Bu ilan şikâyet edilemez.");
        if (ilan.getSatici().getKullaniciId().equals(kisi)) throw IsKuraliHatasi.gecersiz("Kendi ilanını şikâyet edemezsin.");
        if (sikayetler.existsByIlan_IlanIdAndSikayetEden_KullaniciId(ilanId, kisi)) throw IsKuraliHatasi.cakisma("Bu ilanı zaten şikâyet ettin.");
        var s = new Sikayet();
        s.setIlan(ilan);
        s.setSikayetEden(kullanicilar.getReferenceById(kisi));
        s.setSebep(istek.sebep());
        s.setAciklama(Metin.bosIseNull(istek.aciklama()));
        sikayetler.saveAndFlush(s);
        ilanServisi.incelemeGerekirse(ilan);
    }

    /** Kaldırma kararı ilandaki tüm açık şikâyetleri kapatır; ret kararı yalnızca bu şikâyeti kapatır. */
    @Transactional
    public void kararVer(Long yoneticiId, Long sikayetId, Istekler.SikayetKarari istek) {
        Long ilanId = sikayetler.findById(sikayetId).orElseThrow(() -> IsKuraliHatasi.bulunamadi("Şikâyet bulunamadı.")).getIlan().getIlanId();
        Ilan ilan = ilanServisi.kilitle(ilanId).get(ilanId);
        var acik = sikayetler.findByIlan_IlanIdAndDurum(ilanId, Sikayet.Durum.ACIK);
        var hedef = acik.stream().filter(s -> s.getSikayetId().equals(sikayetId)).findFirst()
                .orElseThrow(() -> IsKuraliHatasi.cakisma("Bu şikâyet zaten karara bağlandı."));
        Kullanici yonetici = kullanicilar.findById(yoneticiId).orElseThrow();
        String kitap = "\"" + ilan.getKitap().getAd() + "\"";
        if (istek.kaldir()) {
            if (ilan.getDurum() == Ilan.Durum.REZERVE) {
                throw IsKuraliHatasi.cakisma("İlan bir alıcıya ayrılmış durumda. Teslim bitince ya da iptal olunca karar ver.");
            }
            acik.forEach(s -> karar(s, yonetici, Sikayet.Durum.KABUL, istek.karar()));
            if (ilan.getDurum() == Ilan.Durum.YAYINDA || ilan.getDurum() == Ilan.Durum.INCELEMEDE) {
                ilanServisi.kaldir(ilan);
                bildirim.bildirimGonder(ilan.getSatici(), Bildirim.Tur.SIKAYET, kitap + " ilanın şikâyet incelemesi sonucunda kaldırıldı. Gerekçe: " + istek.karar(), "/ilanlarim");
            }
            acik.forEach(s -> bildirim.bildirimGonder(s.getSikayetEden(), Bildirim.Tur.SIKAYET, kitap + " hakkındaki şikâyetin haklı bulundu, ilan kaldırıldı.", null));
        } else {
            karar(hedef, yonetici, Sikayet.Durum.REDDEDILDI, istek.karar());
            bildirim.bildirimGonder(hedef.getSikayetEden(), Bildirim.Tur.SIKAYET, kitap + " hakkındaki şikâyetin incelendi, ilan kurallara uygun bulundu.", null);
            // İncelemede -> Yayında [tüm şikâyetler reddedildi]
            if (ilan.getDurum() == Ilan.Durum.INCELEMEDE && acik.size() == 1) {
                sikayetler.flush();
                ilanServisi.yayinaDondur(ilan);
                bildirim.bildirimGonder(ilan.getSatici(), Bildirim.Tur.SIKAYET, kitap + " ilanın incelendi ve yeniden yayında.", "/ilanlarim");
            }
        }
        denetim.yaz(yonetici, istek.kaldir() ? "ILAN_KALDIRILDI" : "SIKAYET_REDDEDILDI", "İlan " + ilanId + " " + ilan.getKitap().getAd());
    }

    private static void karar(Sikayet s, Kullanici yonetici, Sikayet.Durum durum, String karar) {
        s.setDurum(durum);
        s.setKarar(karar.trim());
        s.setKararVeren(yonetici);
        s.setKararZamani(Instant.now());
    }

    @Transactional(readOnly = true)
    public List<SikayetSatiri> listele() {
        return sikayetler.findAllByOrderByOlusturmaDesc().stream().map(s -> new SikayetSatiri(s.getSikayetId(), s.getIlan().getIlanId(),
                s.getIlan().getKitap().getAd(), s.getIlan().getSatici().getAdSoyad(), s.getIlan().getDurum(), s.getSikayetEden().getAdSoyad(),
                s.getSebep(), s.getAciklama(), s.getDurum(), s.getKarar(), s.getOlusturma(), s.getKararZamani())).toList();
    }
}
