package com.gestion.config;

import com.gestion.security.CsrfCookieFilter;
import com.gestion.security.ManejadorRespuestasSeguridad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.servlet.CookieSameSiteSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.security.web.savedrequest.NullRequestCache;

import javax.sql.DataSource;

@Configuration
public class SecurityConfig {

    private static final int DURACION_SESION_RECORDADA_SEGUNDOS = 14 * 24 * 60 * 60; // 14 días

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Guarda los tokens de remember-me en la tabla persistent_logins (migración V2). */
    @Bean
    public PersistentTokenRepository persistentTokenRepository(DataSource dataSource) {
        JdbcTokenRepositoryImpl repositorioTokens = new JdbcTokenRepositoryImpl();
        repositorioTokens.setDataSource(dataSource);
        return repositorioTokens;
    }

    /** SameSite=Lax en todas las cookies (sesión, remember-me y XSRF-TOKEN). */
    @Bean
    public CookieSameSiteSupplier cookieSameSiteSupplier() {
        return CookieSameSiteSupplier.ofLax();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ManejadorRespuestasSeguridad manejadorRespuestas,
            PersistentTokenRepository persistentTokenRepository,
            UserDetailsService userDetailsService,
            @Value("${app.seguridad.clave-remember-me}") String claveRememberMe,
            @Value("${app.seguridad.cookie-segura}") boolean cookieSegura) throws Exception {

        http
                // Cookie XSRF-TOKEN legible por Angular, que la devuelve en la cabecera X-XSRF-TOKEN.
                .csrf(csrf -> csrf.spa())
                .addFilterAfter(new CsrfCookieFilter(), AnonymousAuthenticationFilter.class)

                .authorizeHttpRequests(autorizacion -> autorizacion
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/contactos/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())

                // Login por formulario (username y password como parámetros) que responde JSON en vez de redirigir.
                .formLogin(login -> login
                        .loginPage("/login") // ruta de Angular; evita la página de login HTML de Spring
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler(manejadorRespuestas::loginExitoso)
                        .failureHandler(manejadorRespuestas::loginFallido))

                // Sesión persistente: la cookie remember-me reabre la sesión aunque JSESSIONID haya expirado.
                .rememberMe(recordarSesion -> recordarSesion
                        .tokenRepository(persistentTokenRepository)
                        .userDetailsService(userDetailsService)
                        .key(claveRememberMe)
                        .alwaysRemember(true) // la prueba exige que la sesión dure hasta cerrar sesión
                        .tokenValiditySeconds(DURACION_SESION_RECORDADA_SEGUNDOS)
                        .useSecureCookie(cookieSegura))

                // El logout borra la sesión, los tokens remember-me del usuario y las cookies.
                .logout(cierreSesion -> cierreSesion
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
                        .deleteCookies("JSESSIONID"))

                // Sin caché de peticiones: sirve para redirigir tras el login en apps HTML; en una API solo
                // crearía sesiones innecesarias para usuarios anónimos.
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))

                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(manejadorRespuestas::noAutenticado)
                        .accessDeniedHandler(manejadorRespuestas::accesoDenegado));

        return http.build();
    }
}
