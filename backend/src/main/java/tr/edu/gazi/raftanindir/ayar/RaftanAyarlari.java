package tr.edu.gazi.raftanindir.ayar;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("raftan")
public record RaftanAyarlari(
        List<String> kurumAlanAdlari,
        String epostaModu,
        String epostaGonderen,
        String fotografDizini,
        Duration teklifSuresi,
        Duration rezerveSuresi,
        Duration arsivSuresi,
        boolean demoVerisi,
        String yoneticiEposta,
        String yoneticiParola) {
}
