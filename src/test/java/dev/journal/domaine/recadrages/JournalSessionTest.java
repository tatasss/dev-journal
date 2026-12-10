package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JournalSessionTest {

    @Test
    @DisplayName("recadrages-RG-0010 : sans titre donné, le titre affiché est le titre généré (recadrages-TECH-04)")
    void titre_genere() {
        JournalSession journal = new JournalSession("S1", Optional.empty(), List.of(), Set.of(), 0, Optional.empty(),
                Optional.of("Revue du relevé"));

        assertThat(journal.titreAffiche()).isEqualTo("Revue du relevé");
    }
}
