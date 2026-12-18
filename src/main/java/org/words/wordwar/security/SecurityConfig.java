package org.words.wordwar.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

/**
 * Login with WordWar's own JWTs. A user logs in (POST /api/auth/login) and gets a token; every other
 * request sends it as "Authorization: Bearer <token>", and the token's subject is the username.
 * Today knowing a username is enough to log in. Google OAuth 2 or phone login will replace only
 * that step: once a user has proved who they are, they get the same kind of token.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** HS256 needs a key of at least 256 bits. */
    private static final int KEY_BYTES = 32;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JsonAuthenticationEntryPoint entryPoint) throws Exception {
        http
                // Tokens travel in the Authorization header, never in cookies, so there's nothing for CSRF to exploit
                .csrf(csrf -> csrf.disable())
                // Uses corsConfigurationSource below
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        // Signing up and logging in happen before there's a token
                        .requestMatchers(HttpMethod.POST, "/api/users", "/api/auth/login").permitAll()
                        .requestMatchers("/api/health", "/error").permitAll()
                        // A browser can't add an Authorization header to the WebSocket handshake.
                        // The token is checked on STOMP CONNECT instead (StompAuthInterceptor)
                        .requestMatchers("/ws/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(entryPoint))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint));
        return http.build();
    }

    /**
     * Lets a browser front end served from another origin call the API (wordwar.allowed-origins).
     * Only browsers check this: the iOS and Android apps don't need it.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${wordwar.allowed-origins:}") List<String> allowedOrigins) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(allowedOrigins);
        cors.setAllowedMethods(List.of("GET", "POST", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }

    /**
     * The key that signs and checks tokens, from wordwar.jwt.secret (Base64). With no secret set, a new
     * random key is made on every start, so tokens stop working after a restart. That costs nothing
     * while the H2 database also forgets every user on restart.
     */
    @Bean
    public SecretKey jwtSigningKey(@Value("${wordwar.jwt.secret:}") String secret) {
        byte[] keyBytes;
        if (secret.isBlank()) {
            keyBytes = new byte[KEY_BYTES];
            new SecureRandom().nextBytes(keyBytes);
        } else {
            keyBytes = Base64.getDecoder().decode(secret);
            if (keyBytes.length < KEY_BYTES) {
                throw new IllegalStateException("wordwar.jwt.secret must be at least " + KEY_BYTES + " bytes once Base64-decoded");
            }
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    /** Checks the signature and that the token hasn't expired. */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSigningKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
