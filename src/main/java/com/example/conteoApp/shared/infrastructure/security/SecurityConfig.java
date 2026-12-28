package com.example.conteoApp.shared.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    /** Sesiones abiertas de cada usuario, para poder cerrarlas si cambia su acceso. */
    @Bean
    SessionRegistry sessionRegistry() { return new SessionRegistryImpl(); }

    /** Avisa al registro cuando una sesión termina o cambia de identificador. */
    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() { return new HttpSessionEventPublisher(); }

    @Bean
    SecurityFilterChain applicationSecurity(HttpSecurity http, SessionRegistry sessionRegistry) throws Exception {
        AuthenticationSuccessHandler success = (request, response, authentication) -> {
            boolean contador = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_CONTADOR"));
            response.sendRedirect(contador ? "/inventarios/contar" : "/productos");
        };
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/favicon.ico", "/error").permitAll()
                // Solo redirige a la pantalla inicial de cada rol.
                .requestMatchers(HttpMethod.GET, "/").hasAnyRole("MASTER", "FISCALIZADOR", "CONTADOR")
                .requestMatchers("/ws/**").hasAnyRole("MASTER", "FISCALIZADOR", "CONTADOR")
                .requestMatchers(HttpMethod.GET, "/inventarios/nuevo", "/inventarios/*/exportar",
                        "/inventarios/*/conteos/*/corregir")
                    .hasAnyRole("MASTER", "FISCALIZADOR")
                .requestMatchers(HttpMethod.GET, "/inventarios", "/inventarios/", "/inventarios/**",
                        "/stock/comparar", "/stock/comparar/**")
                    .hasAnyRole("MASTER", "FISCALIZADOR", "CONTADOR")
                .requestMatchers(HttpMethod.POST, "/inventarios/*/conteos").hasAnyRole("MASTER", "FISCALIZADOR", "CONTADOR")
                .anyRequest().hasAnyRole("MASTER", "FISCALIZADOR"))
            .formLogin(form -> form.loginPage("/login").successHandler(success).permitAll())
            // -1: sin límite de dispositivos por usuario.
            .sessionManagement(session -> session.maximumSessions(-1)
                    .sessionRegistry(sessionRegistry)
                    .expiredUrl("/login?expired"))
            .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());
        return http.build();
    }
}
