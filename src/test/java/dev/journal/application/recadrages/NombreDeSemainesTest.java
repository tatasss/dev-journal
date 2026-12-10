package dev.journal.application.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NombreDeSemainesTest {

    @Test
    @DisplayName("recadrages-RG-0001 : un nombre de semaines « 8 » donne 8 semaines, sans avertissement")
    void nombre_lisible() {
        NombreDeSemaines lu = NombreDeSemaines.lire("8");

        assertThat(lu.valeur()).isEqualTo(8);
        assertThat(lu.avertissement()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0001 : un nombre de semaines absent donne 4 semaines, sans avertissement")
    void nombre_absent() {
        NombreDeSemaines lu = NombreDeSemaines.lire(null);

        assertThat(lu.valeur()).isEqualTo(4);
        assertThat(lu.avertissement()).isEmpty();
    }
}
