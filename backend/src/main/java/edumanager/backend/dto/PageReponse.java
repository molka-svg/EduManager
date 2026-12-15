package edumanager.backend.dto;

import java.util.List;

/** Une page de résultats (pagination côté serveur). */
public record PageReponse<T>(List<T> contenu, int page, int taille, long total, int totalPages) {

    public static <T> PageReponse<T> de(List<T> contenu, int page, int taille, long total) {
        int totalPages = (int) Math.ceil((double) total / taille);
        return new PageReponse<>(contenu, page, taille, total, totalPages);
    }
}
