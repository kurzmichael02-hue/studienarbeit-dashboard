package de.dhbw.reisedashboard.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Weist Anfragen an fremde Hostnamen und Formulare von fremden Seiten mit 403 ab. */
public class HerkunftsInterceptor implements HandlerInterceptor {

    private static final Set<String> LESEND = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final Set<String> erlaubteHosts = new HashSet<>();

    // weitereHosts: Namen aus der Konfiguration, mit Komma getrennt
    public HerkunftsInterceptor(String weitereHosts) {
        erlaubteHosts.add("localhost");
        try {
            String rechner = InetAddress.getLocalHost().getHostName().toLowerCase(Locale.ROOT);
            erlaubteHosts.add(rechner);
            erlaubteHosts.add(rechner + ".local");
        } catch (UnknownHostException e) {
            // kein Rechnername, dann ohne
        }
        if (weitereHosts != null) {
            for (String host : weitereHosts.split(",")) {
                if (!host.isBlank()) {
                    erlaubteHosts.add(host.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Fehlerseite nicht noch mal pruefen
        if (request.getDispatcherType() == DispatcherType.ERROR) {
            return true;
        }
        if (!hostErlaubt(request.getServerName())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        if (LESEND.contains(request.getMethod())) {
            return true;
        }
        String origin = request.getHeader("Origin");
        if (origin == null) {
            // manche Browser schicken nur den Referer
            origin = request.getHeader("Referer");
        }
        if (origin == null || gleicheHerkunft(origin, request)) {
            return true;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN);
        return false;
    }

    private boolean hostErlaubt(String host) {
        if (host == null) {
            return false;
        }
        String name = host.toLowerCase(Locale.ROOT);
        return istIpAdresse(name) || erlaubteHosts.contains(name);
    }

    // IP-Adressen lassen sich nicht umbiegen, Namen schon
    private static boolean istIpAdresse(String host) {
        return host.matches("\\d{1,3}(\\.\\d{1,3}){3}") || host.startsWith("[") || host.contains(":");
    }

    private static boolean gleicheHerkunft(String origin, HttpServletRequest request) {
        URI herkunft;
        try {
            herkunft = new URI(origin);
        } catch (URISyntaxException e) {
            return false;
        }
        // "null" = Browser nennt die Herkunft nicht
        if (herkunft.getHost() == null) {
            return false;
        }
        int port = herkunft.getPort();
        if (port == -1) {
            port = "https".equalsIgnoreCase(herkunft.getScheme()) ? 443 : 80;
        }
        return herkunft.getHost().equalsIgnoreCase(request.getServerName()) && port == request.getServerPort();
    }
}
