package tr.edu.gazi.raftanindir;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Oturum, yetki, kayıt ve dosya yükleme denetimleri HTTP üzerinden sınanır. */
class GuvenlikTest extends TemelTest {
    @Autowired
    MockMvc mvc;

    private ResultActions gonder(String yol, String govde, MockHttpSession oturum) throws Exception {
        var istek = post(yol).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(govde);
        return mvc.perform(oturum == null ? istek : istek.session(oturum));
    }

    private MockHttpSession giris(String ad) throws Exception {
        var s = gonder("/api/hesap/giris", "{\"eposta\":\"" + ad + "@demo.test\",\"parola\":\"Demo1234\"}", null).andExpect(status().isOk()).andReturn();
        return (MockHttpSession) s.getRequest().getSession(false);
    }

    @Test
    void yetkiler() throws Exception {
        mvc.perform(get("/api/ilanlar/son")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.mesaj").exists());
        mvc.perform(get("/api/hesap/ben")).andExpect(status().isNoContent());
        var ogrenci = giris("elif");
        mvc.perform(get("/api/ilanlar/son").session(ogrenci)).andExpect(status().isOk());
        mvc.perform(get("/api/yonetim/raporlar").session(ogrenci)).andExpect(status().isForbidden());
        mvc.perform(get("/api/yonetim/raporlar").session(giris("yonetici"))).andExpect(status().isOk());
        mvc.perform(post("/api/talepler").session(ogrenci).contentType(MediaType.APPLICATION_JSON).content("{\"kitapId\":1}"))
                .andExpect(status().isForbidden()); // CSRF belirteci yok
    }

    @Test
    void baskasininIlaniDegistirilemezVeEpostaGorunmez() throws Exception {
        Long i = ilan(mert, "Introduction to Algorithms");
        var elifOturumu = giris("elif");
        mvc.perform(delete("/api/ilanlar/" + i).session(elifOturumu).with(csrf())).andExpect(status().isForbidden());
        String govde = mvc.perform(get("/api/ilanlar/" + i).session(elifOturumu)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(govde).doesNotContain("@demo.test");
    }

    @Test
    void besHataliGirisHesabiKilitler() throws Exception {
        for (int n = 0; n < 5; n++) {
            gonder("/api/hesap/giris", "{\"eposta\":\"elif@demo.test\",\"parola\":\"yanlis\"}", null).andExpect(status().isUnauthorized());
        }
        gonder("/api/hesap/giris", "{\"eposta\":\"elif@demo.test\",\"parola\":\"Demo1234\"}", null).andExpect(status().isTooManyRequests());
    }

    @Test
    void kayitYalnizKurumEpostasiyla() throws Exception {
        String g = "{\"adSoyad\":\"Deneme Öğrenci\",\"eposta\":\"%s\",\"parola\":\"Parola123\",\"aydinlatmaOkundu\":true}";
        gonder("/api/hesap/kayit", g.formatted("a@ornek.com"), null).andExpect(status().isBadRequest());
        gonder("/api/hesap/kayit", g.formatted("a@sahtegazi.edu.tr"), null).andExpect(status().isBadRequest());
        gonder("/api/hesap/kayit", g.formatted("a@gazi.edu.tr"), null).andExpect(status().isOk());
        gonder("/api/hesap/giris", "{\"eposta\":\"a@gazi.edu.tr\",\"parola\":\"Parola123\"}", null).andExpect(status().is(428));
        db.update("update dogrulama_kodu set kod_ozeti = encode(sha256('123456'::bytea), 'hex')");
        gonder("/api/hesap/dogrula", "{\"eposta\":\"a@gazi.edu.tr\",\"kod\":\"000000\"}", null).andExpect(status().isBadRequest());
        assertThat(db.queryForObject("select deneme from dogrulama_kodu", Integer.class)).isEqualTo(1);
        gonder("/api/hesap/dogrula", "{\"eposta\":\"a@gazi.edu.tr\",\"kod\":\"123456\"}", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.adSoyad").value("Deneme Öğrenci"));
    }

    @Test
    void fotografYukleme() throws Exception {
        Long i = ilan(mert, "Introduction to Algorithms");
        var oturum = giris("mert");
        var resim = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(60, 80, BufferedImage.TYPE_INT_RGB), "png", resim);
        String yol = "/api/ilanlar/" + i + "/fotograflar";
        mvc.perform(multipart(yol).file(new MockMultipartFile("dosya", "a.png", "image/png", "resim değil".getBytes())).session(oturum).with(csrf()))
                .andExpect(status().isBadRequest());
        for (int n = 0; n < 4; n++) {
            mvc.perform(multipart(yol).file(new MockMultipartFile("dosya", "a.png", "image/png", resim.toByteArray())).session(oturum).with(csrf()))
                    .andExpect(status().isOk());
        }
        mvc.perform(multipart(yol).file(new MockMultipartFile("dosya", "a.png", "image/png", resim.toByteArray())).session(oturum).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mesaj", containsString("en fazla 4")));
        Long f = db.queryForObject("select min(fotograf_id) from fotograf", Long.class);
        mvc.perform(get("/api/fotograflar/" + f).session(oturum)).andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_JPEG));
    }
}
