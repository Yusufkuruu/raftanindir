package tr.edu.gazi.raftanindir.servis;

import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.edu.gazi.raftanindir.ayar.RaftanAyarlari;
import tr.edu.gazi.raftanindir.depo.*;
import tr.edu.gazi.raftanindir.dto.Istekler;
import tr.edu.gazi.raftanindir.dto.Yanitlar.Ben;
import tr.edu.gazi.raftanindir.dto.Yanitlar.DonemOzeti;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;
import tr.edu.gazi.raftanindir.varlik.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

/** UC17 Kayıt Ol, UC18 Giriş Yap, UC19 Hesabımı Sil. */
@Service
public class HesapServisi {
    private static final Duration KOD_SURESI = Duration.ofMinutes(10);
    private static final Duration KILIT_SURESI = Duration.ofMinutes(15);
    private static final int AZAMI_DENEME = 5;

    private final KullaniciDepo kullanicilar;
    private final DogrulamaKoduDepo kodlar;
    private final DonemDepo donemler;
    private final BildirimDepo bildirimler;
    private final MesajDepo mesajlar;
    private final IslemDepo islemler;
    private final KullaniciDersDepo kullaniciDersleri;
    private final IlanServisi ilanServisi;
    private final TeklifServisi teklifServisi;
    private final DenetimServisi denetim;
    private final PasswordEncoder kodlayici;
    private final ApplicationEventPublisher olay;
    private final RaftanAyarlari ayar;
    private final EntityManager em;
    private final SecureRandom rastgele = new SecureRandom();
    private final String bosOzet;

    public HesapServisi(KullaniciDepo kullanicilar, DogrulamaKoduDepo kodlar, DonemDepo donemler, BildirimDepo bildirimler,
                        MesajDepo mesajlar, IslemDepo islemler, KullaniciDersDepo kullaniciDersleri, IlanServisi ilanServisi,
                        TeklifServisi teklifServisi, DenetimServisi denetim, PasswordEncoder kodlayici,
                        ApplicationEventPublisher olay, RaftanAyarlari ayar, EntityManager em) {
        this.kullanicilar = kullanicilar;
        this.kodlar = kodlar;
        this.donemler = donemler;
        this.bildirimler = bildirimler;
        this.mesajlar = mesajlar;
        this.islemler = islemler;
        this.kullaniciDersleri = kullaniciDersleri;
        this.ilanServisi = ilanServisi;
        this.teklifServisi = teklifServisi;
        this.denetim = denetim;
        this.kodlayici = kodlayici;
        this.olay = olay;
        this.ayar = ayar;
        this.em = em;
        this.bosOzet = kodlayici.encode("bos-parola-1");
    }

