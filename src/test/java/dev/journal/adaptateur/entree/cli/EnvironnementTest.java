package dev.journal.adaptateur.entree.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EnvironnementTest {

    private static final Path ACCUEIL = Path.of("C:\\Users\\testeur");

    @Test
    @DisplayName("RG-0010 (D-0016) : DEV_JOURNAL_DOSSIER définie, le dossier central y est placé")
    void dossier_central_par_variable() {
        Environnement environnement =
                Environnement.machine(Map.of("DEV_JOURNAL_DOSSIER", "E:\\journal"), ACCUEIL);

        assertThat(environnement.dossierCentral()).isEqualTo(Path.of("E:\\journal"));
    }
}
