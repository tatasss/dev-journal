package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MasquageTest {

    @Test
    @DisplayName("recadrages-RG-0015 : la valeur après password=, password: ou password est masquée")
    void apres_password() {
        assertThat(Masquage.masquer("password=azerty123").texte()).isEqualTo("password=[secret masqué]");
        assertThat(Masquage.masquer("password: azerty123 ok").texte()).isEqualTo("password: [secret masqué] ok");
        assertThat(Masquage.masquer("le password azerty123").texte()).isEqualTo("le password [secret masqué]");
    }
}
