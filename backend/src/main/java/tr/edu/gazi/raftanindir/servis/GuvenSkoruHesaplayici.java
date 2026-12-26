package tr.edu.gazi.raftanindir.servis;

import org.springframework.stereotype.Component;
import tr.edu.gazi.raftanindir.depo.DegerlendirmeDepo;
import tr.edu.gazi.raftanindir.dto.Yanitlar.SaticiOzeti;
import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Güven skoru, tamamlanan teslimlerde verilen puanların ortalamasıdır (1-5, tek ondalık). */
@Component
public class GuvenSkoruHesaplayici {
    public record Skor(Double ortalama, long sayi) {
    }

    private final DegerlendirmeDepo depo;

    public GuvenSkoruHesaplayici(DegerlendirmeDepo depo) {
        this.depo = depo;
    }

    /** Hiç değerlendirme yoksa null döner. */
    public Double hesapla(Kullanici satici) {
        return ozet(satici).guvenSkoru();
    }

    public SaticiOzeti ozet(Kullanici satici) {
        return ozet(satici, hesapla(List.of(satici.getKullaniciId())));
    }

    public SaticiOzeti ozet(Kullanici satici, Map<Long, Skor> skorlar) {
        var s = skorlar.get(satici.getKullaniciId());
        return new SaticiOzeti(satici.getKullaniciId(), satici.getAdSoyad(), s == null ? null : s.ortalama(), s == null ? 0 : s.sayi());
    }

    public Map<Long, Skor> hesapla(Collection<Long> saticilar) {
        Map<Long, Skor> sonuc = new HashMap<>();
        if (saticilar.isEmpty()) return sonuc;
        for (Object[] s : depo.ortalamalar(saticilar)) {
            sonuc.put((Long) s[0], new Skor(Math.round(((Number) s[1]).doubleValue() * 10) / 10.0, ((Number) s[2]).longValue()));
        }
        return sonuc;
    }
}
