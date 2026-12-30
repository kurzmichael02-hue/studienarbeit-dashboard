package de.dhbw.reisedashboard.config;

import de.dhbw.reisedashboard.service.BenutzerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final BenutzerService benutzerService;
    private final String erlaubteHosts;

    public WebConfig(BenutzerService benutzerService,
                     @Value("${reisedashboard.erlaubte-hosts:}") String erlaubteHosts) {
        this.benutzerService = benutzerService;
        this.erlaubteHosts = erlaubteHosts;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Host und Herkunft zuerst, gilt auch fuer die Pfade ohne Sitzung
        registry.addInterceptor(new HerkunftsInterceptor(erlaubteHosts)).addPathPatterns("/**");
        registry.addInterceptor(new LoginInterceptor(benutzerService))
                .addPathPatterns("/**")
                // Login-Seite selbst, das Anlegen eines neuen Profils, Logout und die statischen
                // Dateien muessen ohne Session gehen, sonst kommt die Login-Seite ohne CSS und man
                // kaeme nie rein (und koennte sich nie das erste Profil anlegen).
                .excludePathPatterns("/login", "/benutzer/neu", "/logout", "/error", "/css/**", "/webjars/**");
    }
}
