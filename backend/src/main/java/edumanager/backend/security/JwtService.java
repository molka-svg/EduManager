package edumanager.backend.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import edumanager.backend.config.JwtProperties;
import edumanager.backend.model.Utilisateur;

/**
 * Génère les jetons JWT signés (HMAC-SHA256).
 * La vérification des jetons reçus est faite automatiquement par Spring Security
 * (voir SecurityConfig : oauth2ResourceServer).
 */
@Service
public class JwtService {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_EMAIL = "email";

    private final JwtEncoder encoder;
    private final JwtProperties proprietes;

    public JwtService(JwtEncoder encoder, JwtProperties proprietes) {
        this.encoder = encoder;
        this.proprietes = proprietes;
    }

    public JetonGenere generer(Utilisateur utilisateur) {
        Instant maintenant = Instant.now();
        Instant expiration = maintenant.plus(proprietes.dureeMinutes(), ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(proprietes.emetteur())
                .subject(utilisateur.getId())                       // identifiant du compte
                .issuedAt(maintenant)
                .expiresAt(expiration)
                .claim(CLAIM_EMAIL, utilisateur.getEmail())
                .claim(CLAIM_ROLE, utilisateur.getRole().name())     // ADMIN, FORMATEUR ou ETUDIANT
                .build();

        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        String jeton = encoder.encode(JwtEncoderParameters.from(entete, claims)).getTokenValue();
        return new JetonGenere(jeton, expiration);
    }

    public record JetonGenere(String valeur, Instant expiration) {
    }
}
