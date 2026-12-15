package edumanager.backend.security;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import edumanager.backend.repository.UtilisateurRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Exécuté après la vérification du jeton : refuse la requête si le compte
 * a été désactivé ou supprimé depuis la création du jeton.
 * Sans ce filtre, un compte désactivé resterait utilisable jusqu'à l'expiration
 * de son jeton (2 heures).
 * Coût : une lecture par _id (index par défaut de MongoDB) par requête authentifiée.
 */
public class CompteActifFilter extends OncePerRequestFilter {

    private final UtilisateurRepository utilisateurs;

    public CompteActifFilter(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jeton) {
            boolean actif = utilisateurs.findById(jeton.getToken().getSubject())
                    .map(u -> u.isActif())
                    .orElse(false);
            if (!actif) {
                SecurityContextHolder.clearContext();
                reponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                reponse.setContentType("application/json;charset=UTF-8");
                reponse.getWriter().write(
                        "{\"statut\":401,\"message\":\"Votre compte est désactivé ou n'existe plus.\",\"erreurs\":{}}");
                return;
            }
        }
        suite.doFilter(requete, reponse);
    }
}
