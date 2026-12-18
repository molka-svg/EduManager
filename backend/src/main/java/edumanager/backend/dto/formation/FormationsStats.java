package edumanager.backend.dto.formation;

import java.util.List;

/** Compteurs de la page des formations, et les catégories existantes (pour le filtre). */
public record FormationsStats(long total, long ouvertes, long completes, long archivees, long aVenir,
                              List<String> categories) {
}
