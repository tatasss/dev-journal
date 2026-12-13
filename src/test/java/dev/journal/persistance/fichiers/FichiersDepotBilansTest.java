package dev.journal.persistance.fichiers;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.recadrages.port.ReleveExistant;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Le dépôt des relevés de recadrages, avec le sous-dossier des bilans de conformité (D-0028). */
class FichiersDepotBilansTest {

    private static final LocalDate TREIZE_DECEMBRE = LocalDate.of(2026, 12, 13);

    @TempDir
    Path rapports;

    @Test
    @DisplayName("conformite-RG-0014 : avec le sous-dossier _conformite, le bilan est écrit dans _conformite/AAAA-MM-JJ-<N>s.md, chemin rendu")
    void ecrit_sous_conformite() {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports, "_conformite");

        Path emplacement = depot.ecrire(TREIZE_DECEMBRE, 4, "contenu du bilan");

        Path attendu = rapports.resolve("_conformite").resolve("2026-12-13-4s.md");
        assertThat(emplacement).isEqualTo(attendu);
        assertThat(attendu).usingCharset(StandardCharsets.UTF_8).hasContent("contenu du bilan");
    }

    @Test
    @DisplayName("conformite-RG-0014 : les bilans listés et supprimés sont ceux de _conformite, jamais ceux de _recadrages")
    void ne_touche_pas_aux_releves() throws IOException {
        Path releve = Files.createDirectories(rapports.resolve("_recadrages")).resolve("2026-08-30-4s.md");
        Files.writeString(releve, "relevé");
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports, "_conformite");
        depot.ecrire(TREIZE_DECEMBRE, 4, "bilan");

        assertThat(depot.lister()).containsExactly(new ReleveExistant(TREIZE_DECEMBRE, 4));
        depot.supprimer(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));
        assertThat(releve).exists();
    }
}
