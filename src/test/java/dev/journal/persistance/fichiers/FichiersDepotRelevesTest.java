package dev.journal.persistance.fichiers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.journal.application.recadrages.port.ReleveExistant;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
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

    @Test
    @DisplayName("recadrages-RG-0011 : la liste des relevés ne retient que les fichiers AAAA-MM-JJ-<N>s.md formant une vraie date, N ≥ 1")
    void liste_des_releves() throws IOException {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);
        depot.ecrire(LocalDate.of(2026, 11, 29), 8, "relevé");
        depot.ecrire(LocalDate.of(2026, 8, 30), 4, "relevé");
        Path dossier = rapports.resolve("_recadrages");
        for (String autre : List.of("notes.md", "2026-02-30-4s.md", "2026-12-13-0s.md", "2026-12-13.md",
                "2026-12-13-4s.txt", "2026-12-13-s.md")) {
            Files.writeString(dossier.resolve(autre), "autre chose");
        }

        assertThat(depot.lister()).containsExactly(
                new ReleveExistant(LocalDate.of(2026, 8, 30), 4),
                new ReleveExistant(LocalDate.of(2026, 11, 29), 8));
    }

    @Test
    @DisplayName("recadrages-RG-0011 : un fichier qui n'est pas un relevé est ignoré et jamais supprimé")
    void fichier_etranger_jamais_supprime() throws IOException {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);
        depot.ecrire(LocalDate.of(2026, 8, 30), 4, "relevé");
        Path notes = rapports.resolve("_recadrages").resolve("notes.md");
        Files.writeString(notes, "à garder");

        for (ReleveExistant releve : depot.lister()) {
            depot.supprimer(releve);
        }

        assertThat(notes).exists();
        assertThat(depot.lister()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0011 : un relevé supprimé disparaît, et la suppression est signalée")
    void suppression() {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);
        Path ancien = depot.ecrire(LocalDate.of(2026, 8, 30), 4, "ancien");

        assertThat(depot.supprimer(new ReleveExistant(LocalDate.of(2026, 8, 30), 4))).isTrue();
        assertThat(ancien).doesNotExist();
    }

    @Test
    @DisplayName("recadrages-RG-0011 : la suppression rend false quand un autre programme l'empêche, et le relevé reste")
    void suppression_empechee() throws IOException {
        FichiersDepotReleves depot = new FichiersDepotReleves(rapports);
        Path ancien = depot.ecrire(LocalDate.of(2026, 8, 30), 4, "ancien");

        // FileInputStream ouvre sans partage de suppression sous Windows, comme un éditeur qui garde le fichier.
        try (var ouvert = new FileInputStream(ancien.toFile())) {
            assertThat(ouvert).isNotNull();
            assertThat(depot.supprimer(new ReleveExistant(LocalDate.of(2026, 8, 30), 4))).isFalse();
        }
        assertThat(ancien).exists();
    }
}
