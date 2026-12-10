package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProgrammeTest {

    @Test
    @DisplayName("recadrages-RG-0014 : le premier mot de la commande est le programme")
    void premier_mot() {
        assertThat(Programme.de("mvnw test -Dtest=X")).isEqualTo("mvnw");
    }
}
