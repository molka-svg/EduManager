package edumanager.backend.service;

import java.util.Locale;
import java.util.regex.Pattern;

/** Petits outils de nettoyage de texte partagés par les services. */
public final class Textes {

    private Textes() {
    }

    /** E-mail sans espaces et en minuscules : "Lina@EduManager.fr " devient "lina@edumanager.fr". */
    public static String normaliserEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Supprime les espaces en trop : "  Jean   Paul " devient "Jean Paul". */
    public static String nettoyer(String texte) {
        return texte == null ? null : texte.trim().replaceAll("\\s+", " ");
    }

    public static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }

    /**
     * Motif de recherche partielle insensible à la casse (BF-15).
     * Pattern.quote neutralise les caractères spéciaux : chercher ".*" cherche vraiment ".*".
     */
    public static Pattern motifRecherche(String recherche) {
        return Pattern.compile(Pattern.quote(recherche.trim()), Pattern.CASE_INSENSITIVE);
    }
}
