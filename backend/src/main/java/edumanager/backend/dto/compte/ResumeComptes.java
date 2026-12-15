package edumanager.backend.dto.compte;

/** Compteurs affichés en haut de la page des comptes. */
public record ResumeComptes(long total, long administrateurs, long formateurs, long etudiants, long inactifs) {
}
