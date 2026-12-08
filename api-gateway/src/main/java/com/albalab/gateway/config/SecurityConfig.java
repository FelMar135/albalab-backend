package com.albalab.gateway.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(
                                "/api/auth/**",
                                "/api/admin/auth/login",
                                "/api/webpay/retorno",
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/colaboradores/publicos").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**").permitAll()
                        .pathMatchers("/api/admin/**").hasAuthority("SCOPE_ADMIN")
                        .pathMatchers("/api/colaboradores/admin/**").hasAuthority("SCOPE_ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/colaboradores").hasAuthority("SCOPE_ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/colaboradores/**").hasAuthority("SCOPE_ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/colaboradores/**").hasAuthority("SCOPE_ADMIN")
                        .pathMatchers("/api/productos/**").hasAnyAuthority("SCOPE_ADMIN", "SCOPE_CATALOGO")
                        .pathMatchers("/api/usuarios/me").hasAnyAuthority("SCOPE_USER", "SCOPE_CATALOGO", "SCOPE_SOPORTE")
                        .pathMatchers(HttpMethod.GET, "/api/usuarios").hasAnyAuthority("SCOPE_ADMIN", "SCOPE_SOPORTE")
                        .pathMatchers("/api/usuarios", "/api/usuarios/*", "/api/usuarios/*/rol").hasAuthority("SCOPE_ADMIN")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder(@Value("${jwt.secret}") String secret) {
        return NimbusReactiveJwtDecoder.withSecretKey(secretKey(secret)).build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static SecretKey secretKey(String secret) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(hash, "HmacSHA256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("No se pudo construir la clave JWT", ex);
        }
    }
}
