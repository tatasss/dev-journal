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

    @Test
    @DisplayName("recadrages-RG-0015 : la troncature ne coupe jamais l'intérieur d'un « [secret masqué] »")
    void masque_jamais_coupe() {
        String texte = "a".repeat(985) + " password=azerty fin";

        Citation citation = Citation.de(texte, 1000);

        assertThat(citation.extrait()).isEqualTo("a".repeat(985) + " password=");
        assertThat(citation.tronque()).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0015 : un « [secret masqué] » en tête du texte, coupé par la limite, n'est pas cité (recadrages-TECH-04)")
    void masque_en_tete_coupe() {
        Citation citation = Citation.de("sk-" + "b".repeat(30) + " fin", 5);

        assertThat(citation.extrait()).isEmpty();
        assertThat(citation.tronque()).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0015 : un « [secret masqué] » qui finit pile à la limite est gardé entier (recadrages-TECH-04)")
    void masque_pile_a_la_limite() {
        Citation citation = Citation.de("a sk-0000aaaa1111bbbb b", 17);

        assertThat(citation.extrait()).isEqualTo("a [secret masqué]");
        assertThat(citation.tronque()).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0015 : la longueur d'origine signalée est celle du texte de la session")
    void longueur_d_origine() {
        String texte = "a".repeat(1000) + " password=azerty";

        assertThat(Citation.de(texte, 1000).longueurOrigine()).isEqualTo(1016);
    }
}
