package de.dhbw.reisedashboard.config;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.service.BenutzerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/** Laesst nur Anfragen durch, bei denen in der Session ein Profil gewaehlt ist. */
public class LoginInterceptor implements HandlerInterceptor {

    public static final String SESSION_BENUTZER = "benutzerId";

    // unter dem Namen haengt das Profil an der Anfrage und im Model
    public static final String AKTIVES_PROFIL = "aktivesProfil";

    private final BenutzerService benutzerService;

    public LoginInterceptor(BenutzerService benutzerService) {
        this.benutzerService = benutzerService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SESSION_BENUTZER) != null) {
            Optional<Benutzer> benutzer = benutzerService.ausSession(session);
            if (benutzer.isPresent()) {
                request.setAttribute(AKTIVES_PROFIL, benutzer.get());
                return true;
            }
            // Profil der Sitzung gibt es nicht mehr: Sitzung weg, sonst 500 auf jeder Seite
            session.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/login");
        return false;
    }
}
