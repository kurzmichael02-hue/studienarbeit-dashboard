package de.dhbw.reisedashboard.config;

import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.service.BenutzerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Laesst nur Anfragen durch, bei denen in der Session ein Benutzer gewaehlt ist.
 * Kein Spring Security, weil die App nur im eigenen WLAN auf dem Pi laeuft und
 * die Profile ohne Passwort gewechselt werden (Profil-Auswahl wie am Fernseher).
 * Die Trennung der Benutzerdaten haengt trotzdem an dieser Session-Id.
 *
 * Das Profil wird hier einmal je Anfrage geladen und an die Anfrage gehaengt. Die Controller
 * holen es von dort (@RequestAttribute) und fragen die Datenbank nicht noch einmal.
 */
public class LoginInterceptor implements HandlerInterceptor {

    public static final String SESSION_BENUTZER = "benutzerId";

    // Unter diesem Namen haengt das Profil der Sitzung an der Anfrage und liegt im Model jeder Seite.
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
            // Die Sitzung zeigt auf ein Profil, das es nicht mehr gibt (Datenbank neu aufgesetzt,
            // Browser noch offen). Mit ihr kommt man nirgends mehr hin, also weg damit, sonst
            // endete jede Seite mit einem 500er statt auf der Profilauswahl.
            session.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/login");
        return false;
    }
}
