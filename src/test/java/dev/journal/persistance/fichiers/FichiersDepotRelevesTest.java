package dev.journal.persistance.fichiers;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FichiersDepotRelevesTest {

    private static final LocalDate TREIZE_DECEMBRE = LocalDate.of(2026, 12, 13);

    @TempDir
    Path rapports;

    @Test
    @DisplayName("recadrages-RG-0011 : le relevé est écrit dans _recadrages/AAAA-MM-JJ-<N>s.md, et son chemin est rendu")
    void ecrit_sous_recadrages() {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);

        Path emplacement = depot.ecrire(TREIZE_DECEMBRE, 4, "contenu du relevé");

        Path attendu = rapports.resolve("_recadrages").resolve("2026-12-13-4s.md");
        assertThat(emplacement).isEqualTo(attendu);
        assertThat(attendu).usingCharset(StandardCharsets.UTF_8).hasContent("contenu du relevé");
    }
}
