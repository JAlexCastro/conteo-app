package com.example.conteoApp.shared.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    SecurityFilterChain applicationSecurity(HttpSecurity http) throws Exception {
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
                .requestMatchers(HttpMethod.GET, "/inventarios/nuevo").hasAnyRole("MASTER", "FISCALIZADOR")
                .requestMatchers(HttpMethod.GET, "/inventarios", "/inventarios/", "/inventarios/**",
                        "/stock/comparar", "/stock/comparar/**")
                    .hasAnyRole("MASTER", "FISCALIZADOR", "CONTADOR")
                .requestMatchers(HttpMethod.POST, "/inventarios/*/conteos").hasAnyRole("MASTER", "FISCALIZADOR", "CONTADOR")
                .anyRequest().hasAnyRole("MASTER", "FISCALIZADOR"))
            .formLogin(form -> form.loginPage("/login").successHandler(success).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());
        return http.build();
    }
}
