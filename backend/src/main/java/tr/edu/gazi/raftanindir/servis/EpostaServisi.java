package tr.edu.gazi.raftanindir.servis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tr.edu.gazi.raftanindir.ayar.RaftanAyarlari;

/** E-posta Bildirim Servisi aktörüyle konuşan tek sınıf. */
@Service
public class EpostaServisi {
    private static final Logger log = LoggerFactory.getLogger(EpostaServisi.class);

    /** Bildirim tablosuna girmeyen, kod içeren e-posta. Kayıt tamamlandıktan sonra gönderilir. */
    public record KodEpostasi(String alici, String konu, String metin) {
    }

    private final JavaMailSender gonderici;
    private final RaftanAyarlari ayar;

    public EpostaServisi(JavaMailSender gonderici, RaftanAyarlari ayar) {
        this.gonderici = gonderici;
        this.ayar = ayar;
    }

    public void gonder(String alici, String konu, String metin) {
        if (!"smtp".equalsIgnoreCase(ayar.epostaModu())) {
            log.info("\n--- E-POSTA (konsol modu) ---\nAlıcı: {}\nKonu: {}\n{}\n-----------------------------", alici, konu, metin);
            return;
        }
        var ileti = new SimpleMailMessage();
        ileti.setFrom(ayar.epostaGonderen());
        ileti.setTo(alici);
        ileti.setSubject(konu);
        ileti.setText(metin);
        gonderici.send(ileti);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void kodGonder(KodEpostasi e) {
        try {
            gonder(e.alici(), e.konu(), e.metin());
        } catch (Exception h) {
            log.warn("Kod e-postası gönderilemedi: {}", h.getMessage());
        }
    }
}
