package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CitationTest {

    @Test
    @DisplayName("recadrages-RG-0015 : le masquage s'applique avant la troncature : un secret coupé par la limite n'apparaît pas à moitié")
    void masquage_avant_troncature() {
        String texte = "a".repeat(980) + " sk-" + "b".repeat(30);

        Citation citation = Citation.de(texte, 1000);

        assertThat(citation.extrait()).isEqualTo("a".repeat(980) + " [secret masqué]");
        assertThat(citation.tronque()).isFalse();
    }
}
