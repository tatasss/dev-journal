package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PorteeTest {

    private static final Optional<Projet> DEV_JOURNAL = Optional.of(new Projet(Path.of("D:/dev/claude/dev-journal")));

    @Test
    @DisplayName("conformite-RG-0002 : sans réglage, C5 et C6 s'appliquent à tout projet, C1 à C4 à aucun")
    void sans_reglage() {
        Portee portee = new Portee(Map.of(), Map.of());

        assertThat(Set.of(Controle.values())).filteredOn(controle -> portee.appliquee(controle, DEV_JOURNAL))
                .containsExactlyInAnyOrder(Controle.C5, Controle.C6);
    }
}
