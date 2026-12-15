package edumanager.backend.dto.etudiant;

import java.util.Map;

/** Compteurs affichés en haut de la page des étudiants. parNiveau : { "L1": 12, "M1": 4, ... } */
public record EtudiantsStats(long total, long actifs, long inactifs, Map<String, Long> parNiveau) {
}
