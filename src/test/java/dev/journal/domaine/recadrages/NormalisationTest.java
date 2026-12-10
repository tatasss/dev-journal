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

    @Test
    @DisplayName("recadrages-RG-0002 : l'apostrophe, le trait d'union et la ponctuation séparent les mots ; les chiffres en font partie")
    void separateurs() {
        assertThat(Normalisation.mots("je t'ai dit")).containsExactly("je", "t", "ai", "dit");
        assertThat(Normalisation.mots("pourquoi as-tu,  non ! (stop)\nreviens"))
                .containsExactly("pourquoi", "as", "tu", "non", "stop", "reviens");
        assertThat(Normalisation.mots("lance test2")).containsExactly("lance", "test2");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : un texte vide ou fait seulement de ponctuation ne donne aucun mot")
    void aucun_mot() {
        assertThat(Normalisation.mots("")).isEmpty();
        assertThat(Normalisation.mots(" ?! … ")).isEmpty();
    }
}
