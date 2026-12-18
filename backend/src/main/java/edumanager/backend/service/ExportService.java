package edumanager.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import org.springframework.stereotype.Service;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.etudiant.EtudiantResume;
import edumanager.backend.dto.inscription.InscriptionLigne;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutInscription;
import edumanager.backend.model.StatutProfil;

/**
 * Export CSV des listes de l'administration (BF-70).
 * L'export reprend EXACTEMENT les filtres de la liste affichée : il réutilise les mêmes méthodes
 * de service, page par page, au lieu de dupliquer les requêtes.
 */
@Service
public class ExportService {

    private static final int TAILLE_PAGE = 100;
    /** Garde-fou : au plus 50 000 lignes par fichier. */
    private static final int PAGES_MAX = 500;

    private final EtudiantService etudiants;
    private final InscriptionService inscriptions;

    public ExportService(EtudiantService etudiants, InscriptionService inscriptions) {
        this.etudiants = etudiants;
        this.inscriptions = inscriptions;
    }

    public byte[] etudiants(String recherche, Niveau niveau, StatutProfil statut, String tri) {
        ExportCsv csv = new ExportCsv("Nom", "Prénom", "E-mail", "Niveau", "Statut", "Date de création",
                "Inscriptions actives", "Compte de connexion");
        for (EtudiantResume e : toutes(page -> etudiants.lister(recherche, niveau, statut, tri, page, TAILLE_PAGE))) {
            csv.ligne(e.nom(), e.prenom(), e.email(), e.niveau(),
                    e.statut() == StatutProfil.ACTIF ? "Actif" : "Inactif",
                    ExportCsv.date(e.dateCreation()), e.nbInscriptions(), e.aUnCompte() ? "Oui" : "Non");
        }
        return csv.octets();
    }

    public byte[] inscriptions(String recherche, String formationId, String etudiantId, StatutInscription statut) {
        ExportCsv csv = new ExportCsv("Étudiant", "E-mail", "Niveau", "Formation", "Catégorie",
                "Début de la formation", "Date d'inscription", "Statut", "Moyenne / 20");
        for (InscriptionLigne i : toutes(page -> inscriptions.lister(recherche, formationId, etudiantId, statut,
                page, TAILLE_PAGE))) {
            csv.ligne(i.etudiantPrenom() + " " + i.etudiantNom(), i.etudiantEmail(), i.etudiantNiveau(),
                    i.formationTitre(), i.formationCategorie(), ExportCsv.date(i.formationDateDebut()),
                    ExportCsv.date(i.dateInscription()),
                    i.statut() == StatutInscription.ACTIVE ? "Active" : "Annulée",
                    ExportCsv.nombre(i.moyenne()));
        }
        return csv.octets();
    }

    /** Parcourt toutes les pages d'une liste paginée. */
    private static <T> List<T> toutes(IntFunction<PageReponse<T>> pageNumero) {
        List<T> resultat = new ArrayList<>();
        for (int page = 0; page < PAGES_MAX; page++) {
            PageReponse<T> p = pageNumero.apply(page);
            resultat.addAll(p.contenu());
            if (page + 1 >= p.totalPages()) break;
        }
        return resultat;
    }
}
