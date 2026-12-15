package edumanager.backend.config;

import java.util.Arrays;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import edumanager.backend.repository.UtilisateurRepository;
import edumanager.backend.security.CompteActifFilter;
import edumanager.backend.security.JwtService;

/**
 * Configuration de la sécurité :
 *  - API sans état (pas de session serveur) : chaque requête porte son jeton JWT ;
 *  - mots de passe hachés avec BCrypt ;
 *  - accès aux routes selon le rôle contenu dans le jeton.
 */
@Configuration
@EnableMethodSecurity   // active @PreAuthorize sur les contrôleurs
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtreSecurite(HttpSecurity http, UtilisateurRepository utilisateurs) throws Exception {
        http
            // CSRF inutile : pas de cookie de session, le jeton est envoyé dans l'en-tête Authorization
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/connexion").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/formateur/**").hasRole("FORMATEUR")
                .requestMatchers("/api/etudiant/**").hasRole("ETUDIANT")
                .anyRequest().authenticated())
            // Vérifie la signature et l'expiration du jeton "Authorization: Bearer ..."
            .oauth2ResourceServer(rs -> rs
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurRoles()))
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            // Puis vérifie que le compte est toujours actif (désactivation immédiate)
            .addFilterAfter(new CompteActifFilter(utilisateurs), BearerTokenAuthenticationFilter.class)
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }

    /** Transforme le claim "role" du jeton en autorité Spring "ROLE_ADMIN", "ROLE_FORMATEUR"... */
    private JwtAuthenticationConverter convertisseurRoles() {
        JwtGrantedAuthoritiesConverter autorites = new JwtGrantedAuthoritiesConverter();
        autorites.setAuthoritiesClaimName(JwtService.CLAIM_ROLE);
        autorites.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(autorites);
        return convertisseur;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private SecretKey cleSecrete(JwtProperties proprietes) {
        byte[] octets = java.util.Base64.getDecoder().decode(proprietes.secret());
        return new SecretKeySpec(octets, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(JwtProperties proprietes) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cleSecrete(proprietes)));
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties proprietes) {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withSecretKey(cleSecrete(proprietes))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Vérifie aussi l'émetteur, en plus de l'expiration
        decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(proprietes.emetteur()));
        return decodeur;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.origines}") String origines) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origines.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
