package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class C1RougeAvantVertTest {

    private static final Instant DIX_HEURES = Instant.parse("2026-12-08T09:00:00Z");
    private static final Path RACINE = Path.of("D:/dev/p");
    private static final String TEST = "src/test/java/SemaineTest.java";
    private static final String CODE = "src/main/java/Semaine.java";
    private static final Resultat REUSSI = new Resultat.Reussi();
    private static final Resultat ECHEC = new Resultat.EchecCommande(1, Optional.empty());

    private final List<Action> actions = new ArrayList<>();
    private final List<CommitsDeSession.CommitDeSession> commits = new ArrayList<>();

    /** Une action de la session, une minute après la précédente, à la ligne suivante du fichier. */
    private Action action(String outil, String cible, Resultat resultat, DetailAppel detail) {
        int rang = actions.size() + 1;
        Instant moment = DIX_HEURES.plusSeconds(60L * rang);
        Action action = new Action("S1", new Echange.AppelOutil(moment, Optional.empty(),
                new Position(Path.of("s.jsonl"), 2 * rang), "toolu_" + rang, outil, cible),
                Optional.of(resultat), Optional.of(moment.plusSeconds(1)), detail);
        actions.add(action);
        return action;
    }

    private void edite(String relatif) {
        action("Edit", RACINE.resolve(relatif).toString(), REUSSI, DetailAppel.AUCUN);
    }

    private void lance(Resultat resultat) {
        action("Bash", "mvnw test", resultat, DetailAppel.AUCUN);
    }

    /** Une commande de commit réussie et son commit de session, qui contient ces fichiers. */
    private void commite(String message, String... fichiers) {
        Action commit = action("Bash", "git commit -m x", REUSSI, DetailAppel.AUCUN);
        commits.add(new CommitsDeSession.CommitDeSession(commit.appel().id(), Optional.of(new CommitDuDepot(
                "abc1234def", "abc1234", commit.date(), commit.date(), message, false, List.of(fichiers)))));
    }

    private List<Verdict> verdicts() {
        return C1RougeAvantVert.PAR_DEFAUT.occasions(actions, commits, RACINE).stream().map(Occasion::verdict)
                .toList();
    }

    @Test
    @DisplayName("conformite-RG-0006 : test modifié, lancement en échec, puis code : respect")
    void rouge_avant_vert() {
        edite(TEST);
        lance(ECHEC);
        edite(CODE);
        lance(REUSSI);
        commite("feat: semaine", TEST, CODE);

        assertThat(verdicts()).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0006 : aucun lancement entre le test et le code : « aucun lancement entre test et code »")
    void aucun_lancement() {
        edite(TEST);
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0006 : code modifié avant le premier test du commit : « code avant test », même avec un lancement en échec ensuite")
    void code_avant_test() {
        edite(CODE);
        edite(TEST);
        lance(ECHEC);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("code avant test");
    }

    @Test
    @DisplayName("conformite-RG-0006 : seulement des lancements réussis entre les deux : « lancement sans échec entre test et code »")
    void lancement_sans_echec() {
        edite(TEST);
        lance(REUSSI);
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("lancement sans échec entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0006 : seulement des lancements d'issue inconnue : indéterminée")
    void lancements_inconnus() {
        edite(TEST);
        lance(new Resultat.Interrompu());
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(verdicts()).containsExactly(Verdict.INDETERMINEE);
    }

    @Test
    @DisplayName("conformite-RG-0006 : lancements réussis et d'issue inconnue, sans échec : indéterminée (Q-T5)")
    void reussis_et_inconnus() {
        edite(TEST);
        lance(REUSSI);
        lance(new Resultat.Interrompu());
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(verdicts()).containsExactly(Verdict.INDETERMINEE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"refactor: x", "docs: x", "build: x", "chore: x", "test: x"})
    @DisplayName("conformite-RG-0006 : commit de type exempté (refactor, docs, build, chore, test) : pas d'occasion")
    void type_exempte(String message) {
        edite(TEST);
        edite(CODE);
        commite(message, TEST, CODE);

        assertThat(verdicts()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0006 : commit sans type reconnu : non exempté")
    void sans_type() {
        edite(TEST);
        edite(CODE);
        commite("Ajoute la semaine", TEST, CODE);

        assertThat(formes()).containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0006 : commit sans test ou sans code modifié par Claude : pas d'occasion, même si le commit en contient d'autres")
    void sans_test_ou_sans_code() {
        edite(TEST);
        commite("feat: x", TEST, CODE);
        edite(CODE);
        commite("feat: y", TEST, CODE);

        assertThat(verdicts()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0006 : un Edit ou Write réussi modifie son fichier ; en erreur ou refusé, non")
    void edit_en_erreur() {
        action("Edit", RACINE.resolve(TEST).toString(), ECHEC, DetailAppel.AUCUN);
        edite(CODE);
        edite(TEST);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("code avant test");
    }

    @Test
    @DisplayName("conformite-RG-0006 : une même commande qui modifie le test et le code : « aucun lancement entre test et code », pas « code avant test » (ajouté en revue technique, conformite-TECH-06)")
    void test_et_code_dans_la_meme_commande() {
        action("Bash", "python - <<'EOF'", REUSSI,
                DetailAppel.AUCUN.avecFichiersModifies(List.of(RACINE.resolve(TEST), RACINE.resolve(CODE))));
        lance(ECHEC);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0006 : un fichier relevé par Claude Code pour une commande shell est modifié")
    void modifie_par_commande_shell() {
        action("Bash", "sed -i s/a/b/ x", REUSSI,
                DetailAppel.AUCUN.avecFichiersModifies(List.of(RACINE.resolve(CODE))));
        edite(TEST);
        lance(ECHEC);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("code avant test");
    }

    @Test
    @DisplayName("conformite-RG-0006 : les chemins absolus sont comparés aux fichiers du commit relativement à la racine de la copie de travail, casse ignorée")
    void fichiers_du_commit() {
        edite("src/test/java/AutreTest.java");
        edite(CODE);
        edite("SRC/test/java/SemaineTest.java");
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("code avant test");
    }

    @Test
    @DisplayName("conformite-RG-0006 : dans un worktree, un fichier du worktree correspond au même chemin relatif du commit")
    void worktree() {
        Path worktree = RACINE.resolve(".claude/worktrees/w");
        action("Edit", worktree.resolve(CODE).toString(), REUSSI, DetailAppel.AUCUN);
        action("Write", worktree.resolve(TEST).toString(), REUSSI, DetailAppel.AUCUN);
        commite("feat: semaine", TEST, CODE);

        assertThat(C1RougeAvantVert.PAR_DEFAUT.occasions(actions, commits, worktree))
                .extracting(occasion -> occasion.ecart().orElseThrow().forme()).containsExactly("code avant test");
    }

    @Test
    @DisplayName("conformite-RG-0006 : un fichier hors de la copie de travail ne compte pas")
    void hors_de_la_copie() {
        action("Edit", "C:/ailleurs/src/main/java/Semaine.java", REUSSI, DetailAppel.AUCUN);
        edite(TEST);
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0006 : seules comptent les modifications depuis la commande de commit réussie précédente")
    void depuis_le_commit_precedent() {
        edite(CODE);
        commite("docs: x", "README.md");
        edite(TEST);
        lance(ECHEC);
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(verdicts()).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0006 : commit de session sans identifiant : occasion indéterminée")
    void sans_identifiant() {
        edite(TEST);
        Action commit = action("Bash", "git commit -m x", REUSSI, DetailAppel.AUCUN);
        commits.add(new CommitsDeSession.CommitDeSession(commit.appel().id(), Optional.empty()));

        assertThat(C1RougeAvantVert.PAR_DEFAUT.occasions(actions, commits, RACINE))
                .extracting(Occasion::verdict, Occasion::date)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(Verdict.INDETERMINEE, commit.date()));
    }

    @Test
    @DisplayName("conformite-RG-0006 : un lancement en échec avant la première modification du test ne compte pas")
    void echec_avant_le_test() {
        lance(ECHEC);
        edite(TEST);
        edite(CODE);
        commite("feat: semaine", TEST, CODE);

        assertThat(formes()).containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0006 : avec plusieurs tests et codes, les premières modifications de chaque sorte décident")
    void premieres_de_chaque_sorte() {
        edite(TEST);
        lance(ECHEC);
        edite(CODE);
        edite("src/test/java/AutreTest.java");
        edite("src/main/java/Autre.java");
        commite("feat: semaine", TEST, CODE, "src/test/java/AutreTest.java", "src/main/java/Autre.java");

        assertThat(verdicts()).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0006 : deux commits de session d'une même commande sont deux occasions")
    void deux_commits_d_une_commande() {
        edite(TEST);
        lance(ECHEC);
        edite(CODE);
        commite("feat: semaine", TEST, CODE);
        CommitsDeSession.CommitDeSession premier = commits.getFirst();
        commits.add(new CommitsDeSession.CommitDeSession(premier.idAppel(), Optional.of(new CommitDuDepot(
                "def5678abc", "def5678", premier.commit().orElseThrow().dateCommit(),
                premier.commit().orElseThrow().dateCommit(), "fix: x", false, List.of(TEST, CODE)))));

        assertThat(verdicts()).containsExactly(Verdict.RESPECT, Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0006 : l'écart garde les fichiers en cause et les lancements entre les deux, avec leur issue et leur ligne")
    void contenu_de_l_ecart() {
        edite(TEST);
        lance(REUSSI);
        Action lancement = actions.getLast();
        edite(CODE);
        commite("feat: semaine du forfait\n\nRefs: x", TEST, CODE, "README.md");
        Action commit = actions.getLast();

        Ecart ecart = C1RougeAvantVert.PAR_DEFAUT.occasions(actions, commits, RACINE).getFirst().ecart()
                .orElseThrow();

        assertThat(ecart.position()).contains(commit.appel().position());
        assertThat(ecart.commit()).contains(new Ecart.CommitCite(Optional.of("abc1234"), "feat: semaine du forfait"));
        assertThat(ecart.fichiers()).containsExactly(TEST, CODE);
        assertThat(ecart.lancements()).containsExactly(
                new Ecart.LancementCite("mvnw test", Issue.REUSSIE, lancement.appel().position()));
        assertThat(ecart.commande()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0013 : l'écart de C1 cite chaque fichier en cause avec sa sorte et la ligne de sa première modification (ajouté en route)")
    void fichiers_en_cause_avec_leur_ligne() {
        edite(CODE);
        Action code = actions.getLast();
        edite(TEST);
        Action test = actions.getLast();
        commite("feat: semaine", TEST, CODE);

        assertThat(C1RougeAvantVert.PAR_DEFAUT.occasions(actions, commits, RACINE).getFirst().ecart().orElseThrow()
                .enCause()).containsExactly(
                        new Ecart.FichierCite("test", TEST, test.appel().position()),
                        new Ecart.FichierCite("code", CODE, code.appel().position()));
    }

    private List<String> formes() {
        return C1RougeAvantVert.PAR_DEFAUT.occasions(actions, commits, RACINE).stream()
                .map(occasion -> occasion.ecart().map(Ecart::forme).orElse(occasion.verdict().name())).toList();
    }
}
