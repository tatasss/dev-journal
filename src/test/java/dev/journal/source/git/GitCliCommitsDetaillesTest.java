package dev.journal.source.git;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** recadrages-RG-0008 : commits détaillés (D-0025), sur des dépôts git réels créés dans un dossier temporaire. */
class GitCliCommitsDetaillesTest {

    @TempDir
    Path racine;

    private final GitCliHistorique git = new GitCliHistorique();

    @Test
    @DisplayName("recadrages-RG-0008 : chaque commit porte son hash complet et son message complet, en plus de ce qu'il portait déjà")
    void hash_et_message_complets() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        String message = "feat: cache des sessions\n\nCorps du message.\n\nCo-Authored-By: Claude <noreply@anthropic.com>";
        String hash = commiter(depot, message, "2026-12-03T10:00:00+01:00");
        String hashCourt = lancerGit(depot, "rev-parse", "--short", hash);

        assertThat(git.commitsDetailles(depot)).hasValueSatisfying(commits -> assertThat(commits).containsExactly(
                new CommitDetaille(new Commit(hashCourt, Instant.parse("2026-12-03T09:00:00Z"),
                        "feat: cache des sessions", false), hash, message)));
    }

    @Test
    @DisplayName("recadrages-RG-0008 : un git revert réel donne un message qui contient la mention d'annulation du commit annulé")
    void git_revert_reel() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        Files.writeString(depot.resolve("cache.txt"), "cache\n");
        lancerGit(depot, "add", "cache.txt");
        String annule = commiter(depot, "feat: cache des sessions", "2026-12-03T10:00:00+01:00");
        lancerGit(depot, Map.of("GIT_AUTHOR_DATE", "2026-12-08T10:00:00+01:00",
                "GIT_COMMITTER_DATE", "2026-12-08T10:00:00+01:00"), "revert", "--no-edit", annule);

        assertThat(git.commitsDetailles(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .filteredOn(commit -> commit.commit().sujet().startsWith("Revert"))
                .singleElement().extracting(CommitDetaille::message).asString()
                .contains("This reverts commit " + annule + "."));
    }

    /** Commit vide d'identité et de dates fixées ; renvoie son hash complet. */
    private static String commiter(Path depot, String message, String dateAuteur) throws Exception {
        lancerGit(depot, Map.of("GIT_AUTHOR_DATE", dateAuteur, "GIT_COMMITTER_DATE", dateAuteur),
                "commit", "--quiet", "--allow-empty", "-m", message);
        return lancerGit(depot, "rev-parse", "HEAD");
    }

    private static String lancerGit(Path depot, String... arguments) throws Exception {
        return lancerGit(depot, Map.of(), arguments);
    }

    /** Lance git dans le dépôt, sans dépendre de la configuration de la machine ; renvoie sa sortie. */
    private static String lancerGit(Path depot, Map<String, String> environnement, String... arguments)
            throws Exception {
        List<String> commande = new ArrayList<>(List.of("git", "-C", depot.toString(),
                "-c", "user.name=Testeur", "-c", "user.email=testeur@example.invalid",
                "-c", "commit.gpgsign=false", "-c", "i18n.commitEncoding=UTF-8"));
        commande.addAll(List.of(arguments));
        ProcessBuilder constructeur = new ProcessBuilder(commande).redirectErrorStream(true);
        constructeur.environment().putAll(environnement);
        Process processus = constructeur.start();
        String sortie = new String(processus.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        assertThat(processus.waitFor()).as("git %s : %s", String.join(" ", arguments), sortie).isZero();
        return sortie;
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
