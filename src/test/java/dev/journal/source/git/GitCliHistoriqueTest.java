package dev.journal.source.git;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.journal.domaine.Commit;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    @DisplayName("RG-0002 : la racine d'un worktree a pour racine celle du dépôt principal")
    void racine_d_un_worktree() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00");
        Path worktree = depot.resolve(".claude").resolve("worktrees").resolve("essai");
        lancerGit(depot, "worktree", "add", "--quiet", "-b", "essai", worktree.toString());

        assertThat(git.racineDepot(worktree)).isEqualTo(Optional.of(depot.toRealPath()));
    }

    @Test
    @DisplayName("RG-0002 : un sous-répertoire d'un worktree a pour racine celle du dépôt principal")
    void sous_repertoire_d_un_worktree() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00");
        Path worktree = depot.resolve(".claude").resolve("worktrees").resolve("essai");
        lancerGit(depot, "worktree", "add", "--quiet", "-b", "essai", worktree.toString());
        Path sousRepertoire = Files.createDirectories(worktree.resolve("src"));

        assertThat(git.racineDepot(sousRepertoire)).isEqualTo(Optional.of(depot.toRealPath()));
    }

    @Test
    @DisplayName("RG-0002 : un worktree placé hors du dossier du dépôt a pour racine celle du dépôt principal")
    void worktree_hors_du_depot() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "init", "2026-12-08T10:00:00+01:00");
        Path worktree = racine.resolve("ailleurs").resolve("essai");
        lancerGit(depot, "worktree", "add", "--quiet", "-b", "essai", worktree.toString());

        assertThat(git.racineDepot(worktree)).isEqualTo(Optional.of(depot.toRealPath()));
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

    @Test
    @DisplayName("RG-0008 : un commit présent seulement sur une branche qui n'est pas la branche active est lu")
    void branche_non_active() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Premier commit", "2026-12-01T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-b", "feature/x");
        commiter(depot, "Commit de la branche", "2026-12-03T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-");

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .extracting(Commit::sujet).containsExactlyInAnyOrder("Premier commit", "Commit de la branche"));
    }

    @Test
    @DisplayName("RG-0008 : un commit présent seulement sur une branche distante est lu")
    void branche_distante() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Premier commit", "2026-12-01T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-b", "temporaire");
        String distant = commiter(depot, "Commit poussé par un collègue", "2026-12-03T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-");
        // Le commit ne reste joignable que par une branche de suivi distante, comme après un fetch.
        lancerGit(depot, "update-ref", "refs/remotes/origin/collegue", distant);
        lancerGit(depot, "branch", "--quiet", "-D", "temporaire");

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .extracting(Commit::sujet).contains("Commit poussé par un collègue"));
    }

    @Test
    @DisplayName("RG-0008 : un commit présent sur plusieurs branches n'est lu qu'une fois")
    void commit_sur_plusieurs_branches() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Ajoute le calcul de semaine", "2026-12-03T10:00:00+01:00");
        lancerGit(depot, "branch", "feature/x");
        lancerGit(depot, "branch", "feature/y");
        lancerGit(depot, "update-ref", "refs/remotes/origin/main", "HEAD");

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .extracting(Commit::sujet).containsExactly("Ajoute le calcul de semaine"));
    }

    @Test
    @DisplayName("RG-0008 : deux commits distincts au même message (cherry-pick) sont lus tous les deux")
    void cherry_pick() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Premier commit", "2026-12-01T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-b", "feature/x");
        String original = commiter(depot, "Corrige le calcul", "2026-12-02T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-");
        lancerGit(depot, Map.of("GIT_COMMITTER_DATE", "2026-12-03T10:00:00+01:00"),
                "cherry-pick", "--allow-empty", "--keep-redundant-commits", original);

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .filteredOn(commit -> commit.sujet().equals("Corrige le calcul"))
                .extracting(Commit::hashCourt).doesNotHaveDuplicates().hasSize(2));
    }

    @Test
    @DisplayName("RG-0008 : un commit de merge est reconnu comme tel, un commit ordinaire non")
    void commit_de_merge() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Premier commit", "2026-12-01T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-b", "docs/ojalgo-presolve-corrige");
        commiter(depot, "Corrige la doc", "2026-12-02T10:00:00+01:00");
        lancerGit(depot, "checkout", "--quiet", "-");
        lancerGit(depot, Map.of("GIT_AUTHOR_DATE", "2026-12-03T10:00:00+01:00",
                        "GIT_COMMITTER_DATE", "2026-12-03T10:00:00+01:00"),
                "merge", "--quiet", "--no-ff", "-m", "Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige",
                "docs/ojalgo-presolve-corrige");

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .extracting(Commit::sujet, Commit::merge).containsExactlyInAnyOrder(
                        tuple("Merge pull request #60 from tatasss/docs/ojalgo-presolve-corrige", true),
                        tuple("Corrige la doc", false),
                        tuple("Premier commit", false)));
    }

    @Test
    @DisplayName("RG-0008 : un commit est lu avec son hash court, sa date d'auteur et la première ligne de son message")
    void champs_d_un_commit() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        String hash = commiter(depot, "Ajoute le calcul de semaine\nsuite de la même phrase\n\nCorps du message.",
                "2026-12-03T10:00:00+01:00", "2026-12-08T09:00:00+01:00");
        String hashCourt = lancerGit(depot, "rev-parse", "--short", hash);

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits).containsExactly(
                new Commit(hashCourt, Instant.parse("2026-12-03T09:00:00Z"), "Ajoute le calcul de semaine", false)));
    }

    @Test
    @DisplayName("RG-0008 : un message accentué est lu correctement")
    void message_accentue() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Corrigé : la fenêtre d'été « à cheval »", "2026-12-03T10:00:00+01:00");

        assertThat(git.commits(depot)).hasValueSatisfying(commits -> assertThat(commits)
                .extracting(Commit::sujet).containsExactly("Corrigé : la fenêtre d'été « à cheval »"));
    }

    @Test
    @DisplayName("RG-0008 : hors dépôt, répertoire disparu ou git introuvable, il n'y a pas de dépôt, sans erreur")
    void pas_de_depot() throws Exception {
        Path horsDepot = Files.createDirectories(racine.resolve("claude"));
        Path depot = creerDepot(racine.resolve("depot"));
        commiter(depot, "Premier commit", "2026-12-01T10:00:00+01:00");

        assertThat(git.commits(horsDepot)).isEmpty();
        assertThat(git.commits(racine.resolve("supprime"))).isEmpty();
        assertThat(new GitCliHistorique("git-introuvable-dev-journal").commits(depot)).isEmpty();
    }

    @Test
    @DisplayName("RG-0008 : un dépôt sans aucun commit donne une liste vide, pas une absence de dépôt")
    void depot_sans_commit() throws Exception {
        Path depot = creerDepot(racine.resolve("depot"));

        assertThat(git.commits(depot)).contains(List.of());
    }

    /** Commit vide d'identité et de dates fixées ; renvoie son hash complet. */
    private static String commiter(Path depot, String message, String dateAuteur) throws Exception {
        return commiter(depot, message, dateAuteur, dateAuteur);
    }

    private static String commiter(Path depot, String message, String dateAuteur, String dateCommit) throws Exception {
        lancerGit(depot, Map.of("GIT_AUTHOR_DATE", dateAuteur, "GIT_COMMITTER_DATE", dateCommit),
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
