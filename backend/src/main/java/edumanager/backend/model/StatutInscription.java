package edumanager.backend.model;

/** Une inscription n'est jamais supprimée par l'interface : elle est annulée (historique conservé). */
public enum StatutInscription {
    ACTIVE,
    ANNULEE
}
