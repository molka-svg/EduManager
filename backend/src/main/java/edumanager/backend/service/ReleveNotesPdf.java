package edumanager.backend.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;

import edumanager.backend.dto.espaceetudiant.MesNotes;
import edumanager.backend.dto.espaceetudiant.MesNotes.FormationNotee;
import edumanager.backend.dto.espaceetudiant.MesNotes.NoteEtape;
import edumanager.backend.model.Etudiant;

/**
 * Mise en page du relevé de notes en PDF (BF-71), avec la bibliothèque OpenPDF.
 * Les données viennent de EspaceEtudiantService.mesNotes : le PDF affiche exactement
 * les mêmes notes, moyennes et décisions que la page « Mes notes ».
 */
final class ReleveNotesPdf {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH).withZone(PARIS);
    private static final DateTimeFormatter DATE_COURTE = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(PARIS);

    private static final Color VIOLET = new Color(0x63, 0x38, 0xb8);
    private static final Color VIOLET_FONCE = new Color(0x2a, 0x15, 0x5c);
    private static final Color VIOLET_CLAIR = new Color(0xf4, 0xef, 0xfd);
    private static final Color GRIS = new Color(0x61, 0x5a, 0x75);
    private static final Color BORDURE = new Color(0xe6, 0xe0, 0xef);
    private static final Color VERT = new Color(0x1b, 0x7a, 0x3d);
    private static final Color ROUGE = new Color(0xb4, 0x23, 0x18);
    private static final Color ORANGE = new Color(0x9a, 0x34, 0x12);

    private static final Font TITRE = new Font(Font.HELVETICA, 20, Font.BOLD, VIOLET_FONCE);
    private static final Font MARQUE = new Font(Font.HELVETICA, 11, Font.BOLD, VIOLET);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.BLACK);
    private static final Font GRAS = new Font(Font.HELVETICA, 10, Font.BOLD, Color.BLACK);
    private static final Font DISCRET = new Font(Font.HELVETICA, 9, Font.NORMAL, GRIS);
    private static final Font SECTION = new Font(Font.HELVETICA, 12, Font.BOLD, VIOLET_FONCE);
    private static final Font ENTETE = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
    private static final Font GRANDE_VALEUR = new Font(Font.HELVETICA, 18, Font.BOLD, VIOLET_FONCE);

    private ReleveNotesPdf() {
    }

    static byte[] generer(Etudiant etudiant, MesNotes notes) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 48, 48, 48, 60);
        PdfWriter writer = PdfWriter.getInstance(document, sortie);
        writer.setPageEvent(new PiedDePage());
        document.addTitle("Relevé de notes - " + etudiant.getPrenom() + " " + etudiant.getNom());
        document.addAuthor("EduManager");
        document.open();

        enTete(document, etudiant);
        synthese(document, notes);

        if (notes.formations().isEmpty()) {
            Paragraph vide = new Paragraph("Aucune inscription active : aucune note à afficher.", DISCRET);
            vide.setSpacingBefore(18);
            document.add(vide);
        }
        for (FormationNotee f : notes.formations()) {
            formation(document, f);
        }

        Paragraph mention = new Paragraph("Moyenne d'une formation : somme des notes multipliées par leur coefficient, "
                + "divisée par la somme des coefficients des étapes notées. Une formation est validée lorsque toutes "
                + "ses étapes sont notées et que sa moyenne est d'au moins 10 / 20.", DISCRET);
        mention.setSpacingBefore(16);
        document.add(mention);

        document.close();
        return sortie.toByteArray();
    }

    // ---------------------------------------------------------------
    // Blocs
    // ---------------------------------------------------------------

    private static void enTete(Document document, Etudiant e) {
        PdfPTable table = new PdfPTable(new float[] { 3, 2 });
        table.setWidthPercentage(100);

        PdfPCell gauche = sansBordure();
        gauche.addElement(new Paragraph("EduManager", MARQUE));
        Paragraph titre = new Paragraph("Relevé de notes", TITRE);
        titre.setSpacingBefore(2);
        gauche.addElement(titre);
        table.addCell(gauche);

        PdfPCell droite = sansBordure();
        droite.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph edition = new Paragraph("Édité le " + DATE.format(Instant.now()), DISCRET);
        edition.setAlignment(Element.ALIGN_RIGHT);
        droite.addElement(edition);
        table.addCell(droite);
        document.add(table);

        PdfPTable identite = new PdfPTable(new float[] { 1, 1, 1 });
        identite.setWidthPercentage(100);
        identite.setSpacingBefore(14);
        identite.addCell(champ("Étudiant", e.getPrenom() + " " + e.getNom()));
        identite.addCell(champ("Adresse e-mail", e.getEmail()));
        identite.addCell(champ("Niveau", e.getNiveau() == null ? "—" : e.getNiveau().name()));
        document.add(identite);
    }

    private static void synthese(Document document, MesNotes n) {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setSpacingBefore(12);
        table.addCell(chiffre("Moyenne générale", n.moyenneGenerale() == null ? "—" : note(n.moyenneGenerale()) + " / 20"));
        table.addCell(chiffre("Formations validées", String.valueOf(n.formationsValidees())));
        table.addCell(chiffre("Non validées", String.valueOf(n.formationsNonValidees())));
        table.addCell(chiffre("En cours d'évaluation", String.valueOf(n.formationsEnCours())));
        document.add(table);
    }

    private static void formation(Document document, FormationNotee f) {
        String periode = (f.dateDebut() == null ? "" : "Du " + DATE_COURTE.format(f.dateDebut()))
                + (f.dateFin() == null ? "" : " au " + DATE_COURTE.format(f.dateFin()));

        // Titre et détails font partie du tableau (lignes d'en-tête) : ils ne sont jamais
        // séparés de leurs notes par un saut de page.
        PdfPTable table = new PdfPTable(new float[] { 5, 1.6f, 1.6f });
        table.setWidthPercentage(100);
        table.setSpacingBefore(18);
        table.setHeaderRows(3);
        table.setKeepTogether(true);

        PdfPCell titre = sansBordure();
        titre.setPhrase(new Phrase(f.formationTitre(), SECTION));
        titre.setColspan(3);
        titre.setPaddingLeft(0);
        titre.setPaddingBottom(2);
        table.addCell(titre);
        PdfPCell details = sansBordure();
        details.setPhrase(new Phrase(periode + (f.formateur() == null ? "" : "   ·   Formateur : " + f.formateur()), DISCRET));
        details.setColspan(3);
        details.setPaddingLeft(0);
        details.setPaddingBottom(8);
        table.addCell(details);

        table.addCell(entete("Étape d'évaluation", Element.ALIGN_LEFT));
        table.addCell(entete("Coefficient", Element.ALIGN_CENTER));
        table.addCell(entete("Note / 20", Element.ALIGN_CENTER));

        boolean pair = false;
        for (NoteEtape e : f.etapes()) {
            Color fond = pair ? VIOLET_CLAIR : Color.WHITE;
            table.addCell(cellule(e.libelle(), NORMAL, Element.ALIGN_LEFT, fond));
            table.addCell(cellule(String.valueOf(e.coefficient()), NORMAL, Element.ALIGN_CENTER, fond));
            table.addCell(cellule(e.note() == null ? "Non notée" : note(e.note()),
                    e.note() == null ? DISCRET : GRAS, Element.ALIGN_CENTER, fond));
            pair = !pair;
        }

        PdfPCell libelle = cellule("Moyenne de la formation", GRAS, Element.ALIGN_LEFT, VIOLET_CLAIR);
        libelle.setColspan(2);
        table.addCell(libelle);
        table.addCell(cellule(f.moyenne() == null ? "—" : note(f.moyenne()), GRAS, Element.ALIGN_CENTER, VIOLET_CLAIR));

        PdfPCell decision = cellule("Résultat", GRAS, Element.ALIGN_LEFT, Color.WHITE);
        decision.setColspan(2);
        table.addCell(decision);
        table.addCell(resultat(f.resultat()));
        document.add(table);
    }

    // ---------------------------------------------------------------
    // Cellules
    // ---------------------------------------------------------------

    private static PdfPCell sansBordure() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(0);
        return c;
    }

    private static PdfPCell champ(String libelle, String valeur) {
        PdfPCell c = new PdfPCell();
        c.setBorderColor(BORDURE);
        c.setPadding(8);
        c.addElement(new Paragraph(libelle.toUpperCase(Locale.FRENCH), DISCRET));
        c.addElement(new Paragraph(valeur == null ? "—" : valeur, GRAS));
        return c;
    }

    private static PdfPCell chiffre(String libelle, String valeur) {
        PdfPCell c = new PdfPCell();
        c.setBorderColor(BORDURE);
        c.setBackgroundColor(VIOLET_CLAIR);
        c.setPadding(8);
        c.addElement(new Paragraph(valeur, GRANDE_VALEUR));
        c.addElement(new Paragraph(libelle, DISCRET));
        return c;
    }

    private static PdfPCell entete(String texte, int alignement) {
        PdfPCell c = new PdfPCell(new Phrase(texte, ENTETE));
        c.setBackgroundColor(VIOLET);
        c.setBorderColor(VIOLET);
        c.setHorizontalAlignment(alignement);
        c.setPadding(6);
        return c;
    }

    private static PdfPCell cellule(String texte, Font police, int alignement, Color fond) {
        PdfPCell c = new PdfPCell(new Phrase(texte, police));
        c.setBackgroundColor(fond);
        c.setBorderColor(BORDURE);
        c.setHorizontalAlignment(alignement);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        c.setPadding(6);
        return c;
    }

    private static PdfPCell resultat(MesNotes.Resultat r) {
        String texte;
        Color couleur;
        switch (r) {
            case VALIDEE -> { texte = "Validée"; couleur = VERT; }
            case NON_VALIDEE -> { texte = "Non validée"; couleur = ROUGE; }
            case EN_COURS -> { texte = "En cours"; couleur = ORANGE; }
            default -> { texte = "Pas encore notée"; couleur = GRIS; }
        }
        return cellule(texte, new Font(Font.HELVETICA, 10, Font.BOLD, couleur), Element.ALIGN_CENTER, Color.WHITE);
    }

    /** 12.5 -> "12,50" */
    private static String note(double valeur) {
        return String.format(Locale.FRENCH, "%.2f", valeur);
    }

    /** Numéro de page et mention en bas de chaque page. */
    private static final class PiedDePage extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            float y = document.bottom() - 24;
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                    new Phrase(new Chunk("EduManager · document généré automatiquement", DISCRET)),
                    document.left(), y, 0);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase(new Chunk("Page " + writer.getPageNumber(), DISCRET)),
                    document.right(), y, 0);
        }
    }
}
