package edumanager.backend.dto.inscription;

/** Compteurs de la page des inscriptions. */
public record InscriptionsStats(long actives, long annulees, long formationsCompletes, long placesRestantes) {
}
