package dev.journal.application.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.RattachementProjet;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.LectureSessions;
import dev.journal.application.conformite.port.HistoriqueCommits;
import dev.journal.application.conformite.port.LectureConformite;
import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.application.recadrages.NombreDeSemaines;
import dev.journal.application.recadrages.port.DepotReleves;
import dev.journal.application.recadrages.port.ReleveExistant;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.C1RougeAvantVert;
import dev.journal.domaine.conformite.C2CommitSurRouge;
import dev.journal.domaine.conformite.C3FormatDuMessage;
import dev.journal.domaine.conformite.FichiersClasses;
import dev.journal.domaine.conformite.LancementTests;
import dev.journal.domaine.conformite.C4BranchePrincipale;
import dev.journal.domaine.conformite.CommitDuDepot;
import dev.journal.domaine.conformite.C5GitAddGlobal;
import dev.journal.domaine.conformite.C6EcritureParScript;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Ecart;
import dev.journal.domaine.conformite.JournalConformite;
import dev.journal.domaine.conformite.DetailAppel;
import dev.journal.domaine.conformite.Occasion;
import dev.journal.domaine.conformite.ReglagesDesControles;
import dev.journal.domaine.conformite.Verdict;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProduireBilanTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final LocalDate TREIZE_DECEMBRE = LocalDate.of(2026, 12, 13);
    private static final NombreDeSemaines QUATRE = NombreDeSemaines.lire(null);

    private final Clock mercrediSeizeDecembre =
            Clock.fixed(LocalDateTime.of(2026, 12, 16, 15, 0).atZone(PARIS).toInstant(), PARIS);
    private final List<JournalConformite> journaux = new ArrayList<>();
    private final List<Path> depots = new ArrayList<>();
    private int illisibles;
    private final MiseEnFormeEnMemoire miseEnForme = new MiseEnFormeEnMemoire();
    private final DepotEnMemoire depot = new DepotEnMemoire();
    private final RattachementProjet rattachement =
            new RattachementProjet(() -> new LectureSessions(List.of(), 0), new DepotsEnMemoire(depots));
    private final ProduireBilan produireBilan = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
            () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
            ReglagesConformite.PAR_DEFAUT);

    private static Instant paris(int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(2026, mois, jour, heure, minute).atZone(PARIS).toInstant();
    }

    private static Echange.Prompt prompt(Instant horodatage) {
        return new Echange.Prompt(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 1), "texte");
    }

    private static Echange.AppelOutil bash(Instant horodatage, String id, String commande) {
        return new Echange.AppelOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 2), id, "Bash",
                commande);
    }

    private void journal(String id, String repertoire, Echange... echanges) {
        journaux.add(new JournalConformite(
                new JournalSession(id, Optional.of(Path.of(repertoire)), List.of(echanges), Set.of(), 0)));
    }

    @Test
    @DisplayName("conformite-RG-0001 : une occasion datée hors de la période n'est pas comptée, même dans une session analysée")
    void occasion_hors_periode() {
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(11, 10, 10, 0), "toolu_1", "git add -A"),
                bash(paris(12, 10, 10, 5), "toolu_2", "git add -A"));

        produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C5)).hasSize(1);
    }

    @Test
    @DisplayName("conformite-RG-0001 : une occasion compte dans la semaine qui contient sa date ; à l'heure exacte de fin de semaine, dans la suivante")
    void semaine_d_une_occasion() {
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 2, 10, 0)),
                bash(paris(12, 2, 10, 5), "toolu_1", "git add -A"),
                bash(paris(12, 6, 11, 0), "toolu_2", "git add -A"));

        produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C5, semaine(6))).hasSize(1);
        assertThat(miseEnForme.recu.occasions(Controle.C5, semaine(13))).hasSize(1);
        assertThat(miseEnForme.recu.occasions(Controle.C5, semaine(13)).getFirst().date())
                .isEqualTo(paris(12, 6, 11, 0));
    }

    @Test
    @DisplayName("conformite-RG-0001 : sans semaine désignée, la période se termine par la dernière semaine complète")
    void derniere_semaine_complete() {
        produireBilan.produire(QUATRE);

        assertThat(miseEnForme.recu.periode().fin().toLocalDate()).isEqualTo(TREIZE_DECEMBRE);
        assertThat(depot.lister()).extracting(ReleveExistant::dateFin).containsExactly(TREIZE_DECEMBRE);
    }

    @Test
    @DisplayName("conformite-RG-0014 : sans semaine désignée, le résultat rend le fichier du bilan produit (ajouté en revue technique, conformite-TECH-06)")
    void fichier_rendu_sans_semaine_designee() {
        assertThat(produireBilan.produire(QUATRE).fichier()).isEqualTo(Path.of("2026-12-13-4s.md"));
    }

    @Test
    @DisplayName("conformite-RG-0007 : une commande de commit sans lancement n'est pas comptée là où C2 ne s'applique pas (ajouté en revue technique, conformite-TECH-06)")
    void commits_sans_lancement_hors_portee() {
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 1), "toolu_1", "git commit -m x"), reussi(paris(12, 10, 10, 2), "toolu_1"));

        produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.commitsSansLancement()).isZero();
    }

    @Test
    @DisplayName("conformite-RG-0008 : un projet analysé où C3 n'est pas activé n'a aucune occasion de C3 (ajouté en revue technique, conformite-TECH-06)")
    void c3_hors_portee() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        depots.add(Path.of("D:/dev/emploie"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)));
        journal("S2", "D:/dev/emploie", prompt(paris(12, 10, 11, 0)));
        String claude = "\n\nCo-Authored-By: Claude <noreply@anthropic.com>";
        Map<Path, List<CommitDuDepot>> commits = Map.of(
                Path.of("D:/dev/claude/dev-journal"), List.of(new CommitDuDepot("a1", "a1", paris(12, 10, 10, 5),
                        paris(12, 10, 10, 5), "docs: x" + claude, false, List.of())),
                Path.of("D:/dev/emploie"), List.of(new CommitDuDepot("b2", "b2", paris(12, 10, 11, 5),
                        paris(12, 10, 11, 5), "Ajoute y" + claude, false, List.of())));
        ProduireBilan avecC3 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C3, List.of(Path.of("D:/dev/claude/dev-journal"))), Map.of()),
                historique(commits));

        avecC3.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C3)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0001 : une date désignée qui n'est pas une fin de semaine est ramenée à la fin de sa semaine")
    void date_ramenee_a_la_fin_de_sa_semaine() {
        produireBilan.produire(QUATRE, LocalDate.of(2026, 12, 9));

        assertThat(miseEnForme.recu.periode().fin().toLocalDate()).isEqualTo(TREIZE_DECEMBRE);
    }

    @Test
    @DisplayName("conformite-RG-0014 : un bilan dont la fin est strictement antérieure à aujourd'hui moins la durée est supprimé ; égal à la limite, il est gardé")
    void conservation() {
        depot.bilans.add(new ReleveExistant(LocalDate.of(2026, 9, 13), 4));
        depot.bilans.add(new ReleveExistant(LocalDate.of(2026, 9, 16), 4));

        BilanProduit produit = produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(depot.lister()).containsExactly(new ReleveExistant(LocalDate.of(2026, 9, 16), 4),
                new ReleveExistant(TREIZE_DECEMBRE, 4));
        assertThat(produit.supprimes()).isEqualTo(1);
    }

    @Test
    @DisplayName("conformite-RG-0014 : le bilan qui vient d'être produit n'est jamais supprimé ; le résultat compte les bilans non supprimés")
    void bilan_produit_garde_et_non_supprimes() {
        depot.bilans.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));
        depot.verrouilles.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));

        BilanProduit produit = produireBilan.produire(QUATRE, LocalDate.of(2026, 8, 30));

        assertThat(depot.lister()).containsExactly(new ReleveExistant(LocalDate.of(2026, 8, 30), 4));
        assertThat(produit.supprimes()).isZero();
        assertThat(produit.nonSupprimes()).isZero();
    }

    @Test
    @DisplayName("conformite-RG-0014 : le résultat rend le nombre de bilans supprimés et non supprimés")
    void supprimes_et_non_supprimes() {
        depot.bilans.add(new ReleveExistant(LocalDate.of(2026, 8, 23), 4));
        depot.bilans.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 8));
        depot.verrouilles.add(new ReleveExistant(LocalDate.of(2026, 8, 30), 8));

        BilanProduit produit = produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(produit.supprimes()).isEqualTo(1);
        assertThat(produit.nonSupprimes()).isEqualTo(1);
    }

    @Test
    @DisplayName("conformite-RG-0001 et RG-0016 : le bilan reçoit sessions et projets analysés, plus ancien prompt, lignes ignorées des sessions analysées et fichiers illisibles (ajouté en route)")
    void chiffres_du_mode_d_emploi() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/claude/dev-journal")),
                List.of(prompt(paris(11, 2, 9, 30)), prompt(paris(12, 10, 10, 0))), Set.of(), 2)));
        journaux.add(new JournalConformite(new JournalSession("S2", Optional.of(Path.of("D:/dev/emploie")),
                List.of(prompt(paris(10, 1, 10, 0))), Set.of(), 5)));
        illisibles = 1;

        produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        Bilan bilan = miseEnForme.recu;
        assertThat(bilan.sessionsAnalysees()).isEqualTo(1);
        assertThat(bilan.projetsAnalyses()).isEqualTo(1);
        assertThat(bilan.plusAncienPrompt()).contains(paris(11, 2, 9, 30));
        assertThat(bilan.lignesIgnorees()).isEqualTo(2);
        assertThat(bilan.fichiersIllisibles()).isEqualTo(1);
    }

    @Test
    @DisplayName("conformite-RG-0002 : un projet désigné dans les réglages par un sous-répertoire ou un worktree est ramené à sa racine")
    void projet_regle_ramene_a_sa_racine() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "git add -A"));
        ProduireBilan avecExclusion = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(), Map.of(Controle.C5, List.of(Path.of("D:/dev/claude/dev-journal/src")))));

        avecExclusion.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C5)).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0005 : les commandes de commit d'une session sont appariées aux commits du dépôt de son projet ; l'écart de C4 cite son commit de session (ajouté en route)")
    void commit_de_session_cite_par_c4() {
        depots.add(Path.of("D:/dev/a"));
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/a")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 5), "toolu_1", "git commit -m x"),
                        reussi(paris(12, 10, 10, 6), "toolu_1")),
                Set.of(), 0), Map.of("toolu_1", DetailAppel.AUCUN.avecBranche(Optional.of("master")))));
        CommitDuDepot commit = new CommitDuDepot("a1b2c3d4", "a1b2c3d", paris(12, 10, 10, 5), paris(12, 10, 10, 5),
                "feat: a", false, List.of());
        ProduireBilan avecC4 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C4, List.of(Path.of("D:/dev/a"))), Map.of()),
                historique(Map.of(Path.of("D:/dev/a"), List.of(commit))));

        avecC4.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C4)).extracting(occasion -> occasion.ecart().orElseThrow()
                .commit()).containsExactly(Optional.of(new Ecart.CommitCite(Optional.of("a1b2c3d"), "feat: a")));
    }

    @Test
    @DisplayName("conformite-RG-0009 : une commande de commit réussie sans commit de session (projet sans dépôt) est une occasion de C4, là où C4 est activé")
    void occasions_de_c4_sans_depot() {
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/brouillons")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 5), "toolu_1", "git commit -m x"),
                        new Echange.ResultatOutil(paris(12, 10, 10, 6), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 3), "toolu_1", new Resultat.Reussi())),
                Set.of(), 0), Map.of("toolu_1", DetailAppel.AUCUN.avecBranche(Optional.of("master")))));
        ProduireBilan avecC4 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C4, List.of(Path.of("D:/brouillons"))), Map.of()));

        avecC4.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C4)).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0016 : un projet sans dépôt git n'a aucune occasion de C3 et aucun commit de session")
    void projet_sans_depot() {
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/brouillons")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 5), "toolu_1", "git commit -m x"),
                        reussi(paris(12, 10, 10, 6), "toolu_1")),
                Set.of(), 0), Map.of("toolu_1", DetailAppel.AUCUN.avecBranche(Optional.of("master")))));
        List<Path> brouillons = List.of(Path.of("D:/brouillons"));
        ProduireBilan sansDepot = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C1, brouillons, Controle.C3, brouillons, Controle.C4,
                        brouillons), Map.of()),
                historique(Map.of()));

        sansDepot.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C3)).isEmpty();
        assertThat(miseEnForme.recu.occasions(Controle.C1)).isEmpty();
        assertThat(miseEnForme.recu.occasions(Controle.C4)).singleElement()
                .satisfies(occasion -> assertThat(occasion.ecart().orElseThrow().commit()).isEmpty());
    }

    @Test
    @DisplayName("conformite-RG-0007 : les occasions de C2 et les commits sans lancement entrent dans le bilan, là où C2 est activé (ajouté en route)")
    void occasions_de_c2() {
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/brouillons")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 1), "toolu_1", "git commit -m x"),
                        reussi(paris(12, 10, 10, 2), "toolu_1"),
                        bash(paris(12, 10, 10, 3), "toolu_2", "mvnw test"),
                        new Echange.ResultatOutil(paris(12, 10, 10, 4), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 3), "toolu_2",
                                new Resultat.EchecCommande(1, Optional.empty())),
                        bash(paris(12, 10, 10, 5), "toolu_3", "git commit -m y"),
                        reussi(paris(12, 10, 10, 6), "toolu_3")),
                Set.of(), 0)));
        journaux.add(new JournalConformite(new JournalSession("S2", Optional.of(Path.of("D:/ailleurs")),
                List.of(prompt(paris(12, 10, 11, 0)), bash(paris(12, 10, 11, 1), "toolu_4", "git commit -m z"),
                        reussi(paris(12, 10, 11, 2), "toolu_4")),
                Set.of(), 0)));
        ProduireBilan avecC2 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C2, List.of(Path.of("D:/brouillons"))), Map.of()));

        avecC2.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C2)).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART);
        assertThat(miseEnForme.recu.commitsSansLancement()).isEqualTo(1);
    }

    private static Echange.ResultatOutil reussi(Instant horodatage, String idAppel) {
        return new Echange.ResultatOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 3), idAppel,
                new Resultat.Reussi());
    }

    @Test
    @DisplayName("conformite-RG-0008 : C3 porte sur les commits du dépôt des projets analysés où il est activé ; un commit dont la date d'auteur est hors de la période n'est pas une occasion, même si sa date de commit y est")
    void occasions_de_c3() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)));
        String claude = "\n\nCo-Authored-By: Claude <noreply@anthropic.com>";
        Map<Path, List<CommitDuDepot>> commits = Map.of(Path.of("D:/dev/claude/dev-journal"), List.of(
                new CommitDuDepot("a1", "a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5), "fix: x" + claude, false,
                        List.of()),
                new CommitDuDepot("b2", "b2", paris(11, 10, 10, 0), paris(12, 10, 10, 0), "docs: y" + claude, false,
                        List.of())));
        ProduireBilan avecC3 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C3, List.of(Path.of("D:/dev/claude/dev-journal"))), Map.of()),
                historique(commits));

        avecC3.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C3)).singleElement().satisfies(occasion -> {
            assertThat(occasion.verdict()).isEqualTo(Verdict.ECART);
            assertThat(occasion.ecart().orElseThrow().projet())
                    .contains(new Projet(Path.of("D:/dev/claude/dev-journal")));
        });
    }

    @Test
    @DisplayName("conformite-RG-0008 : les listes de types réglées de C3 sont appliquées (ajouté en route)")
    void types_c3_regles() {
        depots.add(Path.of("D:/dev/a"));
        journal("S1", "D:/dev/a", prompt(paris(12, 10, 10, 0)));
        CommitDuDepot perf = new CommitDuDepot("a1", "a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5),
                "perf: x\n\nCo-Authored-By: Claude <noreply@anthropic.com>", false, List.of());
        ProduireBilan avecPerf = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C3, List.of(Path.of("D:/dev/a"))), Map.of(), 20,
                        C5GitAddGlobal.PAR_DEFAUT, C6EcritureParScript.PAR_DEFAUT, C4BranchePrincipale.PAR_DEFAUT,
                        new C3FormatDuMessage(List.of("perf"), List.of())),
                historique(Map.of(Path.of("D:/dev/a"), List.of(perf))));

        avecPerf.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C3)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0012 : un commit du dépôt n'est lu qu'une fois quand deux projets analysés ont le même dépôt (C3)")
    void meme_depot_deux_projets() {
        depots.add(Path.of("D:/dev/a"));
        depots.add(Path.of("D:/dev/b"));
        journal("S1", "D:/dev/a", prompt(paris(12, 10, 10, 0)));
        journal("S2", "D:/dev/b", prompt(paris(12, 10, 11, 0)));
        CommitDuDepot commun = new CommitDuDepot("a1", "a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5),
                "Ajoute x\n\nCo-Authored-By: Claude <noreply@anthropic.com>", false, List.of());
        ProduireBilan avecC3 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C3, List.of(Path.of("D:/dev/a"), Path.of("D:/dev/b"))),
                        Map.of()),
                historique(Map.of(Path.of("D:/dev/a"), List.of(commun), Path.of("D:/dev/b"), List.of(commun))));

        avecC3.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C3)).hasSize(1);
    }

    @Test
    @DisplayName("conformite-RG-0006 : C1 porte sur les commits de session des sessions où il est activé, avec la racine de leur copie de travail ; l'écart est situé dans sa session (ajouté en route)")
    void occasions_de_c1() {
        depots.add(Path.of("D:/dev/a"));
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/a")),
                List.of(prompt(paris(12, 10, 10, 0)),
                        new Echange.AppelOutil(paris(12, 10, 10, 1), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 2), "toolu_1", "Write", "D:/dev/a/src/test/ATest.java"),
                        reussi(paris(12, 10, 10, 1), "toolu_1"),
                        new Echange.AppelOutil(paris(12, 10, 10, 2), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 4), "toolu_2", "Edit", "D:/dev/a/src/main/A.java"),
                        reussi(paris(12, 10, 10, 2), "toolu_2"),
                        bash(paris(12, 10, 10, 3), "toolu_3", "git commit -m x"),
                        reussi(paris(12, 10, 10, 4), "toolu_3")),
                Set.of(), 0)));
        CommitDuDepot commit = new CommitDuDepot("a1b2c3d", "a1b2c3d", paris(12, 10, 10, 3), paris(12, 10, 10, 3),
                "feat: a", false, List.of("src/test/ATest.java", "src/main/A.java"));
        ProduireBilan avecC1 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C1, List.of(Path.of("D:/dev/a"))), Map.of()),
                historique(Map.of(Path.of("D:/dev/a"), List.of(commit))));

        avecC1.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C1)).singleElement().satisfies(occasion -> {
            assertThat(occasion.ecart().orElseThrow().forme()).isEqualTo("aucun lancement entre test et code");
            assertThat(occasion.ecart().orElseThrow().session()).map(Ecart.SessionCitee::id).contains("S1");
        });
    }

    @Test
    @DisplayName("conformite-RG-0006 : les listes réglées de C1 sont appliquées (ajouté en route)")
    void listes_c1_reglees() {
        depots.add(Path.of("D:/dev/a"));
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/dev/a")),
                List.of(prompt(paris(12, 10, 10, 0)),
                        new Echange.AppelOutil(paris(12, 10, 10, 1), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 2), "toolu_1", "Write", "D:/dev/a/spec/a.rb"),
                        reussi(paris(12, 10, 10, 1), "toolu_1"),
                        new Echange.AppelOutil(paris(12, 10, 10, 2), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 4), "toolu_2", "Edit", "D:/dev/a/lib/a.rb"),
                        reussi(paris(12, 10, 10, 2), "toolu_2"),
                        bash(paris(12, 10, 10, 3), "toolu_3", "git commit -m x"),
                        reussi(paris(12, 10, 10, 4), "toolu_3")),
                Set.of(), 0)));
        CommitDuDepot commit = new CommitDuDepot("a1b2c3d", "a1b2c3d", paris(12, 10, 10, 3), paris(12, 10, 10, 3),
                "feat: a", false, List.of("spec/a.rb", "lib/a.rb"));
        ProduireBilan avecC1 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C1, List.of(Path.of("D:/dev/a"))), Map.of(), 20,
                        C5GitAddGlobal.PAR_DEFAUT, C6EcritureParScript.PAR_DEFAUT, C4BranchePrincipale.PAR_DEFAUT,
                        C3FormatDuMessage.PAR_DEFAUT, new C1RougeAvantVert(
                                new FichiersClasses(List.of("^spec/"), List.of(".rb")), LancementTests.PAR_DEFAUT,
                                List.of())),
                historique(Map.of(Path.of("D:/dev/a"), List.of(commit))));

        avecC1.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C1)).extracting(occasion -> occasion.ecart().orElseThrow()
                .forme()).containsExactly("aucun lancement entre test et code");
    }

    @Test
    @DisplayName("conformite-RG-0004 : les motifs réglés sont appliqués par la production du bilan, à C1 et C2 (ajouté en route)")
    void motifs_de_tests_regles() {
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/brouillons")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 1), "toolu_1", "make check"),
                        new Echange.ResultatOutil(paris(12, 10, 10, 2), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 3), "toolu_1",
                                new Resultat.EchecCommande(1, Optional.empty())),
                        bash(paris(12, 10, 10, 3), "toolu_2", "git commit -m x"),
                        reussi(paris(12, 10, 10, 4), "toolu_2")),
                Set.of(), 0)));
        LancementTests make = new LancementTests(List.of("\\bmake\\s+check\\b"));
        ProduireBilan avecMake = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C2, List.of(Path.of("D:/brouillons"))), Map.of(), 20,
                        C5GitAddGlobal.PAR_DEFAUT, C6EcritureParScript.PAR_DEFAUT, C4BranchePrincipale.PAR_DEFAUT,
                        C3FormatDuMessage.PAR_DEFAUT, C1RougeAvantVert.PAR_DEFAUT, new C2CommitSurRouge(make)));

        avecMake.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C2)).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART);
        assertThat(miseEnForme.recu.commitsSansLancement()).isZero();
    }

    private static HistoriqueCommits historique(Map<Path, List<CommitDuDepot>> commits) {
        return new HistoriqueCommits() {
            @Override
            public Optional<List<CommitDuDepot>> commits(Path depot) {
                return Optional.ofNullable(commits.get(depot));
            }

            @Override
            public Optional<Path> racineCopieDeTravail(Path repertoire) {
                return Optional.of(repertoire);
            }
        };
    }

    @Test
    @DisplayName("conformite-RG-0009 : la liste de branches réglée de C4 est appliquée (ajouté en route)")
    void branches_c4_reglees() {
        journaux.add(new JournalConformite(new JournalSession("S1", Optional.of(Path.of("D:/brouillons")),
                List.of(prompt(paris(12, 10, 10, 0)), bash(paris(12, 10, 10, 5), "toolu_1", "git commit -m x"),
                        new Echange.ResultatOutil(paris(12, 10, 10, 6), Optional.empty(),
                                new Position(Path.of("s.jsonl"), 3), "toolu_1", new Resultat.Reussi())),
                Set.of(), 0), Map.of("toolu_1", DetailAppel.AUCUN.avecBranche(Optional.of("master")))));
        ProduireBilan avecTrunk = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C4, List.of(Path.of("D:/brouillons"))), Map.of(), 20,
                        C5GitAddGlobal.PAR_DEFAUT, C6EcritureParScript.PAR_DEFAUT,
                        new C4BranchePrincipale(List.of("trunk"))));

        avecTrunk.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C4)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0014 : le bilan reçoit la portée réglée, pour le mode d'emploi (ajouté en route)")
    void portee_transmise_au_bilan() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        ProduireBilan avecActivation = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C1, List.of(Path.of("D:/dev/claude/dev-journal"))), Map.of()));

        avecActivation.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.portee().activations())
                .isEqualTo(Map.of(Controle.C1, Set.of(new Projet(Path.of("D:/dev/claude/dev-journal")))));
    }

    @Test
    @DisplayName("conformite-RG-0014 : le bilan reçoit les réglages des contrôles, pour le mode d'emploi (ajouté en route)")
    void reglages_transmis_au_bilan() {
        C1RougeAvantVert c1 = new C1RougeAvantVert(FichiersClasses.PAR_DEFAUT, LancementTests.PAR_DEFAUT, List.of());
        C2CommitSurRouge c2 = new C2CommitSurRouge(new LancementTests(List.of("rspec")));
        C3FormatDuMessage c3 = new C3FormatDuMessage(List.of("feat"), List.of());
        C4BranchePrincipale c4 = new C4BranchePrincipale(List.of("trunk"));
        C5GitAddGlobal c5 = new C5GitAddGlobal(List.of("-u"));
        C6EcritureParScript c6 = new C6EcritureParScript(List.of("cargo"));
        ProduireBilan regle = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(), Map.of(), 20, c5, c6, c4, c3, c1, c2));

        regle.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.reglages()).isEqualTo(new ReglagesDesControles(c1, c2, c3, c4, c5, c6));
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart d'une session donne son projet, son identifiant et son titre affiché")
    void ecart_situe_dans_sa_session() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "git add -A"));

        produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C5)).singleElement().satisfies(occasion -> {
            Ecart ecart = occasion.ecart().orElseThrow();
            assertThat(ecart.projet()).contains(new Projet(Path.of("D:/dev/claude/dev-journal")));
            assertThat(ecart.session()).contains(new Ecart.SessionCitee("S1", "S1"));
        });
    }

    @Test
    @DisplayName("conformite-RG-0011 : les occasions de C6 entrent dans le bilan, l'écart situé dans sa session (ajouté en route)")
    void occasions_de_c6() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                new Echange.AppelOutil(paris(12, 10, 10, 2), Optional.empty(), new Position(Path.of("s.jsonl"), 3),
                        "toolu_1", "Edit", "docs/a.md"),
                bash(paris(12, 10, 10, 5), "toolu_2", "sed -i 's/a/b/' docs/b.md"));

        produireBilan.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C6)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT, Verdict.ECART);
        assertThat(miseEnForme.recu.occasions(Controle.C6).getLast().ecart().orElseThrow().session())
                .contains(new Ecart.SessionCitee("S1", "S1"));
    }

    @Test
    @DisplayName("conformite-RG-0011 : la liste de programmes exemptés réglée de C6 est appliquée (ajouté en route)")
    void programmes_exemptes_c6_regles() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "make docs > build.log"));
        ProduireBilan avecExemptes = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(), Map.of(), 20, C5GitAddGlobal.PAR_DEFAUT,
                        new C6EcritureParScript(List.of("make"))));

        avecExemptes.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C6)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0010 : la liste d'arguments réglée de C5 est appliquée (ajouté en route)")
    void arguments_c5_regles() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "git add -A"));
        ProduireBilan avecArguments = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(), Map.of(), 20, new C5GitAddGlobal(List.of("-u"))));

        avecArguments.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C5)).extracting(Occasion::verdict)
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0013 : la limite d'écarts réglée est transmise au bilan (ajouté en route)")
    void limite_d_ecarts_transmise_au_bilan() {
        ProduireBilan avecLimite = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(), Map.of(), 5));

        avecLimite.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.ecartsMax()).isEqualTo(5);
    }

    private static Semaine semaine(int jourDeDecembre) {
        return Semaine.seTerminantLe(LocalDate.of(2026, 12, jourDeDecembre), ReglageReset.PAR_DEFAUT, PARIS);
    }

    private record DepotsEnMemoire(List<Path> racines) implements HistoriqueGit {
        @Override
        public Optional<Path> racineDepot(Path repertoire) {
            return racines.stream().filter(repertoire::startsWith).findFirst();
        }

        @Override
        public Optional<List<Commit>> commits(Path depot) {
            return Optional.of(List.of());
        }
    }

    private static final class MiseEnFormeEnMemoire implements MiseEnFormeBilan {
        private Bilan recu;

        @Override
        public String mettreEnForme(Bilan bilan) {
            recu = bilan;
            return "bilan";
        }
    }

    private static final class DepotEnMemoire implements DepotReleves {
        private final List<ReleveExistant> bilans = new ArrayList<>();
        private final List<ReleveExistant> verrouilles = new ArrayList<>();

        @Override
        public Path ecrire(LocalDate dateFin, int semaines, String contenu) {
            ReleveExistant ecrit = new ReleveExistant(dateFin, semaines);
            if (!bilans.contains(ecrit)) {
                bilans.add(ecrit);
            }
            return Path.of(dateFin + "-" + semaines + "s.md");
        }

        @Override
        public List<ReleveExistant> lister() {
            return List.copyOf(bilans);
        }

        @Override
        public boolean supprimer(ReleveExistant bilan) {
            return !verrouilles.contains(bilan) && bilans.remove(bilan);
        }
    }
}
