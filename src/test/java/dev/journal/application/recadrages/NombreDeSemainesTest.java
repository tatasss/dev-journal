package dev.journal.application.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NombreDeSemainesTest {

    @Test
    @DisplayName("recadrages-RG-0001 : un nombre de semaines « 8 » donne 8 semaines, sans avertissement")
    void nombre_lisible() {
        NombreDeSemaines lu = NombreDeSemaines.lire("8");

        assertThat(lu.valeur()).isEqualTo(8);
        assertThat(lu.avertissement()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0001 : un nombre de semaines « 1 » donne 1 semaine, sans avertissement (recadrages-TECH-04)")
    void une_semaine() {
        NombreDeSemaines lu = NombreDeSemaines.lire("1");

        assertThat(lu.valeur()).isEqualTo(1);
        assertThat(lu.avertissement()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0001 : un nombre de semaines absent donne 4 semaines, sans avertissement")
    void nombre_absent() {
        NombreDeSemaines lu = NombreDeSemaines.lire(null);

        assertThat(lu.valeur()).isEqualTo(4);
        assertThat(lu.avertissement()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"quatre", "0", "-2", "", " "})
    @DisplayName("recadrages-RG-0001 : un nombre de semaines illisible, nul ou négatif donne 4 semaines et un avertissement")
    void nombre_illisible(String valeur) {
        NombreDeSemaines lu = NombreDeSemaines.lire(valeur);

        assertThat(lu.valeur()).isEqualTo(4);
        assertThat(lu.avertissement()).hasValueSatisfying(texte -> assertThat(texte)
                .contains("« " + valeur + " »").contains("4 semaines"));
    }
}
