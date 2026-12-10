package com.gestion.soporte;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Envía el token CSRF igual que Angular: hace una petición cualquiera, lee la cookie XSRF-TOKEN y la reenvía
 * junto con la cabecera X-XSRF-TOKEN.
 * No se usa csrf() de spring-security-test porque envía el token enmascarado, que la configuración SPA
 * no acepta en la cabecera.
 */
public final class CsrfComoAngular {

    private CsrfComoAngular() {
    }

    public static RequestPostProcessor token(MockMvc mockMvc) throws Exception {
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
        Cookie[] cookies = Arrays.copyOf(cookiesActuales, cookiesActuales.length + 1);
        cookies[cookiesActuales.length] = cookieNueva;
        return cookies;
    }
}
