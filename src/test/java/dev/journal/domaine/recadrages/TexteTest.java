package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TexteTest {

    @Test
    @DisplayName("recadrages-RG-0010 : un texte de 1 000 caractères n'est pas tronqué")
    void mille_caracteres() {
        Texte texte = Texte.limite("a".repeat(1000), 1000);

        assertThat(texte.extrait()).isEqualTo("a".repeat(1000));
        assertThat(texte.tronque()).isFalse();
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un texte de 1 001 caractères est tronqué à 1 000, avec sa longueur d'origine")
    void mille_un_caracteres() {
        Texte texte = Texte.limite("a".repeat(1000) + "b", 1000);

        assertThat(texte.extrait()).isEqualTo("a".repeat(1000));
        assertThat(texte.tronque()).isTrue();
        assertThat(texte.longueurOrigine()).isEqualTo(1001);
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un caractère hors du plan de base (émoji) n'est jamais coupé en deux")
    void emoji() {
        String emoji = new String(Character.toChars(0x1F600));
        Texte texte = Texte.limite("a".repeat(999) + emoji + "b", 1000);

        assertThat(texte.extrait()).isEqualTo("a".repeat(999) + emoji);
        assertThat(texte.longueurOrigine()).isEqualTo(1001);
    }
}
