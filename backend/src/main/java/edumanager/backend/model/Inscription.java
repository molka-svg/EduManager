package edumanager.backend.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Inscription d'un étudiant à une formation (collection "inscriptions").
 * Deux RÉFÉRENCES (étudiant, formation) et des notes IMBRIQUÉES.
 * Index unique { etudiantId, formationId } : une seule inscription par couple (RG-03).
 */
@Document(collection = "inscriptions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inscription {

    @Id
    private String id;

    private ObjectId etudiantId;

    private ObjectId formationId;

    private Instant dateInscription;

    private StatutInscription statut;

    @Builder.Default
    private List<Note> notes = new ArrayList<>();

    private Double moyenne;          // champ calculé : moyenne pondérée des étapes notées

    /** Note d'une étape : "etape" contient le code de l'étape de la formation. */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Note {
        private String etape;
        private Double valeur;
    }
}