    private static String temiz(String eposta) {
        return eposta.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public void kayit(Istekler.Kayit istek) {
        String eposta = temiz(istek.eposta());
        String alan = eposta.substring(eposta.lastIndexOf('@') + 1);
        if (ayar.kurumAlanAdlari().stream().noneMatch(k -> alan.equals(k) || alan.endsWith("." + k))) {
            throw IsKuraliHatasi.gecersiz("Yalnızca kurum e-postasıyla kayıt olunabilir: " + String.join(", ", ayar.kurumAlanAdlari()));
        }
        var k = kullanicilar.findByEposta(eposta).orElseGet(Kullanici::new);
        if (k.getKullaniciId() != null && k.getDurum() != Kullanici.Durum.DOGRULANMADI) {
            throw IsKuraliHatasi.cakisma("Bu e-postayla bir hesap var. Giriş yap ya da parolanı sıfırla.");
        }
        k.setAdSoyad(istek.adSoyad().trim());
        k.setEposta(eposta);
        k.setParolaOzeti(kodlayici.encode(istek.parola()));
        k.setAydinlatmaOnayi(Instant.now());
        kullanicilar.save(k);
        kodUret(k, DogrulamaKodu.Amac.KAYIT);
    }

    @Transactional
    public void kodYenile(String eposta) {
        kullanicilar.findByEposta(temiz(eposta)).filter(k -> k.getDurum() == Kullanici.Durum.DOGRULANMADI)
                .ifPresent(k -> kodUret(k, DogrulamaKodu.Amac.KAYIT));
    }

    /** Hesap yoksa da aynı yanıt döner; dışarıdan kimin kayıtlı olduğu anlaşılamaz. */
    @Transactional
    public void parolaKodu(String eposta) {
        kullanicilar.findByEposta(temiz(eposta)).filter(k -> k.getDurum() == Kullanici.Durum.AKTIF)
                .ifPresent(k -> kodUret(k, DogrulamaKodu.Amac.PAROLA));
    }

    private void kodUret(Kullanici k, DogrulamaKodu.Amac amac) {
        var kayit = kodlar.findByKullaniciAndAmac(k, amac).orElseGet(DogrulamaKodu::new);
        // Bir dakikadan sık istenirse yeni e-posta yollanmaz, önceki kod geçerli kalır
        if (kayit.getSonGecerlilik() != null
                && kayit.getSonGecerlilik().isAfter(Instant.now().plus(KOD_SURESI).minusSeconds(60))) return;
        String kod = String.format("%06d", rastgele.nextInt(1_000_000));
        kayit.setKullanici(k);
        kayit.setAmac(amac);
        kayit.setKodOzeti(ozet(kod));
        kayit.setSonGecerlilik(Instant.now().plus(KOD_SURESI));
        kayit.setDeneme(0);
        kodlar.save(kayit);
        String ne = amac == DogrulamaKodu.Amac.KAYIT ? "Kaydını tamamlamak" : "Parolanı sıfırlamak";
        olay.publishEvent(new EpostaServisi.KodEpostasi(k.getEposta(), "Raftanİndir doğrulama kodu",
                ne + " için kodun: " + kod + "\n\nKod 10 dakika geçerli. Bunu sen istemediysen bu e-postayı yok say."));
    }

    private void kodDogrula(Kullanici k, DogrulamaKodu.Amac amac, String kod) {
        var kayit = k == null ? null : kodlar.findByKullaniciAndAmac(k, amac).orElse(null);
        if (kayit == null || kayit.getSonGecerlilik().isBefore(Instant.now()) || kayit.getDeneme() >= AZAMI_DENEME) {
            throw IsKuraliHatasi.gecersiz("Kod geçersiz ya da süresi doldu. Yeni kod iste.");
        }
        if (!MessageDigest.isEqual(kayit.getKodOzeti().getBytes(StandardCharsets.UTF_8), ozet(kod).getBytes(StandardCharsets.UTF_8))) {
            kayit.setDeneme(kayit.getDeneme() + 1);
            throw IsKuraliHatasi.gecersiz("Kod yanlış. E-postandaki son kodu yaz.");
        }
        kodlar.delete(kayit);
    }

    @Transactional(noRollbackFor = IsKuraliHatasi.class)
    public Kullanici dogrula(Istekler.Kod istek) {
        var k = kullanicilar.findByEposta(temiz(istek.eposta())).filter(x -> x.getDurum() == Kullanici.Durum.DOGRULANMADI).orElse(null);
        kodDogrula(k, DogrulamaKodu.Amac.KAYIT, istek.kod());
        k.setDurum(Kullanici.Durum.AKTIF);
        return k;
    }

    @Transactional(noRollbackFor = IsKuraliHatasi.class)
    public void parolaSifirla(Istekler.ParolaSifirla istek) {
        var k = kullanicilar.findByEposta(temiz(istek.eposta())).filter(x -> x.getDurum() == Kullanici.Durum.AKTIF).orElse(null);
        kodDogrula(k, DogrulamaKodu.Amac.PAROLA, istek.kod());
        k.setParolaOzeti(kodlayici.encode(istek.yeniParola()));
        k.setHataliGiris(0);
        k.setKilitBitis(null);
    }

    @Transactional(noRollbackFor = IsKuraliHatasi.class)
    public Kullanici giris(Istekler.Giris istek) {
        var k = kullanicilar.findByEposta(temiz(istek.eposta())).filter(x -> x.getDurum() != Kullanici.Durum.SILINDI).orElse(null);
        if (k != null && k.getKilitBitis() != null && k.getKilitBitis().isAfter(Instant.now())) {
            throw new IsKuraliHatasi(HttpStatus.TOO_MANY_REQUESTS, "Çok sayıda hatalı deneme yapıldı. 15 dakika sonra tekrar dene ya da parolanı sıfırla.");
        }
        // Hesap yokken de aynı süre harcanır
        boolean dogru = kodlayici.matches(istek.parola(), k == null ? bosOzet : k.getParolaOzeti());
        if (k == null || !dogru) {
            if (k != null) {
                k.setHataliGiris(k.getHataliGiris() + 1);
                if (k.getHataliGiris() >= AZAMI_DENEME) {
                    k.setKilitBitis(Instant.now().plus(KILIT_SURESI));
                    k.setHataliGiris(0);
                }
            }
            throw new IsKuraliHatasi(HttpStatus.UNAUTHORIZED, "E-posta ya da parola yanlış.");
        }
        k.setHataliGiris(0);
        k.setKilitBitis(null);
        if (k.getDurum() == Kullanici.Durum.DOGRULANMADI) {
            kodUret(k, DogrulamaKodu.Amac.KAYIT);
            throw new IsKuraliHatasi(HttpStatus.PRECONDITION_REQUIRED, "E-postan henüz doğrulanmadı. Sana gönderdiğimiz kodu yaz.");
        }
        return k;
    }

    @Transactional(readOnly = true)
    public Ben ben(Long id) {
        var k = kullanicilar.findById(id).filter(x -> x.getDurum() == Kullanici.Durum.AKTIF).orElse(null);
        if (k == null) return null;
        return new Ben(k.getKullaniciId(), k.getAdSoyad(), k.getEposta(), k.getRol(),
                bildirimler.countByKullanici_KullaniciIdAndOkunduFalse(id), mesajlar.countByAlici_KullaniciIdAndOkunduFalse(id),
                donemler.findByDurum(Donem.Durum.AKTIF).map(DonemOzeti::of).orElse(null));
    }

    /** Kişisel veriyi siler; tamamlanan işlemler raporlar için anonim kalır. */
    @Transactional
    public void hesapSil(Long id, String parola) {
        var k = kullanicilar.findById(id).orElseThrow();
        if (k.getRol() == Kullanici.Rol.YONETICI) throw IsKuraliHatasi.yetkisiz("Yönetici hesabı buradan silinemez.");
        if (!kodlayici.matches(parola, k.getParolaOzeti())) throw IsKuraliHatasi.gecersiz("Parola yanlış.");
        if (islemler.surenIslemSayisi(id) > 0) {
            throw IsKuraliHatasi.cakisma("Süren bir teslimin var. Önce teslimi tamamla ya da iptal et.");
        }
        teklifServisi.aliciTeklifleriniKapat(id);
        ilanServisi.saticiIlanlariniKaldir(id);
        em.flush();
        em.createQuery("update Talep t set t.durum = :kapandi where t.kullanici.kullaniciId = :id and t.durum = :acik")
                .setParameter("kapandi", Talep.Durum.KAPANDI).setParameter("acik", Talep.Durum.ACIK).setParameter("id", id).executeUpdate();
        em.createQuery("update SatisOnerisi s set s.durum = :ret where s.kullanici.kullaniciId = :id and s.durum = :bekliyor")
                .setParameter("ret", SatisOnerisi.Durum.REDDEDILDI).setParameter("bekliyor", SatisOnerisi.Durum.BEKLIYOR).setParameter("id", id).executeUpdate();
        em.createQuery("update Mesaj m set m.metin = 'Bu mesaj silindi.' where m.gonderen.kullaniciId = :id").setParameter("id", id).executeUpdate();
        em.createQuery("update Teklif t set t.notu = null where t.alici.kullaniciId = :id").setParameter("id", id).executeUpdate();
        em.createQuery("delete from DogrulamaKodu d where d.kullanici.kullaniciId = :id").setParameter("id", id).executeUpdate();
        em.createQuery("delete from Bildirim b where b.kullanici.kullaniciId = :id").setParameter("id", id).executeUpdate();
        em.createQuery("delete from KullaniciDers d where d.kullanici.kullaniciId = :id").setParameter("id", id).executeUpdate();
        k.setAdSoyad("Silinmiş kullanıcı");
        k.setEposta("silindi-" + id + "@raftanindir.invalid");
        k.setParolaOzeti("-");
        k.setDurum(Kullanici.Durum.SILINDI);
        denetim.yaz(k, "HESAP_SILINDI", "Kullanıcı " + id);
    }

    private static String ozet(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException h) {
            throw new IllegalStateException(h);
        }
    }
}
