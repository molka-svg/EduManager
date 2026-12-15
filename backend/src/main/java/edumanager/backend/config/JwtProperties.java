package edumanager.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Paramètres des jetons JWT, lus dans application.properties (préfixe app.jwt). */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long dureeMinutes, String emetteur) {
}
