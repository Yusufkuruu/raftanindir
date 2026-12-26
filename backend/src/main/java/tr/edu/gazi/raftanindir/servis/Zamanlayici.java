package tr.edu.gazi.raftanindir.servis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tr.edu.gazi.raftanindir.ayar.RaftanAyarlari;
import tr.edu.gazi.raftanindir.depo.IlanDepo;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

/** Durum diyagramlarındaki zamana bağlı geçişler: 72 saat, 7 gün ve 1 yıl. */
@Component
public class Zamanlayici {
    private static final Logger log = LoggerFactory.getLogger(Zamanlayici.class);

    private final TeklifServisi teklifler;
    private final IslemServisi islemler;
    private final IlanServisi ilanServisi;
    private final IlanDepo ilanlar;
    private final RaftanAyarlari ayar;

    public Zamanlayici(TeklifServisi teklifler, IslemServisi islemler, IlanServisi ilanServisi, IlanDepo ilanlar, RaftanAyarlari ayar) {
        this.teklifler = teklifler;
        this.islemler = islemler;
        this.ilanServisi = ilanServisi;
        this.ilanlar = ilanlar;
        this.ayar = ayar;
    }

    @Scheduled(fixedDelayString = "PT15S", initialDelayString = "PT15S")
    public void sureleriDenetle() {
        herBiri(teklifler.suresiGecenler(), teklifler::suresiDoldu);
        herBiri(islemler.suresiGecenler(), islemler::suresiDoldu);
        herBiri(ilanlar.arsivlenecekler(Instant.now().minus(ayar.arsivSuresi())), ilanServisi::arsivle);
    }

    private static void herBiri(List<Long> idler, Consumer<Long> is) {
        for (Long id : idler) {
            try {
                is.accept(id);
            } catch (Exception h) {
                log.warn("Süre işlemi yapılamadı ({}): {}", id, h.getMessage());
            }
        }
    }
}
