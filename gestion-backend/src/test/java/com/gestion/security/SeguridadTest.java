package com.gestion.security;

import com.gestion.entity.Roles;
import com.gestion.entity.UsuarioEntity;
import com.gestion.repository.UsuarioRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadTest {

    private static final String USERNAME = "admin";
    private static final String PASSWORD = "ClaveSegura123";
    private static final String COOKIE_REMEMBER_ME = "remember-me";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void prepararDatos() {
        jdbcTemplate.update("DELETE FROM persistent_logins");
        usuarioRepository.deleteAll();
        crearUsuario(USERNAME, PASSWORD, Roles.ADMINISTRADOR, true);
        crearUsuario("deshabilitado", PASSWORD, Roles.USUARIO, false);
    }

    @Test
    void sinSesionRespondeNoAutenticado() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401));
    }

    @Test
    void cualquierPeticionEntregaLaCookieCsrfParaAngular() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    @Test
    void unaPeticionAnonimaNoCreaSesion() throws Exception {
        MvcResult resultado = mockMvc.perform(get("/api/auth/me")).andReturn();
        assertThat(resultado.getRequest().getSession(false)).isNull();
    }

    @Test
    void loginCorrectoDevuelveUsuarioYCookieRememberMeHttpOnly() throws Exception {
        mockMvc.perform(login(USERNAME, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(USERNAME))
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(cookie().exists(COOKIE_REMEMBER_ME))
                .andExpect(cookie().httpOnly(COOKIE_REMEMBER_ME, true));

        assertThat(cantidadTokensRememberMe()).isEqualTo(1);
    }

    @Test
    void passwordIncorrectaYUsuarioInexistenteDanElMismoMensaje() throws Exception {
        String mensajePasswordIncorrecta = mockMvc.perform(login(USERNAME, "incorrecta"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String mensajeUsuarioInexistente = mockMvc.perform(login("no-existe", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(mensajeUsuarioInexistente).isEqualTo(mensajePasswordIncorrecta);
    }

    @Test
    void usuarioDeshabilitadoNoPuedeIniciarSesion() throws Exception {
        mockMvc.perform(login("deshabilitado", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void loginSinTokenCsrfEsRechazado() throws Exception {
        mockMvc.perform(post("/api/auth/login").param("username", USERNAME).param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void laCookieRememberMeReabreLaSesionSinJsessionid() throws Exception {
        Cookie rememberMe = mockMvc.perform(login(USERNAME, PASSWORD))
                .andReturn().getResponse().getCookie(COOKIE_REMEMBER_ME);

        // Petición nueva, sin sesión: simula volver al día siguiente con el navegador cerrado.
        mockMvc.perform(get("/api/auth/me").cookie(rememberMe))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(USERNAME))
                // El token rota en cada uso: la respuesta trae una cookie nueva.
                .andExpect(cookie().exists(COOKIE_REMEMBER_ME));
    }

    @Test
    void logoutBorraLosTokensYLaCookieDejaDeServir() throws Exception {
        Cookie rememberMe = mockMvc.perform(login(USERNAME, PASSWORD))
                .andReturn().getResponse().getCookie(COOKIE_REMEMBER_ME);
        MvcResult sesionReabierta = mockMvc.perform(get("/api/auth/me").cookie(rememberMe)).andReturn();
        MockHttpSession sesion = (MockHttpSession) sesionReabierta.getRequest().getSession(false);
        Cookie rememberMeRotada = sesionReabierta.getResponse().getCookie(COOKIE_REMEMBER_ME);

        mockMvc.perform(post("/api/auth/logout").session(sesion).with(tokenCsrfComoAngular()))
                .andExpect(status().isNoContent());

        assertThat(cantidadTokensRememberMe()).isZero();
        mockMvc.perform(get("/api/auth/me").cookie(rememberMeRotada))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioSinRolAdministradorNoPuedeEliminarContactos() throws Exception {
        mockMvc.perform(delete("/api/contactos/1").with(user("ana").roles("USUARIO")).with(tokenCsrfComoAngular()))
                .andExpect(status().isForbidden());
    }

    @Test
    void rutasFueraDeLaApiEstanBloqueadas() throws Exception {
        mockMvc.perform(get("/cualquier-ruta").with(user(USERNAME).roles("ADMINISTRADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void laPasswordSeGuardaConBcrypt() {
        String passwordGuardada = usuarioRepository.findByUsername(USERNAME).orElseThrow().getPassword();
        assertThat(passwordGuardada).startsWith("$2a$").isNotEqualTo(PASSWORD);
    }

    private org.springframework.test.web.servlet.RequestBuilder login(String username, String password) throws Exception {
        return post("/api/auth/login")
                .param("username", username)
                .param("password", password)
                .with(tokenCsrfComoAngular());
    }

    /**
     * Imita a Angular: hace una petición cualquiera, lee la cookie XSRF-TOKEN y la reenvía junto con la
     * cabecera X-XSRF-TOKEN. (El csrf() de spring-security-test envía el token enmascarado, que la
     * configuración SPA no acepta en la cabecera.)
     */
    private RequestPostProcessor tokenCsrfComoAngular() throws Exception {
        Cookie cookieCsrf = mockMvc.perform(get("/api/auth/me")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        return peticion -> {
            peticion.setCookies(agregarCookie(peticion.getCookies(), cookieCsrf));
            peticion.addHeader("X-XSRF-TOKEN", cookieCsrf.getValue());
            return peticion;
        };
    }

    private static Cookie[] agregarCookie(Cookie[] cookiesActuales, Cookie cookieNueva) {
        if (cookiesActuales == null) {
            return new Cookie[]{cookieNueva};
        }
        Cookie[] cookies = java.util.Arrays.copyOf(cookiesActuales, cookiesActuales.length + 1);
        cookies[cookiesActuales.length] = cookieNueva;
        return cookies;
    }

    private void crearUsuario(String username, String password, Roles rol, boolean activo) {
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol(rol);
        usuario.setEstado(activo);
        usuarioRepository.save(usuario);
    }

    private Integer cantidadTokensRememberMe() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM persistent_logins", Integer.class);
    }
}
