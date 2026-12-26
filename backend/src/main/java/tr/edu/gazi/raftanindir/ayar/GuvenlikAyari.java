package tr.edu.gazi.raftanindir.ayar;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.io.IOException;

/** Oturum çerezi (HttpOnly, SameSite=Strict) + CSRF belirteci. Yönetici uçları rol ile korunur. */
@Configuration
public class GuvenlikAyari {

    @Bean
    SecurityFilterChain guvenlik(HttpSecurity http, SecurityContextRepository depo) throws Exception {
        var csrf = new CsrfTokenRequestAttributeHandler();
        csrf.setCsrfRequestAttributeName(null); // çerez her yanıtta hazır olsun
        http.csrf(c -> c.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrf))
                .securityContext(c -> c.securityContextRepository(depo))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/yonetim/**").hasRole("YONETICI")
                        .requestMatchers("/api/hesap/kayit", "/api/hesap/dogrula", "/api/hesap/kod-yenile",
                                "/api/hesap/giris", "/api/hesap/parola-kodu", "/api/hesap/parola-sifirla",
                                "/api/hesap/ben").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().denyAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((i, y, h) -> yaz(y, 401, "Devam etmek için giriş yap."))
                        .accessDeniedHandler((i, y, h) -> yaz(y, 403, "Bu işlem için yetkin yok ya da oturumun yenilendi. Sayfayı yenileyip tekrar dene.")))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable);
        return http.build();
    }

    private static void yaz(HttpServletResponse yanit, int kod, String mesaj) throws IOException {
        yanit.setStatus(kod);
        yanit.setContentType("application/json;charset=UTF-8");
        yanit.getWriter().write("{\"mesaj\":\"" + mesaj + "\"}");
    }

    @Bean
    SecurityContextRepository oturumDeposu() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    PasswordEncoder parolaKodlayici() {
        return new BCryptPasswordEncoder(12);
    }

    /** Giriş HesapServisi'nde yapılır; bu tanım Spring'in varsayılan kullanıcı üretmesini engeller. */
    @Bean
    UserDetailsService kullaniciYok() {
        return ad -> { throw new UsernameNotFoundException(ad); };
    }
}
