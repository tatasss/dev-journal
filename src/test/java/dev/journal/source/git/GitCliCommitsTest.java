package dev.journal.source.git;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.conformite.CommitDuDepot;
import java.io.IOException;
import java.io.UncheckedIOException;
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

/** Dépôts temporaires réels, commits synthétiques (D-0009). */
class GitCliCommitsTest {

    @TempDir
    Path dossier;

    private final GitCliCommits git = new GitCliCommits();

    @Test
    @DisplayName("conformite-RG-0005 : chaque commit donne hash complet et court, date d'auteur, date de commit, message complet, merge ou non")
    void champs_d_un_commit() throws Exception {
        Path depot = creerDepot(dossier.resolve("depot"));
        String hash = commiter(depot, "feat: semaine\n\nCorps.\n\nRefs: conformite-RG-0005",
                "2026-12-08T10:00:00+01:00", "2026-12-09T11:30:00+01:00");

        List<CommitDuDepot> commits = git.commits(depot).orElseThrow();

        assertThat(commits).singleElement().satisfies(commit -> {
            assertThat(commit.hash()).isEqualTo(hash);
            assertThat(hash).startsWith(commit.hashCourt());
            assertThat(commit.dateAuteur()).isEqualTo(Instant.parse("2026-12-08T09:00:00Z"));
            assertThat(commit.dateCommit()).isEqualTo(Instant.parse("2026-12-09T10:30:00Z"));
            assertThat(commit.message()).isEqualTo("feat: semaine\n\nCorps.\n\nRefs: conformite-RG-0005");
            assertThat(commit.merge()).isFalse();
        });
    }

    @Test
    @DisplayName("conformite-RG-0006 : les fichiers d'un commit sont ses chemins relatifs à la racine du dépôt ; un merge n'en a pas")
    void fichiers_d_un_commit() throws Exception {
        Path depot = creerDepot(dossier.resolve("depot"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00", "2026-12-08T10:00:00+01:00");
        lancerGit(depot, Map.of(), "checkout", "--quiet", "-b", "essai");
        Files.createDirectories(depot.resolve("src/main/java"));
        Files.writeString(depot.resolve("src/main/java/Semaine.java"), "class Semaine {}");
        Files.writeString(depot.resolve("README.md"), "lisez-moi");
        lancerGit(depot, Map.of(), "add", "src/main/java/Semaine.java", "README.md");
        commiter(depot, "feat: semaine", "2026-12-08T11:00:00+01:00", "2026-12-08T11:00:00+01:00");
        lancerGit(depot, Map.of(), "checkout", "--quiet", "-");
        commiter(depot, "docs: autre", "2026-12-08T12:00:00+01:00", "2026-12-08T12:00:00+01:00");
        lancerGit(depot, Map.of("GIT_AUTHOR_DATE", "2026-12-08T13:00:00+01:00",
                "GIT_COMMITTER_DATE", "2026-12-08T13:00:00+01:00"), "merge", "--quiet", "--no-ff", "-m", "Merge", "essai");

        List<CommitDuDepot> commits = git.commits(depot).orElseThrow();

        assertThat(commits).filteredOn(commit -> commit.message().equals("feat: semaine"))
                .flatExtracting(CommitDuDepot::fichiers)
                .containsExactlyInAnyOrder("src/main/java/Semaine.java", "README.md");
        assertThat(commits).filteredOn(CommitDuDepot::merge).hasSize(1).flatExtracting(CommitDuDepot::fichiers)
                .isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0005 : les commits de toutes les branches sont lus, chacun une fois ; message multiligne accentué lu entier en UTF-8")
    void toutes_branches_et_utf8() throws Exception {
        Path depot = creerDepot(dossier.resolve("depot"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00", "2026-12-08T10:00:00+01:00");
        lancerGit(depot, Map.of(), "checkout", "--quiet", "-b", "essai");
        commiter(depot, "feat: créer la journée\n\nÉté, déjà.", "2026-12-08T11:00:00+01:00",
                "2026-12-08T11:00:00+01:00");
        lancerGit(depot, Map.of(), "checkout", "--quiet", "-");

        assertThat(git.commits(depot).orElseThrow()).extracting(CommitDuDepot::message)
                .containsExactlyInAnyOrder("init", "feat: créer la journée\n\nÉté, déjà.");
    }

    @Test
    @DisplayName("conformite-RG-0005 : un répertoire qui n'est pas un dépôt donne un résultat vide, sans erreur")
    void pas_un_depot() throws IOException {
        assertThat(git.commits(Files.createDirectories(dossier.resolve("vide")))).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0006 : la racine de la copie de travail d'un worktree est le worktree lui-même")
    void racine_de_la_copie_de_travail() throws Exception {
        Path depot = creerDepot(dossier.resolve("depot"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00", "2026-12-08T10:00:00+01:00");
        Path worktree = dossier.resolve("depot").resolve(".claude").resolve("worktrees").resolve("essai");
        lancerGit(depot, Map.of(), "worktree", "add", "--quiet", "-b", "essai", worktree.toString());
        Files.createDirectories(worktree.resolve("src"));

        assertThat(git.racineCopieDeTravail(worktree.resolve("src")).map(GitCliCommitsTest::reel))
                .contains(worktree.toRealPath());
        assertThat(git.racineCopieDeTravail(depot).map(GitCliCommitsTest::reel)).contains(depot.toRealPath());
    }

    @Test
    @DisplayName("conformite-RG-0006 : la racine de la copie de travail garde la forme du répertoire donné (nom court 8.3 compris), pour être comparée aux chemins de la session")
    void racine_dans_la_forme_du_repertoire() throws Exception {
        Path depot = creerDepot(dossier.resolve("depot-au-nom-long"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00", "2026-12-08T10:00:00+01:00");
        Path src = Files.createDirectories(depot.resolve("src").resolve("main"));
        Path srcCourt = nomCourt(src);

        assertThat(git.racineCopieDeTravail(srcCourt)).hasValueSatisfying(racine -> {
            assertThat(srcCourt.startsWith(racine)).as(srcCourt + " sous " + racine).isTrue();
            assertThat(reel(racine)).isEqualTo(reel(depot));
        });
    }

    /** Le nom court 8.3 d'un chemin Windows ({@code %~sI}) ; le chemin lui-même si le volume n'en a pas. */
    private static Path nomCourt(Path chemin) throws Exception {
        Process cmd = new ProcessBuilder("cmd", "/c", "for %I in (\"" + chemin + "\") do @echo %~sI")
                .redirectErrorStream(true).start();
        String sortie = new String(cmd.getInputStream().readAllBytes()).strip();
        cmd.waitFor();
        return Path.of(sortie);
    }

    private static Path reel(Path chemin) {
        try {
            return chemin.toRealPath();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Commit vide d'identité et de dates fixées ; renvoie son hash complet. */
    private static String commiter(Path depot, String message, String dateAuteur, String dateCommit) throws Exception {
        lancerGit(depot, Map.of("GIT_AUTHOR_DATE", dateAuteur, "GIT_COMMITTER_DATE", dateCommit),
                "commit", "--quiet", "--allow-empty", "-m", message);
        return lancerGit(depot, Map.of(), "rev-parse", "HEAD");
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

    private static Path creerDepot(Path repertoire) throws IOException, InterruptedException {
        Files.createDirectories(repertoire);
        Process init = new ProcessBuilder("git", "init", "--quiet", repertoire.toString())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        assertThat(init.waitFor()).as("git init").isZero();
        return repertoire;
    }
}
