package dev.journal.persistance.fichiers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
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

    @Test
    @DisplayName("recadrages-RG-0011 : un relevé de même fin et même nombre de semaines remplace l'ancien")
    void remplace_l_ancien() {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);
        depot.ecrire(TREIZE_DECEMBRE, 4, "ancien relevé, plus long que le nouveau");

        Path emplacement = depot.ecrire(TREIZE_DECEMBRE, 4, "nouveau");

        assertThat(emplacement).usingCharset(StandardCharsets.UTF_8).hasContent("nouveau");
    }

    @Test
    @DisplayName("recadrages-RG-0011 : une écriture qui échoue laisse l'ancien relevé intact, sans fichier temporaire")
    void echec_d_ecriture() {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);
        Path ancien = depot.ecrire(TREIZE_DECEMBRE, 4, "ancien relevé");

        // Un demi-caractère (surrogate isolé) ne s'encode pas en UTF-8 : l'écriture échoue.
        assertThatThrownBy(() -> depot.ecrire(TREIZE_DECEMBRE, 4, "nouveau \uD800"))
                .isInstanceOf(UncheckedIOException.class);

        assertThat(ancien).usingCharset(StandardCharsets.UTF_8).hasContent("ancien relevé");
        assertThat(ancien.getParent()).isDirectoryNotContaining("glob:**.tmp");
    }
}
