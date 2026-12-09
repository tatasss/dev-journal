package dev.journal.application;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.DepotRapports;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.AppelModele;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Cout;
import dev.journal.domaine.CoutDeLaSemaine;
import dev.journal.domaine.Projet;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.Session;
import dev.journal.domaine.SessionDeLaSemaine;
import dev.journal.domaine.Tokens;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProduireRapportTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Projet PROJET = new Projet(Path.of("projets", "dev-journal"));
    private static final Period TROIS_MOIS = Period.ofMonths(3);

    private final Clock mercrediNeufDecembre =
            Clock.fixed(LocalDateTime.of(2026, 12, 9, 15, 0).atZone(PARIS).toInstant(), PARIS);
    private final MiseEnFormeEnMemoire miseEnForme = new MiseEnFormeEnMemoire();
    private final DepotEnMemoire depot = new DepotEnMemoire();
    private final List<Path> depotsGit = new ArrayList<>();
    private final List<Commit> commits = new ArrayList<>();
    private final GitEnMemoire git = new GitEnMemoire();
    private final List<Session> sessions = new ArrayList<>();
    private final RattachementProjet rattachement = new RattachementProjet(() -> new LectureSessions(sessions, 0), git);
    private final ProduireRapport produireRapport =
            new ProduireRapport(mercrediNeufDecembre, ReglageReset.PAR_DEFAUT, rattachement, git, miseEnForme, depot,
                    TROIS_MOIS);

    @Test
    @DisplayName("RG-0001 : sans semaine demandée, le rapport porte sur la dernière semaine complète selon l'horloge")
    void sans_semaine_demandee_derniere_semaine_complete() {
        produireRapport.produire(PROJET);

        assertThat(miseEnForme.recu.semaine())
                .isEqualTo(Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS));
    }

    @Test
    @DisplayName("RG-0001 : la semaine demandée par sa date de fin est celle du rapport, quelle que soit l'horloge")
    void semaine_demandee() {
        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 13));

        assertThat(miseEnForme.recu.semaine())
                .isEqualTo(Semaine.seTerminantLe(LocalDate.of(2026, 12, 13), ReglageReset.PAR_DEFAUT, PARIS));
    }

    @Test
    @DisplayName("RG-0002 : le rapport d'un projet désigné par un sous-répertoire de dépôt porte sur la racine du dépôt")
    void rapport_sur_la_racine_du_depot() {
        Path satisfactory = Path.of("D:\\dev\\claude\\satisfactory-copilot");
        depotsGit.add(satisfactory);

        produireRapport.produire(new Projet(satisfactory.resolve("copilot-web")));

        assertThat(miseEnForme.recu.projet()).isEqualTo(new Projet(satisfactory));
        assertThat(depot.projet).isEqualTo(new Projet(satisfactory));
    }

    @Test
    @DisplayName("RG-0003 : le rapport contient les sessions du projet qui ont un prompt dans la semaine, pas les autres")
    void sessions_de_la_semaine() {
        sessions.add(session("dans-la-semaine", PROJET, LocalDateTime.of(2026, 12, 3, 10, 0)));
        sessions.add(session("semaine-precedente", PROJET, LocalDateTime.of(2026, 11, 26, 10, 0)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions())
                .containsExactly(new SessionDeLaSemaine("dans-la-semaine", 1, false));
    }

    @Test
    @DisplayName("RG-0003 : le rapport ne contient pas les sessions d'un autre projet")
    void sessions_d_un_autre_projet() {
        sessions.add(session("ici", PROJET, LocalDateTime.of(2026, 12, 3, 10, 0)));
        sessions.add(session("ailleurs", new Projet(Path.of("projets", "autre")), LocalDateTime.of(2026, 12, 3, 11, 0)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::id).containsExactly("ici");
    }

    @Test
    @DisplayName("RG-0003 : les sessions sont triées par leur premier prompt de la semaine")
    void sessions_triees_par_premier_prompt() {
        sessions.add(session("jeudi", PROJET, LocalDateTime.of(2026, 12, 3, 10, 0)));
        sessions.add(session("a-cheval-mardi", PROJET,
                LocalDateTime.of(2026, 11, 20, 10, 0), LocalDateTime.of(2026, 12, 1, 9, 0)));
        sessions.add(session("lundi", PROJET, LocalDateTime.of(2026, 11, 30, 18, 0)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::id)
                .containsExactly("lundi", "a-cheval-mardi", "jeudi");
    }

    @Test
    @DisplayName("RG-0010 : pour une semaine demandée, l'emplacement rendu est celui du dépôt")
    void emplacement_rendu_pour_une_semaine_demandee() {
        Path emplacement = produireRapport.produire(PROJET, LocalDate.of(2026, 12, 13)).fichier();

        assertThat(emplacement).isEqualTo(depot.emplacement);
    }

    @Test
    @DisplayName("RG-0001 (Q7) : une date demandée qui n'est pas le jour du reset désigne la semaine qui la contient")
    void date_demandee_hors_jour_du_reset() {
        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 9));

        assertThat(miseEnForme.recu.semaine())
                .isEqualTo(Semaine.seTerminantLe(LocalDate.of(2026, 12, 13), ReglageReset.PAR_DEFAUT, PARIS));
    }

    @Test
    @DisplayName("RG-0001 : avec un reset réglé le lundi à 09:00, le rapport par défaut porte sur la dernière semaine du lundi 09:00 au lundi 09:00")
    void reglage_du_reset_utilise() {
        ReglageReset lundiNeufHeures = new ReglageReset(DayOfWeek.MONDAY, LocalTime.of(9, 0));
        ProduireRapport avecReglage =
                new ProduireRapport(mercrediNeufDecembre, lundiNeufHeures, rattachement, git, miseEnForme, depot,
                        TROIS_MOIS);

        avecReglage.produire(PROJET);

        assertThat(miseEnForme.recu.semaine())
                .isEqualTo(Semaine.seTerminantLe(LocalDate.of(2026, 12, 7), lundiNeufHeures, PARIS));
    }

    @Test
    @DisplayName("RG-0010 : le rapport mis en forme est confié au dépôt avec le projet et la date de fin, et son emplacement est rendu")
    void le_rapport_est_confie_au_depot() {
        Path emplacement = produireRapport.produire(PROJET).fichier();

        assertThat(depot.projet).isEqualTo(PROJET);
        assertThat(depot.dateFin).isEqualTo(LocalDate.of(2026, 12, 6));
        assertThat(depot.contenu).isEqualTo("contenu mis en forme");
        assertThat(emplacement).isEqualTo(depot.emplacement);
    }

    @Test
    @DisplayName("RG-0005 : chaque session du rapport porte ses tokens limités à la semaine")
    void tokens_de_la_semaine() {
        Instant dimancheAvantReset = LocalDateTime.of(2026, 12, 6, 10, 30).atZone(PARIS).toInstant();
        Instant dimancheApresReset = LocalDateTime.of(2026, 12, 6, 14, 30).atZone(PARIS).toInstant();
        sessions.add(new Session("a-cheval", Optional.of(PROJET.chemin()),
                List.of(new PromptHumain(LocalDateTime.of(2026, 12, 6, 10, 0).atZone(PARIS).toInstant())),
                List.of(new AppelModele(dimancheAvantReset, new Tokens(1, 10_000, 2, 3)),
                        new AppelModele(dimancheApresReset, new Tokens(1, 4_000, 2, 3)))));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::tokens)
                .containsExactly(new Tokens(1, 10_000, 2, 3));
    }

    @Test
    @DisplayName("RG-0006 : chaque session du rapport porte son coût, et le rapport le total de la semaine")
    void couts_de_la_semaine() {
        PromptHumain jeudi = new PromptHumain(LocalDateTime.of(2026, 12, 3, 10, 0).atZone(PARIS).toInstant());
        sessions.add(new Session("avec-cout", Optional.of(PROJET.chemin()), List.of(jeudi), List.of(),
                Optional.of(new BigDecimal("1.63"))));
        sessions.add(new Session("sans-cout", Optional.of(PROJET.chemin()), List.of(jeudi)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::cout)
                .containsExactly(new Cout.Connu(new BigDecimal("1.63")), new Cout.NonDisponible());
        assertThat(miseEnForme.recu.cout())
                .isEqualTo(new CoutDeLaSemaine(Optional.of(new BigDecimal("1.63")), 1, 2));
    }

    @Test
    @DisplayName("RG-0009 : chaque session du rapport porte ses lignes ignorées ; celles des sessions hors rapport "
            + "ne comptent pas")
    void lignes_ignorees_des_sessions() {
        PromptHumain jeudi = new PromptHumain(LocalDateTime.of(2026, 12, 3, 10, 0).atZone(PARIS).toInstant());
        PromptHumain semainePassee = new PromptHumain(LocalDateTime.of(2026, 11, 26, 10, 0).atZone(PARIS).toInstant());
        sessions.add(avecLignesIgnorees("ici", PROJET, jeudi, 2));
        sessions.add(avecLignesIgnorees("ailleurs", new Projet(Path.of("projets", "autre")), jeudi, 5));
        sessions.add(avecLignesIgnorees("avant", PROJET, semainePassee, 7));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::lignesIgnorees).containsExactly(2);
        assertThat(miseEnForme.recu.lignesIgnorees()).isEqualTo(2);
    }

    @Test
    @DisplayName("RG-0009 : le rapport transmet à la mise en forme le nombre de fichiers de session illisibles")
    void fichiers_illisibles_transmis() {
        RattachementProjet avecIllisibles = new RattachementProjet(() -> new LectureSessions(sessions, 2), git);

        new ProduireRapport(mercrediNeufDecembre, ReglageReset.PAR_DEFAUT, avecIllisibles, git, miseEnForme, depot,
                TROIS_MOIS).produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.fichiersIllisibles()).isEqualTo(2);
    }

    private static Session avecLignesIgnorees(String id, Projet projet, PromptHumain prompt, int lignesIgnorees) {
        return new Session(id, Optional.of(projet.chemin()), List.of(prompt), List.of(), Optional.empty(),
                Optional.empty(), Optional.empty(), lignesIgnorees);
    }

    @Test
    @DisplayName("RG-0011 : les rapports dont la semaine s'est terminée il y a plus de 3 mois sont supprimés et comptés")
    void anciens_rapports_supprimes() {
        // Aujourd'hui : mercredi 9 décembre 2026 ; 3 mois avant : 9 septembre 2026.
        depot.existe(PROJET, LocalDate.of(2026, 7, 26), LocalDate.of(2026, 9, 6), LocalDate.of(2026, 10, 4));

        RapportProduit produit = produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(produit.anciensSupprimes()).isEqualTo(2);
        assertThat(depot.lister(PROJET)).containsExactly(LocalDate.of(2026, 10, 4), LocalDate.of(2026, 12, 6));
    }

    @Test
    @DisplayName("RG-0011 : un ancien rapport qui ne peut pas être supprimé est compté à part ; les autres sont supprimés")
    void ancien_rapport_non_supprime_compte_a_part() {
        depot.existe(PROJET, LocalDate.of(2026, 7, 26), LocalDate.of(2026, 8, 2), LocalDate.of(2026, 8, 9));
        depot.ouvertsAilleurs.add(LocalDate.of(2026, 8, 2));

        RapportProduit produit = produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(produit.anciensSupprimes()).isEqualTo(2);
        assertThat(produit.anciensNonSupprimes()).isEqualTo(1);
        assertThat(depot.lister(PROJET)).containsExactly(LocalDate.of(2026, 8, 2), LocalDate.of(2026, 12, 6));
    }

    @Test
    @DisplayName("RG-0011 : un rapport dont la semaine s'est terminée il y a exactement 3 mois est conservé")
    void rapport_d_exactement_la_duree_conserve() {
        depot.existe(PROJET, LocalDate.of(2026, 9, 8), LocalDate.of(2026, 9, 9));

        RapportProduit produit = produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(produit.anciensSupprimes()).isEqualTo(1);
        assertThat(depot.lister(PROJET)).containsExactly(LocalDate.of(2026, 9, 9), LocalDate.of(2026, 12, 6));
    }

    @Test
    @DisplayName("RG-0011 : seuls les anciens rapports du projet produit (racine du dépôt) sont supprimés")
    void seuls_les_rapports_du_projet() {
        Path satisfactory = Path.of("D:\\dev\\claude\\satisfactory-copilot");
        Projet racine = new Projet(satisfactory);
        Projet sousDossier = new Projet(satisfactory.resolve("copilot-web"));
        depotsGit.add(satisfactory);
        LocalDate ancien = LocalDate.of(2026, 7, 26);
        depot.existe(racine, ancien);
        depot.existe(sousDossier, ancien);
        depot.existe(PROJET, ancien);

        RapportProduit produit = produireRapport.produire(sousDossier, LocalDate.of(2026, 12, 6));

        assertThat(produit.anciensSupprimes()).isEqualTo(1);
        assertThat(depot.lister(racine)).doesNotContain(ancien);
        assertThat(depot.lister(sousDossier)).containsExactly(ancien);
        assertThat(depot.lister(PROJET)).containsExactly(ancien);
    }

    @Test
    @DisplayName("RG-0011 : le rapport qui vient d'être produit n'est pas supprimé, même plus ancien que la durée")
    void rapport_produit_jamais_supprime() {
        LocalDate juin = LocalDate.of(2026, 6, 7);
        depot.existe(PROJET, LocalDate.of(2026, 5, 31));

        RapportProduit produit = produireRapport.produire(PROJET, juin);

        assertThat(produit.anciensSupprimes()).isEqualTo(1);
        assertThat(depot.lister(PROJET)).containsExactly(juin);
    }

    @Test
    @DisplayName("RG-0007 : chaque session du rapport porte son titre affiché")
    void titres_des_sessions() {
        PromptHumain jeudi = new PromptHumain(LocalDateTime.of(2026, 12, 3, 10, 0).atZone(PARIS).toInstant());
        sessions.add(new Session("3f2b8c1e-0000-4000-8000-000000000001", Optional.of(PROJET.chemin()), List.of(jeudi),
                List.of(), Optional.empty(), Optional.of("Format des sessions"), Optional.of("Analyse des sessions")));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::titre)
                .containsExactly("Format des sessions");
    }

    @Test
    @DisplayName("RG-0008 : seuls les commits dont la date d'auteur est dans la semaine sont dans le rapport")
    void commits_de_la_semaine() {
        depotsGit.add(PROJET.chemin());
        commits.add(commit("avant", LocalDateTime.of(2026, 11, 29, 10, 59)));
        commits.add(commit("debut", LocalDateTime.of(2026, 11, 29, 11, 0)));
        commits.add(commit("fin", LocalDateTime.of(2026, 12, 6, 11, 0)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.commits()).hasValueSatisfying(
                liste -> assertThat(liste).extracting(Commit::hashCourt).containsExactly("debut"));
    }

    @Test
    @DisplayName("RG-0008 : les commits sont listés du plus ancien au plus récent")
    void commits_du_plus_ancien_au_plus_recent() {
        depotsGit.add(PROJET.chemin());
        commits.add(commit("jeudi", LocalDateTime.of(2026, 12, 3, 10, 0)));
        commits.add(commit("lundi", LocalDateTime.of(2026, 11, 30, 18, 0)));
        commits.add(commit("samedi", LocalDateTime.of(2026, 12, 5, 9, 0)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.commits()).hasValueSatisfying(
                liste -> assertThat(liste).extracting(Commit::hashCourt).containsExactly("lundi", "jeudi", "samedi"));
    }

    @Test
    @DisplayName("RG-0008 : pour un projet hors dépôt git, le rapport l'indique et liste quand même ses sessions")
    void projet_hors_depot() {
        sessions.add(session("ici", PROJET, LocalDateTime.of(2026, 12, 3, 10, 0)));

        produireRapport.produire(PROJET, LocalDate.of(2026, 12, 6));

        assertThat(miseEnForme.recu.commits()).isEmpty();
        assertThat(miseEnForme.recu.sessions()).extracting(SessionDeLaSemaine::id).containsExactly("ici");
    }

    private static Commit commit(String hashCourt, LocalDateTime dateAuteur) {
        return new Commit(hashCourt, dateAuteur.atZone(PARIS).toInstant(), "message de " + hashCourt, false);
    }

    private static Session session(String id, Projet projet, LocalDateTime... prompts) {
        return new Session(id, Optional.of(projet.chemin()), Arrays.stream(prompts)
                .map(moment -> new PromptHumain(moment.atZone(PARIS).toInstant()))
                .toList());
    }

    /** Dépôts connus par leur racine ; chacun contient les {@code commits} du test. */
    private final class GitEnMemoire implements HistoriqueGit {
        @Override
        public Optional<Path> racineDepot(Path repertoire) {
            return depotsGit.stream().filter(repertoire::startsWith).findFirst();
        }

        @Override
        public Optional<List<Commit>> commits(Path depot) {
            return depotsGit.contains(depot) ? Optional.of(List.copyOf(commits)) : Optional.empty();
        }
    }

    private static final class MiseEnFormeEnMemoire implements MiseEnForme {
        RapportHebdo recu;

        @Override
        public String mettreEnForme(RapportHebdo rapport) {
            recu = rapport;
            return "contenu mis en forme";
        }
    }

    private static final class DepotEnMemoire implements DepotRapports {
        Projet projet;
        LocalDate dateFin;
        String contenu;
        final Path emplacement = Path.of("central", "dev-journal", "2026-12-06.md");
        /** Dates des rapports présents, par projet (RG-0011). */
        final Map<Projet, SortedSet<LocalDate>> rapports = new HashMap<>();

        /** Rapports ouverts par un autre programme, dont la suppression échoue (RG-0011). */
        final Set<LocalDate> ouvertsAilleurs = new HashSet<>();

        void existe(Projet projet, LocalDate... dates) {
            rapports.computeIfAbsent(projet, p -> new TreeSet<>()).addAll(List.of(dates));
        }

        @Override
        public Path ecrire(Projet projet, LocalDate dateFin, String contenu) {
            this.projet = projet;
            this.dateFin = dateFin;
            this.contenu = contenu;
            existe(projet, dateFin);
            return emplacement;
        }

        @Override
        public List<LocalDate> lister(Projet projet) {
            return List.copyOf(rapports.getOrDefault(projet, new TreeSet<>()));
        }

        @Override
        public boolean supprimer(Projet projet, LocalDate dateFin) {
            if (ouvertsAilleurs.contains(dateFin)) {
                return false;
            }
            return rapports.getOrDefault(projet, new TreeSet<>()).remove(dateFin);
        }
    }
}
