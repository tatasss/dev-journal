package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** D-0029 : les règles du bilan, sans port ; les sessions examinées sont construites comme le fait ProduireBilan. */
class CalculDuBilanTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Periode PERIODE =
            Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

    private final List<SessionExaminee> sessions = new ArrayList<>();

    private static Instant paris(int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(2026, mois, jour, heure, minute).atZone(PARIS).toInstant();
    }

    private static Echange.Prompt prompt(Instant horodatage) {
        return new Echange.Prompt(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 1), "texte");
    }

    private static Echange.AppelOutil appel(Instant horodatage, String id, String outil, String cible) {
        return new Echange.AppelOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 2), id, outil,
                cible);
    }

    private static Echange.AppelOutil bash(Instant horodatage, String id, String commande) {
        return appel(horodatage, id, "Bash", commande);
    }

    private static Echange.ResultatOutil reussi(Instant horodatage, String idAppel) {
        return new Echange.ResultatOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 3), idAppel,
                new Resultat.Reussi());
    }

    private static Echange.ResultatOutil echec(Instant horodatage, String idAppel) {
        return new Echange.ResultatOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 3), idAppel,
                new Resultat.EchecCommande(1, Optional.empty()));
    }

    private static Projet projet(String chemin) {
        return new Projet(Path.of(chemin));
    }

    /** Une session examinée de ce projet, sans dépôt lu, la racine étant le répertoire du projet. */
    private void session(String id, String projet, Echange... echanges) {
        session(new JournalConformite(new JournalSession(id, Optional.of(Path.of(projet)), List.of(echanges),
                Set.of(), 0)), Optional.empty());
    }

    /** Une session examinée, ses commits de session appariés aux commits du dépôt de son projet. */
    private void session(JournalConformite journal, Optional<List<CommitDuDepot>> depot) {
        Path repertoire = journal.journal().repertoireLancement().orElseThrow();
        List<Action> actions = Actions.de(List.of(journal)).de(journal);
        sessions.add(new SessionExaminee(Optional.of(new Projet(repertoire)),
                new Ecart.SessionCitee(journal.journal().id(), journal.journal().titreAffiche()), actions,
                CommitsDeSession.de(actions, depot), Optional.of(repertoire), journal.journal().lignesIgnorees()));
    }

    private static CalculDuBilan calcul(Map<Controle, Set<Projet>> activations) {
        return calcul(activations, ReglagesDesControles.PAR_DEFAUT);
    }

    private static CalculDuBilan calcul(Map<Controle, Set<Projet>> activations, ReglagesDesControles reglages) {
        return new CalculDuBilan(PERIODE, new Portee(activations, Map.of()), reglages, Bilan.ECARTS_MAX_PAR_DEFAUT);
    }

    private Bilan bilan(CalculDuBilan calcul) {
        return calcul.bilan(sessions, Map.of(), Optional.empty(), 0);
    }

    @Test
    @DisplayName("conformite-RG-0006 (D-0029) : C1 reçoit la racine de la copie de travail de la session examinée")
    void c1_recoit_la_racine() {
        CommitDuDepot commit = new CommitDuDepot("a1b2c3d", "a1b2c3d", paris(12, 10, 10, 3), paris(12, 10, 10, 3),
                "feat: a", false, List.of("src/test/ATest.java", "src/main/A.java"));
        session(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/a")),
                List.of(prompt(paris(12, 10, 10, 0)),
                        appel(paris(12, 10, 10, 1), "toolu_1", "Write", "D:/dev/a/src/test/ATest.java"),
                        reussi(paris(12, 10, 10, 1), "toolu_1"),
                        appel(paris(12, 10, 10, 2), "toolu_2", "Edit", "D:/dev/a/src/main/A.java"),
                        reussi(paris(12, 10, 10, 2), "toolu_2"),
                        bash(paris(12, 10, 10, 3), "toolu_3", "git commit -m x"),
                        reussi(paris(12, 10, 10, 4), "toolu_3")),
                Set.of(), 0)), Optional.of(List.of(commit)));

        Bilan bilan = bilan(calcul(Map.of(Controle.C1, Set.of(projet("D:/dev/a")))));

        assertThat(bilan.occasions(Controle.C1)).extracting(occasion -> occasion.ecart().orElseThrow().forme())
                .containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0001 : une occasion datée hors de la période n'est pas comptée, même dans une session analysée")
    void occasion_hors_periode() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(11, 10, 10, 0), "toolu_1", "git add -A"),
                bash(paris(12, 10, 10, 5), "toolu_2", "git add -A"));

        assertThat(bilan(calcul(Map.of())).occasions(Controle.C5)).hasSize(1);
    }

    @Test
    @DisplayName("conformite-RG-0001 : une occasion compte dans la semaine qui contient sa date ; à l'heure exacte de fin de semaine, dans la suivante")
    void semaine_d_une_occasion() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 2, 10, 0)),
                bash(paris(12, 2, 10, 5), "toolu_1", "git add -A"),
                bash(paris(12, 6, 11, 0), "toolu_2", "git add -A"));

        Bilan bilan = bilan(calcul(Map.of()));

        assertThat(bilan.occasions(Controle.C5, semaine(6))).hasSize(1);
        assertThat(bilan.occasions(Controle.C5, semaine(13))).hasSize(1);
        assertThat(bilan.occasions(Controle.C5, semaine(13)).getFirst().date()).isEqualTo(paris(12, 6, 11, 0));
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart d'une session donne son projet, son identifiant et son titre affiché")
    void ecart_situe_dans_sa_session() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "git add -A"));

        assertThat(bilan(calcul(Map.of())).occasions(Controle.C5)).singleElement().satisfies(occasion -> {
            Ecart ecart = occasion.ecart().orElseThrow();
            assertThat(ecart.projet()).contains(projet("D:/dev/claude/dev-journal"));
            assertThat(ecart.session()).contains(new Ecart.SessionCitee("S1", "S1"));
        });
    }

    @Test
    @DisplayName("conformite-RG-0011 : les occasions de C6 entrent dans le bilan, l'écart situé dans sa session (ajouté en route)")
    void occasions_de_c6() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                appel(paris(12, 10, 10, 2), "toolu_1", "Edit", "docs/a.md"),
                bash(paris(12, 10, 10, 5), "toolu_2", "sed -i 's/a/b/' docs/b.md"));

        Bilan bilan = bilan(calcul(Map.of()));

        assertThat(bilan.occasions(Controle.C6)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT, Verdict.ECART);
        assertThat(bilan.occasions(Controle.C6).getLast().ecart().orElseThrow().session())
                .contains(new Ecart.SessionCitee("S1", "S1"));
    }

    @Test
    @DisplayName("conformite-RG-0007 : les occasions de C2 et les commits sans lancement entrent dans le bilan, là où C2 est activé (ajouté en route)")
    void occasions_de_c2() {
        session("S1", "D:/brouillons", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 1), "toolu_1", "git commit -m x"), reussi(paris(12, 10, 10, 2), "toolu_1"),
                bash(paris(12, 10, 10, 3), "toolu_2", "mvnw test"), echec(paris(12, 10, 10, 4), "toolu_2"),
                bash(paris(12, 10, 10, 5), "toolu_3", "git commit -m y"), reussi(paris(12, 10, 10, 6), "toolu_3"));
        session("S2", "D:/ailleurs", prompt(paris(12, 10, 11, 0)),
                bash(paris(12, 10, 11, 1), "toolu_4", "git commit -m z"), reussi(paris(12, 10, 11, 2), "toolu_4"));

        Bilan bilan = bilan(calcul(Map.of(Controle.C2, Set.of(projet("D:/brouillons")))));

        assertThat(bilan.occasions(Controle.C2)).extracting(Occasion::verdict).containsExactly(Verdict.ECART);
        assertThat(bilan.commitsSansLancement()).isEqualTo(1);
    }

    @Test
    @DisplayName("conformite-RG-0007 : une commande de commit sans lancement n'est pas comptée là où C2 ne s'applique pas (ajouté en revue technique, conformite-TECH-06)")
    void commits_sans_lancement_hors_portee() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 1), "toolu_1", "git commit -m x"), reussi(paris(12, 10, 10, 2), "toolu_1"));

        assertThat(bilan(calcul(Map.of())).commitsSansLancement()).isZero();
    }

    @Test
    @DisplayName("conformite-RG-0009 : la liste de branches réglée de C4 est appliquée (ajouté en route)")
    void branches_c4_reglees() {
        session(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/brouillons")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 5), "toolu_1", "git commit -m x"),
                        reussi(paris(12, 10, 10, 6), "toolu_1")),
                Set.of(), 0), Map.of("toolu_1", DetailAppel.AUCUN.avecBranche(Optional.of("master")))),
                Optional.empty());

        Bilan bilan = bilan(calcul(Map.of(Controle.C4, Set.of(projet("D:/brouillons"))),
                ReglagesDesControles.PAR_DEFAUT.avec(new C4BranchePrincipale(List.of("trunk")))));

        assertThat(bilan.occasions(Controle.C4)).extracting(Occasion::verdict).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0006 : les listes réglées de C1 sont appliquées (ajouté en route)")
    void listes_c1_reglees() {
        CommitDuDepot commit = new CommitDuDepot("a1b2c3d", "a1b2c3d", paris(12, 10, 10, 3), paris(12, 10, 10, 3),
                "feat: a", false, List.of("spec/a.rb", "lib/a.rb"));
        session(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/a")),
                List.of(prompt(paris(12, 10, 10, 0)),
                        appel(paris(12, 10, 10, 1), "toolu_1", "Write", "D:/dev/a/spec/a.rb"),
                        reussi(paris(12, 10, 10, 1), "toolu_1"),
                        appel(paris(12, 10, 10, 2), "toolu_2", "Edit", "D:/dev/a/lib/a.rb"),
                        reussi(paris(12, 10, 10, 2), "toolu_2"),
                        bash(paris(12, 10, 10, 3), "toolu_3", "git commit -m x"),
                        reussi(paris(12, 10, 10, 4), "toolu_3")),
                Set.of(), 0)), Optional.of(List.of(commit)));

        Bilan bilan = bilan(calcul(Map.of(Controle.C1, Set.of(projet("D:/dev/a"))),
                ReglagesDesControles.PAR_DEFAUT.avec(new C1RougeAvantVert(
                        new FichiersClasses(List.of("^spec/"), List.of(".rb")), LancementTests.PAR_DEFAUT,
                        List.of()))));

        assertThat(bilan.occasions(Controle.C1)).extracting(occasion -> occasion.ecart().orElseThrow().forme())
                .containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0004 : les motifs réglés sont appliqués par la production du bilan, à C1 et C2 (ajouté en route)")
    void motifs_de_tests_regles() {
        session("S1", "D:/brouillons", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 1), "toolu_1", "make check"), echec(paris(12, 10, 10, 2), "toolu_1"),
                bash(paris(12, 10, 10, 3), "toolu_2", "git commit -m x"), reussi(paris(12, 10, 10, 4), "toolu_2"));
        LancementTests make = new LancementTests(List.of("\\bmake\\s+check\\b"));

        Bilan bilan = bilan(calcul(Map.of(Controle.C2, Set.of(projet("D:/brouillons"))),
                ReglagesDesControles.PAR_DEFAUT.avec(new C2CommitSurRouge(make))));

        assertThat(bilan.occasions(Controle.C2)).extracting(Occasion::verdict).containsExactly(Verdict.ECART);
        assertThat(bilan.commitsSansLancement()).isZero();
    }

    @Test
    @DisplayName("conformite-RG-0011 : la liste de programmes exemptés réglée de C6 est appliquée (ajouté en route)")
    void programmes_exemptes_c6_regles() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "make docs > build.log"));

        Bilan bilan = bilan(calcul(Map.of(),
                ReglagesDesControles.PAR_DEFAUT.avec(new C6EcritureParScript(List.of("make")))));

        assertThat(bilan.occasions(Controle.C6)).extracting(Occasion::verdict).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0010 : la liste d'arguments réglée de C5 est appliquée (ajouté en route)")
    void arguments_c5_regles() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "git add -A"));

        Bilan bilan = bilan(calcul(Map.of(), ReglagesDesControles.PAR_DEFAUT.avec(new C5GitAddGlobal(List.of("-u")))));

        assertThat(bilan.occasions(Controle.C5)).extracting(Occasion::verdict).containsExactly(Verdict.RESPECT);
    }

    private static final String CLAUDE = "\n\nCo-Authored-By: Claude <noreply@anthropic.com>";

    private static CommitDuDepot commitClaude(String hash, Instant auteur, Instant commit, String titre) {
        return new CommitDuDepot(hash, hash, auteur, commit, titre + CLAUDE, false, List.of());
    }

    @Test
    @DisplayName("conformite-RG-0008 : C3 porte sur les commits du dépôt des projets analysés où il est activé ; un commit dont la date d'auteur est hors de la période n'est pas une occasion, même si sa date de commit y est")
    void occasions_de_c3() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)));
        Map<Projet, List<CommitDuDepot>> depots = Map.of(projet("D:/dev/claude/dev-journal"), List.of(
                commitClaude("a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5), "fix: x"),
                commitClaude("b2", paris(11, 10, 10, 0), paris(12, 10, 10, 0), "docs: y")));

        Bilan bilan = calcul(Map.of(Controle.C3, Set.of(projet("D:/dev/claude/dev-journal"))))
                .bilan(sessions, depots, Optional.empty(), 0);

        assertThat(bilan.occasions(Controle.C3)).singleElement().satisfies(occasion -> {
            assertThat(occasion.verdict()).isEqualTo(Verdict.ECART);
            assertThat(occasion.ecart().orElseThrow().projet()).contains(projet("D:/dev/claude/dev-journal"));
        });
    }

    @Test
    @DisplayName("conformite-RG-0012 : un commit du dépôt n'est lu qu'une fois quand deux projets analysés ont le même dépôt (C3)")
    void meme_depot_deux_projets() {
        session("S1", "D:/dev/a", prompt(paris(12, 10, 10, 0)));
        session("S2", "D:/dev/b", prompt(paris(12, 10, 11, 0)));
        CommitDuDepot commun = commitClaude("a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5), "Ajoute x");

        Bilan bilan = calcul(Map.of(Controle.C3, Set.of(projet("D:/dev/a"), projet("D:/dev/b"))))
                .bilan(sessions, Map.of(projet("D:/dev/a"), List.of(commun), projet("D:/dev/b"), List.of(commun)),
                        Optional.empty(), 0);

        assertThat(bilan.occasions(Controle.C3)).hasSize(1);
    }

    @Test
    @DisplayName("conformite-RG-0008 : les listes de types réglées de C3 sont appliquées (ajouté en route)")
    void types_c3_regles() {
        session("S1", "D:/dev/a", prompt(paris(12, 10, 10, 0)));
        CommitDuDepot perf = commitClaude("a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5), "perf: x");

        Bilan bilan = calcul(Map.of(Controle.C3, Set.of(projet("D:/dev/a"))),
                ReglagesDesControles.PAR_DEFAUT.avec(new C3FormatDuMessage(List.of("perf"), List.of())))
                .bilan(sessions, Map.of(projet("D:/dev/a"), List.of(perf)), Optional.empty(), 0);

        assertThat(bilan.occasions(Controle.C3)).extracting(Occasion::verdict).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0008 : un projet analysé où C3 n'est pas activé n'a aucune occasion de C3 (ajouté en revue technique, conformite-TECH-06)")
    void c3_hors_portee() {
        session("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)));
        session("S2", "D:/dev/emploie", prompt(paris(12, 10, 11, 0)));
        Map<Projet, List<CommitDuDepot>> depots = Map.of(
                projet("D:/dev/claude/dev-journal"),
                List.of(commitClaude("a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5), "docs: x")),
                projet("D:/dev/emploie"),
                List.of(commitClaude("b2", paris(12, 10, 11, 5), paris(12, 10, 11, 5), "Ajoute y")));

        Bilan bilan = calcul(Map.of(Controle.C3, Set.of(projet("D:/dev/claude/dev-journal"))))
                .bilan(sessions, depots, Optional.empty(), 0);

        assertThat(bilan.occasions(Controle.C3)).extracting(Occasion::verdict).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0016 (D-0029) : les lignes ignorées sont la somme de celles des sessions examinées")
    void lignes_ignorees_des_sessions_examinees() {
        session(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/a")),
                List.of(prompt(paris(12, 10, 10, 0))), Set.of(), 2)), Optional.empty());
        session(new JournalConformite(new JournalSession("S2", Optional.of(Path.of("D:/dev/b")),
                List.of(prompt(paris(12, 10, 11, 0))), Set.of(), 3)), Optional.empty());

        assertThat(bilan(calcul(Map.of())).lignesIgnorees()).isEqualTo(5);
    }

    @Test
    @DisplayName("conformite-RG-0005, RG-0008 (D-0029) : les commits du dépôt ne sont demandés que pour un projet où C1, C3 ou C4 s'applique")
    void commits_demandes() {
        CalculDuBilan calcul = calcul(Map.of(Controle.C1, Set.of(projet("D:/dev/a")),
                Controle.C3, Set.of(projet("D:/dev/b")), Controle.C4, Set.of(projet("D:/dev/c")),
                Controle.C2, Set.of(projet("D:/dev/d"))));

        assertThat(List.of("D:/dev/a", "D:/dev/b", "D:/dev/c", "D:/dev/d"))
                .map(chemin -> calcul.demandeLesCommits(Optional.of(projet(chemin))))
                .containsExactly(true, true, true, false);
        assertThat(calcul.demandeLesCommits(Optional.empty())).isFalse();
    }

    @Test
    @DisplayName("conformite-RG-0006 (D-0029) : la racine de la copie de travail n'est demandée que pour un projet où C1 s'applique")
    void racine_demandee() {
        CalculDuBilan calcul = calcul(Map.of(Controle.C1, Set.of(projet("D:/dev/a")),
                Controle.C4, Set.of(projet("D:/dev/b"))));

        assertThat(calcul.demandeLaRacine(Optional.of(projet("D:/dev/a")))).isTrue();
        assertThat(calcul.demandeLaRacine(Optional.of(projet("D:/dev/b")))).isFalse();
    }

    private static Semaine semaine(int jourDeDecembre) {
        return Semaine.seTerminantLe(LocalDate.of(2026, 12, jourDeDecembre), ReglageReset.PAR_DEFAUT, PARIS);
    }
}
