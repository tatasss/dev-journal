package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NormalisationTest {

    @Test
    @DisplayName("recadrages-RG-0002 : les majuscules sont ramenées en minuscules, y compris les lettres accentuées")
    void minuscules() {
        assertThat(Normalisation.mots("NON Stop")).containsExactly("non", "stop");
        assertThat(Normalisation.mots("ÉCOUTE")).containsExactly("ecoute");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : les accents sont retirés")
    void sans_accents() {
        assertThat(Normalisation.mots("arrêté")).containsExactly("arrete");
        assertThat(Normalisation.mots("ça")).containsExactly("ca");
    }
}
