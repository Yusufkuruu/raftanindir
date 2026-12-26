package tr.edu.gazi.raftanindir.servis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tr.edu.gazi.raftanindir.depo.BildirimDepo;
import tr.edu.gazi.raftanindir.dto.Yanitlar.BildirimSatiri;
import tr.edu.gazi.raftanindir.varlik.Bildirim;
import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Bildirimi iş kuralıyla aynı veritabanı işleminde kaydeder, e-postayı işlem kalıcı olduktan sonra yollar.
 * Böylece e-posta sunucusu çökse bile teklif kabulü gibi işlemler geri alınmaz.
 */
@Service
public class BildirimServisi {
    private static final Logger log = LoggerFactory.getLogger(BildirimServisi.class);

    public record BildirimKaydedildi(Long bildirimId) {
    }

    private final BildirimDepo depo;
    private final EpostaServisi eposta;
    private final ApplicationEventPublisher olay;

    public BildirimServisi(BildirimDepo depo, EpostaServisi eposta, ApplicationEventPublisher olay) {
        this.depo = depo;
        this.eposta = eposta;
        this.olay = olay;
    }

    public void bildirimGonder(Kullanici kullanici, Bildirim.Tur tur, String icerik, String baglanti) {
        olay.publishEvent(new BildirimKaydedildi(kaydet(kullanici, tur, icerik, baglanti)));
    }

    /** Yalnızca kaydeder; e-postayı çağıran taraf toplu gönderir (dönem bitirme). */
    public Long kaydet(Kullanici kullanici, Bildirim.Tur tur, String icerik, String baglanti) {
        var b = new Bildirim();
        b.setKullanici(kullanici);
        b.setTur(tur);
        b.setIcerik(icerik.length() > 500 ? icerik.substring(0, 497) + "..." : icerik);
        b.setBaglanti(baglanti);
        return depo.save(b).getBildirimId();
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void kaydedildi(BildirimKaydedildi o) {
        epostaYolla(o.bildirimId());
    }

    /** Başarısız olursa kayıt BASARISIZ kalır ve yenidenDene görevi tekrar dener. */
    public boolean epostaYolla(Long bildirimId) {
        var b = depo.findWithKullaniciByBildirimId(bildirimId).orElse(null);
        if (b == null || b.getEpostaDurumu() == Bildirim.EpostaDurumu.GONDERILDI) return true;
        boolean basarili = false;
        if (b.getKullanici().getDurum() == Kullanici.Durum.AKTIF) {
            try {
                eposta.gonder(b.getKullanici().getEposta(), "Raftanİndir: yeni bildirim",
                        "Merhaba " + b.getKullanici().getAdSoyad() + ",\n\n" + b.getIcerik()
                                + "\n\nAyrıntılar için Raftanİndir'e giriş yap.");
                basarili = true;
            } catch (Exception h) {
                log.warn("Bildirim e-postası gönderilemedi ({}): {}", bildirimId, h.getMessage());
            }
        }
        // Yalnızca e-posta alanları güncellenir; kullanıcı bu arada bildirimi okumuş olabilir
        depo.epostaSonucu(bildirimId, basarili ? Bildirim.EpostaDurumu.GONDERILDI : Bildirim.EpostaDurumu.BASARISIZ);
        return basarili;
    }

    @Scheduled(fixedDelayString = "PT2M", initialDelayString = "PT2M")
    public void yenidenDene() {
        depo.yenidenDenenecekler(Instant.now().minus(Duration.ofMinutes(2))).forEach(this::epostaYolla);
    }

    @Transactional(readOnly = true)
    public List<BildirimSatiri> listele(Long kisi) {
        return depo.findTop50ByKullanici_KullaniciIdOrderByZamanDesc(kisi).stream()
                .map(b -> new BildirimSatiri(b.getBildirimId(), b.getTur(), b.getIcerik(), b.getBaglanti(), b.isOkundu(), b.getZaman()))
                .toList();
    }

    @Transactional
    public void tumunuOku(Long kisi) {
        depo.tumunuOku(kisi);
    }
}
