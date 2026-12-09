package dev.journal.adaptateur.sortie.fichiers;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Projet;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FichiersDepotRapportsTest {

    @TempDir
    Path dossierCentral;

    @Test
    @DisplayName("RG-0010 : le rapport est écrit dans <dossier central>/<nom du répertoire du projet>/<date de fin>.md")
    void ecrit_sous_le_nom_du_repertoire_du_projet() {
        FichiersDepotRapports depot = new FichiersDepotRapports(dossierCentral);
        Projet projet = new Projet(Path.of("D", "dev", "claude", "dev-journal"));

        Path emplacement = depot.ecrire(projet, LocalDate.of(2026, 12, 6), "contenu du rapport");

        Path attendu = dossierCentral.resolve("dev-journal").resolve("2026-12-06.md");
        assertThat(emplacement).isEqualTo(attendu);
        assertThat(attendu).hasContent("contenu du rapport").usingCharset(StandardCharsets.UTF_8);
    }
}
