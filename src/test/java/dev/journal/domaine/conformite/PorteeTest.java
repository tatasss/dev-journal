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
    private static final Optional<Projet> EMPLOIE = Optional.of(new Projet(Path.of("D:/dev/emploie")));

    @Test
    @DisplayName("conformite-RG-0002 : sans réglage, C5 et C6 s'appliquent à tout projet, C1 à C4 à aucun")
    void sans_reglage() {
        Portee portee = new Portee(Map.of(), Map.of());

        assertThat(Set.of(Controle.values())).filteredOn(controle -> portee.appliquee(controle, DEV_JOURNAL))
                .containsExactlyInAnyOrder(Controle.C5, Controle.C6);
    }

    @Test
    @DisplayName("conformite-RG-0002 : un contrôle C1 à C4 activé pour un projet s'y applique, pas aux autres")
    void active_pour_un_projet() {
        Portee portee = new Portee(Map.of(Controle.C1, Set.of(DEV_JOURNAL.orElseThrow())), Map.of());

        assertThat(portee.appliquee(Controle.C1, DEV_JOURNAL)).isTrue();
        assertThat(portee.appliquee(Controle.C1, EMPLOIE)).isFalse();
        assertThat(portee.appliquee(Controle.C2, DEV_JOURNAL)).isFalse();
    }
}
