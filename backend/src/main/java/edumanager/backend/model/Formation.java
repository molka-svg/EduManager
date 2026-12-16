package edumanager.backend.model;

import java.time.Instant;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Une formation (collection "formations").
 * Les étapes d'évaluation sont IMBRIQUÉES : elles n'existent pas en dehors de la formation
 * et sont toujours lues avec elle.
 */
@Document(collection = "formations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Formation {

    @Id
    private String id;

    private String titre;

    private String description;

    private String categorie;

    private Double prix;

    private Integer duree;          // en heures

    private Integer capaciteMax;

    private Integer nbInscrits;     // champ calculé : inscriptions ACTIVES

    private ObjectId formateurId;   // référence vers formateurs

    private Instant dateDebut;

    private Instant dateFin;

    private StatutFormation statut;

    private List<Etape> etapes;

    /** Étape d'évaluation (TP, projet, examen...) avec son coefficient. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Etape {
        private String code;
        private String libelle;
        private Integer coefficient;
        private Integer ordre;
    }
}
