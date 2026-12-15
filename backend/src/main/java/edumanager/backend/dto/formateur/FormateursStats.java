package edumanager.backend.dto.formateur;

import java.util.List;

/** Compteurs de la page des formateurs, et la liste des spécialités existantes (pour le filtre). */
public record FormateursStats(long total, long actifs, long inactifs, long sansFormation, List<String> specialites) {
}
