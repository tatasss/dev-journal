package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InstructionsRepeteesTest {

    private final InstructionsRepetees parDefaut =
            new InstructionsRepetees(InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT, InstructionsRepetees.Seuils.PAR_DEFAUT);

    @Test
    @DisplayName("recadrages-RG-0006 : les mots vides par défaut sont ceux du cadrage technique, comparés après normalisation")
    void mots_vides_par_defaut() {
        assertThat(parDefaut.significatifs("Après le déjeuner, ÇA marche and THE build")).containsExactlyInAnyOrder(
                "dejeuner", "marche", "build");
        assertThat(InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT).hasSize(149).contains("apres", "deja", "ete", "your");
    }

    @Test
    @DisplayName("recadrages-RG-0006 : le nombre de mots d'un prompt (seuil de 200) compte tous les mots, mots vides compris")
    void nombre_de_mots() {
        assertThat(parDefaut.nombreDeMots("lance les tests et montre-moi le résultat, le résultat")).isEqualTo(10);
    }
}
