package edumanager.backend.dto.formation;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Création (BF-31) ou modification (BF-32) d'une formation.
 * Le statut n'est pas saisi : il est calculé (OUVERTE / COMPLETE selon les places),
 * et l'archivage se fait par une action dédiée (BF-33).
 */
public record FormationRequest(

        @NotBlank(message = "Le titre est obligatoire.")
        @Size(max = 150, message = "Le titre est trop long (150 caractères maximum).")
        String titre,

        @NotBlank(message = "La description est obligatoire.")
        @Size(max = 2000, message = "La description est trop longue (2000 caractères maximum).")
        String description,

        @NotBlank(message = "La catégorie est obligatoire.")
        @Size(max = 80, message = "La catégorie est trop longue.")
        String categorie,

        @NotNull(message = "Le prix est obligatoire.")
        @DecimalMin(value = "0", message = "Le prix ne peut pas être négatif.")
        @DecimalMax(value = "100000", message = "Le prix est trop élevé.")
        Double prix,

        @NotNull(message = "La durée est obligatoire.")
        @Min(value = 1, message = "La durée est d'au moins 1 heure.")
        @Max(value = 2000, message = "La durée est trop longue.")
        Integer duree,

        @NotNull(message = "La capacité est obligatoire.")
        @Min(value = 1, message = "La capacité est d'au moins 1 place.")
        @Max(value = 1000, message = "La capacité est trop élevée.")
        Integer capaciteMax,

        @NotBlank(message = "Choisissez le formateur responsable.")
        String formateurId,

        @NotNull(message = "La date de début est obligatoire.")
        LocalDate dateDebut,

        @NotNull(message = "La date de fin est obligatoire.")
        LocalDate dateFin,

        @NotEmpty(message = "Ajoutez au moins une étape d'évaluation.")
        @Size(max = 10, message = "10 étapes au maximum.")
        List<@Valid EtapeRequest> etapes) {

    /**
     * Une étape d'évaluation (BF-55). code : vide pour une nouvelle étape (il est alors généré),
     * renseigné pour une étape existante (les notes déjà saisies y sont rattachées).
     * L'ordre est celui de la liste.
     */
    public record EtapeRequest(
            @Size(max = 30) String code,

            @NotBlank(message = "Le libellé de l'étape est obligatoire.")
            @Size(max = 60, message = "Le libellé de l'étape est trop long.")
            String libelle,

            @NotNull(message = "Le coefficient est obligatoire.")
            @Min(value = 1, message = "Le coefficient est compris entre 1 et 10.")
            @Max(value = 10, message = "Le coefficient est compris entre 1 et 10.")
            Integer coefficient) {
    }
}
