package de.dhbw.reisedashboard;

import de.dhbw.reisedashboard.config.LoginInterceptor;
import de.dhbw.reisedashboard.model.Benutzer;
import de.dhbw.reisedashboard.repository.BenutzerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginFlowTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BenutzerRepository benutzerRepository;

    private Integer benutzerId;

    @BeforeEach
    void profilAnlegen() {
        benutzerId = benutzerRepository.save(new Benutzer("Michael", "Kurz", 0)).getBenutzerID();
    }

    private MockHttpSession sessionVon(Integer kennung) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, kennung);
        return session;
    }

    @Test
    void ohneSessionGehtsZurLoginSeite() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void mitSessionKommtManRein() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzerId);

        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk());
    }

    // Das Profil wurde geloescht (oder die Datenbank neu aufgesetzt), der Browser hat die Sitzung noch.
    @Test
    void sitzungAufGeloeschtesProfilWirdVerworfenUndLandetAufDerProfilauswahl() throws Exception {
        MockHttpSession fuerGet = sessionVon(benutzerId);
        MockHttpSession fuerPost = sessionVon(benutzerId);
        benutzerRepository.deleteById(benutzerId);

        mockMvc.perform(get("/").session(fuerGet))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(post("/notizen").session(fuerPost).param("inhalt", "Reisepass verlaengern"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertTrue(fuerGet.isInvalid());
        assertTrue(fuerPost.isInvalid());
    }

    @Test
    void sitzungMitUnbrauchbarerKennungLandetAufDerProfilauswahl() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, "keine Zahl");

        mockMvc.perform(get("/").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        assertTrue(session.isInvalid());
    }

    @Test
    void aktivesProfilLiegtImModelDerSeite() throws Exception {
        Benutzer benutzer = benutzerRepository.findById(benutzerId).orElseThrow();

        mockMvc.perform(get("/").session(sessionVon(benutzerId)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(LoginInterceptor.AKTIVES_PROFIL, benutzer))
                .andExpect(model().attribute("benutzer", benutzer));
    }

    @Test
    void aufDerProfilauswahlGibtEsKeinAktivesProfil() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist(LoginInterceptor.AKTIVES_PROFIL))
                .andExpect(model().attributeExists("benutzer"));
    }

    @Test
    void anmeldenOhneKennungGibtVierHundert() throws Exception {
        mockMvc.perform(post("/login"))
                .andExpect(status().isBadRequest())
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, (Object) null));
        mockMvc.perform(post("/login").param("benutzerId", ""))
                .andExpect(status().isBadRequest())
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, (Object) null));
    }

    @Test
    void anmeldenMitNichtnumerischerKennungGibtVierHundert() throws Exception {
        mockMvc.perform(post("/login").param("benutzerId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, (Object) null));
    }

    @Test
    void anmeldenSetztSessionUndLeitetUm() throws Exception {
        mockMvc.perform(post("/login").param("benutzerId", benutzerId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, benutzerId));
    }

    @Test
    void unbekanntesProfilKommtNichtRein() throws Exception {
        mockMvc.perform(post("/login").param("benutzerId", "99999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, (Object) null));
    }

    @Test
    void neuesProfilWirdAngelegtUndAngemeldet() throws Exception {
        long vorher = benutzerRepository.count();

        mockMvc.perform(post("/benutzer/neu").param("vorname", "Schayan").param("nachname", "Goudarzi"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, notNullValue()));

        assertEquals(vorher + 1, benutzerRepository.count());
    }

    @Test
    void abmeldenLoeschtSession() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(LoginInterceptor.SESSION_BENUTZER, benutzerId);

        mockMvc.perform(post("/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/").session(session))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void statischeDateienBrauchenKeinLogin() throws Exception {
        mockMvc.perform(get("/css/app.css"))
                .andExpect(status().isOk());
    }

    @Test
    void neuesProfilOhneVornameLeitetZurueckZurAuswahl() throws Exception {
        long vorher = benutzerRepository.count();

        mockMvc.perform(post("/benutzer/neu").param("vorname", "   ").param("nachname", "Goudarzi"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("fehler", "Der Vorname darf nicht leer sein."))
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, (Object) null));

        assertEquals(vorher, benutzerRepository.count());
    }

    @Test
    void neuesProfilMitZuLangemNachnamenLeitetZurueckZurAuswahl() throws Exception {
        long vorher = benutzerRepository.count();

        mockMvc.perform(post("/benutzer/neu").param("vorname", "Schayan").param("nachname", "g".repeat(256)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("fehler", "Der Nachname darf höchstens 255 Zeichen haben."))
                .andExpect(request().sessionAttribute(LoginInterceptor.SESSION_BENUTZER, (Object) null));

        assertEquals(vorher, benutzerRepository.count());
    }
}
