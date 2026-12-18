package edumanager.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import edumanager.backend.model.Formation.Etape;

/** Moyenne pondérée d'une inscription (BF-52) : seules les étapes notées comptent. */
class MoyennePondereeTest {

    private static final List<Etape> ETAPES = List.of(
            new Etape("TP", "Travaux pratiques", 1, 1),
            new Etape("PROJET", "Projet", 2, 2),
            new Etape("EXAMEN", "Examen final", 3, 3));

    @Test
    void pondereParLesCoefficients() {
        // (12*1 + 15*2 + 9*3) / 6 = 69 / 6 = 11,5
        assertThat(FormationService.moyennePonderee(ETAPES, Map.of("TP", 12.0, "PROJET", 15.0, "EXAMEN", 9.0)))
                .isEqualTo(11.5);
    }

    @Test
    void ignoreLesEtapesNonNotees() {
        // (16*1 + 8*3) / 4 = 10
        assertThat(FormationService.moyennePonderee(ETAPES, Map.of("TP", 16.0, "EXAMEN", 8.0))).isEqualTo(10.0);
    }

    @Test
    void arrondiADeuxDecimales() {
        // (10*1 + 11*2) / 3 = 10,666...
        assertThat(FormationService.moyennePonderee(ETAPES, Map.of("TP", 10.0, "PROJET", 11.0))).isEqualTo(10.67);
    }

    @Test
    void sansNoteIlNYAPasDeMoyenne() {
        assertThat(FormationService.moyennePonderee(ETAPES, Map.of())).isNull();
        assertThat(FormationService.moyennePonderee(ETAPES, Map.of("INCONNUE", 20.0))).isNull();
    }
}
