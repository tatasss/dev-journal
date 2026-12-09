package dev.journal.adaptateur.sortie.git;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Dépôts git réels, créés par le test dans un dossier temporaire. */
class GitCliHistoriqueTest {

    @TempDir
    Path racine;

    private final GitCliHistorique git = new GitCliHistorique();

    @Test
    @DisplayName("RG-0002 : un répertoire situé dans un dépôt a pour racine la racine du dépôt")
    void racine_d_un_sous_repertoire() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        Path sousRepertoire = Files.createDirectories(depot.resolve("copilot-web").resolve("src"));

        assertThat(git.racineDepot(sousRepertoire)).isEqualTo(Optional.of(depot.toRealPath()));
    }

    @Test
    @DisplayName("RG-0002 : un répertoire hors de tout dépôt n'a pas de racine")
    void repertoire_hors_depot() throws IOException {
        Path horsDepot = Files.createDirectories(racine.resolve("claude"));

        assertThat(git.racineDepot(horsDepot)).isEmpty();
    }

    @Test
    @DisplayName("RG-0002 : un répertoire qui n'existe plus n'a pas de racine, sans erreur")
    void repertoire_disparu() {
        assertThat(git.racineDepot(racine.resolve("supprime"))).isEmpty();
    }

    @Test
    @DisplayName("RG-0002 : si la commande git est introuvable, aucune racine n'est trouvée, sans erreur")
    void git_introuvable() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        GitCliHistorique sansGit = new GitCliHistorique("git-introuvable-dev-journal");

        assertThat(sansGit.racineDepot(depot)).isEmpty();
    }

    private static Path creerDepot(Path dossier) throws IOException, InterruptedException {
        Files.createDirectories(dossier);
        Process init = new ProcessBuilder("git", "init", "--quiet", dossier.toString())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        assertThat(init.waitFor()).as("git init").isZero();
        return dossier;
    }
}
