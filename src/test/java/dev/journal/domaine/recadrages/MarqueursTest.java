package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarqueursTest {

    private final Marqueurs marqueurs = new Marqueurs(List.of("non", "pas ça", "annule", "je t'ai dit"));

    @Test
    @DisplayName("recadrages-RG-0002 : un marqueur d'un mot est trouvé n'importe où dans le prompt")
    void un_mot_n_importe_ou() {
        assertThat(marqueurs.trouves("Non, reprends")).containsExactly("non");
        assertThat(marqueurs.trouves("reprends, non")).containsExactly("non");
        assertThat(marqueurs.trouves("ce test, non, il passe")).containsExactly("non");
    }
}
