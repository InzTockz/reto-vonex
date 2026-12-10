package com.gestion.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Spring Security genera el token CSRF de forma diferida: solo lo escribe en la cookie XSRF-TOKEN
 * si alguien lo lee. En una SPA nadie lo lee en el servidor, así que Angular nunca recibiría la cookie.
 * Este filtro lo lee en cada petición para que la cookie siempre esté disponible.
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        cargarTokenCsrf(request);
        filterChain.doFilter(request, response);
    }

    /** Leer el token obliga a Spring a generarlo y escribir la cookie en la respuesta. */
    static void cargarTokenCsrf(HttpServletRequest request) {
        CsrfToken tokenCsrf = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (tokenCsrf != null) {
            tokenCsrf.getToken();
        }
    }
}
