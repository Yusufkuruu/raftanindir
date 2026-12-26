package tr.edu.gazi.raftanindir.servis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tr.edu.gazi.raftanindir.ayar.RaftanAyarlari;
import tr.edu.gazi.raftanindir.ortak.IsKuraliHatasi;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.UUID;

/** Fotoğrafı yeniden kodlayarak saklar: konum gibi EXIF bilgileri silinir, resim olmayan dosya reddedilir. */
@Component
public class FotografDeposu {
    private static final Logger log = LoggerFactory.getLogger(FotografDeposu.class);
    private static final int AZAMI_KENAR = 1600;
    private static final long AZAMI_PIKSEL = 50_000_000;

    private final Path dizin;

    public FotografDeposu(RaftanAyarlari ayar) throws IOException {
        this.dizin = Path.of(ayar.fotografDizini()).toAbsolutePath().normalize();
        Files.createDirectories(dizin);
    }

    public String kaydet(byte[] veri) {
        BufferedImage kaynak = oku(veri);
        double oran = Math.min(1.0, (double) AZAMI_KENAR / Math.max(kaynak.getWidth(), kaynak.getHeight()));
        int g = Math.max(1, (int) Math.round(kaynak.getWidth() * oran));
        int y = Math.max(1, (int) Math.round(kaynak.getHeight() * oran));
        var hedef = new BufferedImage(g, y, BufferedImage.TYPE_INT_RGB);
        Graphics2D c = hedef.createGraphics();
        c.setColor(Color.WHITE);
        c.fillRect(0, 0, g, y);
        c.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        c.drawImage(kaynak, 0, 0, g, y, null);
        c.dispose();
        String ad = UUID.randomUUID() + ".jpg";
        try {
            ImageIO.write(hedef, "jpg", dizin.resolve(ad).toFile());
        } catch (IOException h) {
            throw new IllegalStateException("Fotoğraf yazılamadı", h);
        }
        return ad;
    }

    private static BufferedImage oku(byte[] veri) {
        try (ImageInputStream akis = ImageIO.createImageInputStream(new ByteArrayInputStream(veri))) {
            Iterator<ImageReader> okuyucular = ImageIO.getImageReaders(akis);
            if (okuyucular.hasNext()) {
                ImageReader o = okuyucular.next();
                try {
                    String tur = o.getFormatName().toLowerCase(java.util.Locale.ROOT);
                    o.setInput(akis, true, true);
                    if ((tur.equals("jpeg") || tur.equals("jpg") || tur.equals("png"))
                            && (long) o.getWidth(0) * o.getHeight(0) <= AZAMI_PIKSEL) {
                        return o.read(0);
                    }
                } finally {
                    o.dispose();
                }
            }
        } catch (IOException | RuntimeException h) {
            log.debug("Fotoğraf okunamadı", h);
        }
        throw IsKuraliHatasi.gecersiz("Fotoğraf JPG ya da PNG olmalı.");
    }

    public byte[] getir(String ad) {
        try {
            return Files.readAllBytes(dizin.resolve(Path.of(ad).getFileName()));
        } catch (IOException h) {
            throw IsKuraliHatasi.bulunamadi("Fotoğraf bulunamadı.");
        }
    }

    public void sil(String ad) {
        try {
            Files.deleteIfExists(dizin.resolve(Path.of(ad).getFileName()));
        } catch (IOException h) {
            log.warn("Fotoğraf silinemedi: {}", ad);
        }
    }
}
