package edumanager.backend.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Construction d'un fichier CSV lisible directement par Excel (version française) :
 *  - séparateur ";" (la virgule sert de séparateur décimal en français) ;
 *  - encodage UTF-8 précédé d'un BOM, pour que les accents s'affichent correctement ;
 *  - valeurs entre guillemets si elles contiennent ; " ou un retour à la ligne ;
 *  - protection contre l'injection de formules : une cellule qui commence par = + - @
 *    est préfixée d'une apostrophe, sinon Excel l'exécuterait comme une formule.
 */
public final class ExportCsv {

    private static final String BOM = "\uFEFF";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
            .withZone(ZoneId.of("Europe/Paris"));

    private final StringBuilder contenu = new StringBuilder(BOM);

    public ExportCsv(String... entetes) {
        ligne((Object[]) entetes);
    }

    public ExportCsv ligne(Object... valeurs) {
        for (int i = 0; i < valeurs.length; i++) {
            if (i > 0) contenu.append(';');
            contenu.append(cellule(valeurs[i]));
        }
        contenu.append("\r\n");
        return this;
    }

    public byte[] octets() {
        return contenu.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static String date(Instant instant) {
        return instant == null ? "" : DATE.format(instant);
    }

    /** 12.5 -> "12,5" (format décimal français). */
    public static String nombre(Double valeur) {
        if (valeur == null) return "";
        String texte = valeur == Math.rint(valeur) ? String.valueOf(valeur.longValue()) : String.valueOf(valeur);
        return texte.replace('.', ',');
    }

    static String cellule(Object valeur) {
        if (valeur == null) return "";
        String texte = String.valueOf(valeur);
        if (!texte.isEmpty() && "=+-@\t\r".indexOf(texte.charAt(0)) >= 0) {
            texte = "'" + texte;
        }
        if (texte.contains(";") || texte.contains("\"") || texte.contains("\n") || texte.contains("\r")) {
            texte = "\"" + texte.replace("\"", "\"\"") + "\"";
        }
        return texte;
    }

}
