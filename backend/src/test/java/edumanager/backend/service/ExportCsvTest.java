package edumanager.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/** Tests unitaires de l'export CSV (sans Spring ni base de données). */
class ExportCsvTest {

    @Test
    void protegeContreLInjectionDeFormules() {
        assertThat(ExportCsv.cellule("=HYPERLINK(\"http://x\")")).startsWith("\"'=");
        assertThat(ExportCsv.cellule("+33 6 12")).isEqualTo("'+33 6 12");
        assertThat(ExportCsv.cellule("-1")).isEqualTo("'-1");
        assertThat(ExportCsv.cellule("@SOMME(A1)")).isEqualTo("'@SOMME(A1)");
        assertThat(ExportCsv.cellule("Lina")).isEqualTo("Lina");
    }

    @Test
    void entoureDeGuillemetsLesCellulesSpeciales() {
        assertThat(ExportCsv.cellule("Dupont; Martin")).isEqualTo("\"Dupont; Martin\"");
        assertThat(ExportCsv.cellule("Il dit \"bonjour\"")).isEqualTo("\"Il dit \"\"bonjour\"\"\"");
        assertThat(ExportCsv.cellule("ligne 1\nligne 2")).isEqualTo("\"ligne 1\nligne 2\"");
        assertThat(ExportCsv.cellule(null)).isEmpty();
    }

    @Test
    void formateLesNombresEtLesDatesALaFrancaise() {
        assertThat(ExportCsv.nombre(12.5)).isEqualTo("12,5");
        assertThat(ExportCsv.nombre(14.0)).isEqualTo("14");
        assertThat(ExportCsv.nombre(null)).isEmpty();
        // 23 h UTC le 31/12 = déjà le 1er janvier à Paris
        assertThat(ExportCsv.date(Instant.parse("2026-12-31T23:30:00Z"))).isEqualTo("01/01/2027");
        assertThat(ExportCsv.date(null)).isEmpty();
    }

    @Test
    void produitUnFichierAvecBomEtPointVirgule() {
        byte[] octets = new ExportCsv("Nom", "Prénom").ligne("Martin", "Léa").ligne("Ait; Ali", null).octets();
        String texte = new String(octets, StandardCharsets.UTF_8);
        assertThat(texte).startsWith("\uFEFFNom;Prénom\r\n");
        assertThat(texte).contains("Martin;Léa\r\n").contains("\"Ait; Ali\";\r\n");
    }
}
