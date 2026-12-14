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
import dev.journal.domaine.conformite.ReglagesDesControles;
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
    @DisplayName("conformite-RG-0001 et RG-0016 : le bilan reçoit sessions et projets analysés, plus ancien prompt et fichiers illisibles ; les lignes ignorées, voir CalculDuBilanTest (ajouté en route, D-0029)")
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

    private static Echange.ResultatOutil reussi(Instant horodatage, String idAppel) {
        return new Echange.ResultatOutil(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 3), idAppel,
                new Resultat.Reussi());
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
    @DisplayName("conformite-RG-0008 (D-0029) : les commits lus dans le dépôt d'un projet où C3 s'applique sont transmis au calcul — ajouté en route")
    void commits_du_depot_transmis_a_c3() {
        depots.add(Path.of("D:/dev/a"));
        journal("S1", "D:/dev/a", prompt(paris(12, 10, 10, 0)));
        CommitDuDepot commit = new CommitDuDepot("a1", "a1", paris(12, 10, 10, 5), paris(12, 10, 10, 5),
                "Ajoute x\n\nCo-Authored-By: Claude <noreply@anthropic.com>", false, List.of());
        ProduireBilan avecC3 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(Controle.C3, List.of(Path.of("D:/dev/a"))), Map.of()),
                historique(Map.of(Path.of("D:/dev/a"), List.of(commit))));

        avecC3.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.occasions(Controle.C3)).hasSize(1);
    }

    @Test
    @DisplayName("conformite-RG-0005, RG-0006 (D-0029) : git n'est interrogé, dépôt ou racine, que là où le calcul le demande — ajouté en route")
    void git_interroge_seulement_si_demande() {
        depots.add(Path.of("D:/dev/a"));
        journal("S1", "D:/dev/a", prompt(paris(12, 10, 10, 0)),
                bash(paris(12, 10, 10, 5), "toolu_1", "git add -A"));
        List<Path> interroges = new ArrayList<>();
        HistoriqueCommits espion = new HistoriqueCommits() {
            @Override
            public Optional<List<CommitDuDepot>> commits(Path depot) {
                interroges.add(depot);
                return Optional.of(List.of());
            }

            @Override
            public Optional<Path> racineCopieDeTravail(Path repertoire) {
                interroges.add(repertoire);
                return Optional.of(repertoire);
            }
        };
        ProduireBilan avecC5 = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                ReglagesConformite.PAR_DEFAUT, espion);

        avecC5.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(interroges).isEmpty();
        assertThat(miseEnForme.recu.occasions(Controle.C5)).hasSize(1);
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
                new ReglagesConformite(Map.of(), Map.of(), 20, new ReglagesDesControles(c1, c2, c3, c4, c5, c6)));

        regle.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.reglages()).isEqualTo(new ReglagesDesControles(c1, c2, c3, c4, c5, c6));
    }

    @Test
    @DisplayName("conformite-RG-0013 : la limite d'écarts réglée est transmise au bilan (ajouté en route)")
    void limite_d_ecarts_transmise_au_bilan() {
        ProduireBilan avecLimite = new ProduireBilan(mercrediSeizeDecembre, ReglageReset.PAR_DEFAUT,
                () -> new LectureConformite(journaux, illisibles), rattachement, miseEnForme, depot, Period.ofMonths(3),
                new ReglagesConformite(Map.of(), Map.of(), 5, ReglagesDesControles.PAR_DEFAUT));

        avecLimite.produire(QUATRE, TREIZE_DECEMBRE);

        assertThat(miseEnForme.recu.ecartsMax()).isEqualTo(5);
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
