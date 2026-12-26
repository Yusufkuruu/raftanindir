package tr.edu.gazi.raftanindir.ayar;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/** Derlenmiş React uygulamasını sunar; bilinmeyen yolları index.html'e yönlendirir. */
@Configuration
public class SayfaAyari implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry kayit) {
        kayit.addResourceHandler("/**").addResourceLocations("classpath:/static/").resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String yol, Resource konum) throws IOException {
                        Resource istenen = konum.createRelative(yol);
                        if (istenen.exists() && istenen.isReadable()) return istenen;
                        if (yol.startsWith("api/")) return null;
                        Resource giris = new ClassPathResource("static/index.html");
                        return giris.exists() ? giris : null;
                    }
                });
    }
}
