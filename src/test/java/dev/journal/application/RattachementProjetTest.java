package dev.journal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.domaine.AppelModele;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Projet;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import dev.journal.domaine.Session;
import dev.journal.domaine.SessionDeLaSemaine;
import dev.journal.domaine.Tokens;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RattachementProjetTest {

    private static final Path DEV_JOURNAL = Path.of("D:\\dev\\claude\\dev-journal");

    private final List<Session> sessions = new ArrayList<>();
    private final List<Path> depots = new ArrayList<>();
    private final RattachementProjet rattachement =
            new RattachementProjet(() -> new LectureSessions(sessions, 0), new DepotsEnMemoire(depots));

    /** Session lancée depuis {@code repertoire}, issue des sessions {@code issueDe}, avec ces prompts et appels. */
    private Session session(String id, Path repertoire, Set<String> issueDe, List<PromptHumain> prompts,
                            List<AppelModele> appels) {
        Session session = new Session(id, Optional.of(repertoire), prompts, appels, Optional.empty(), Optional.empty(),
                Optional.empty(), 0, issueDe);
        sessions.add(session);
        return session;
    }

    private static PromptHumain prompt(String id, String horodatage) {
        return new PromptHumain(Instant.parse(horodatage), Optional.of(id));
    }

    @Test
    @DisplayName("RG-0002 : une session du dépôt et une session d'un de ses worktrees ont le même projet")
    void session_dans_un_worktree() {
        depots.add(DEV_JOURNAL);
        session("A", DEV_JOURNAL, Set.of(), List.of(prompt("u-1", "2026-12-03T09:00:00Z")), List.of());
        session("B", DEV_JOURNAL.resolve(".claude").resolve("worktrees").resolve("essai"), Set.of(),
                List.of(prompt("u-2", "2026-12-03T14:00:00Z")), List.of());

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL)))
                .extracting(Session::id).containsExactly("A", "B");
    }

    @Test
    @DisplayName("RG-0013 (rapportHebdo-FONC-02) : les sessions d'un projet ne gardent pas les prompts repris d'une session d'origine")
    void prompts_repris() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        session("A", DEV_JOURNAL, Set.of(), List.of(repris), List.of());
        session("B", DEV_JOURNAL, Set.of("A"), List.of(repris, prompt("u-2", "2026-12-03T14:00:00Z")), List.of());

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("A", 1), tuple("B", 1));
    }

    @Test
    @DisplayName("RG-0013 (rapportHebdo-FONC-02) : le total des tokens d'une semaine compte une fois un appel repris")
    void appel_repris_dans_le_total() {
        AppelModele repris = new AppelModele(Instant.parse("2026-12-03T09:01:00Z"), new Tokens(0, 500, 0, 0),
                Optional.of("req_1"));
        AppelModele propre = new AppelModele(Instant.parse("2026-12-03T14:01:00Z"), new Tokens(0, 40, 0, 0),
                Optional.of("req_2"));
        session("A", DEV_JOURNAL, Set.of(), List.of(prompt("u-1", "2026-12-03T09:00:00Z")), List.of(repris));
        session("B", DEV_JOURNAL, Set.of("A"), List.of(prompt("u-2", "2026-12-03T14:00:00Z")), List.of(repris, propre));
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));
        Projet projet = rattachement.projetDesigne(DEV_JOURNAL);

        RapportHebdo rapport = new RapportHebdo(projet, semaine, rattachement.sessionsDu(projet).stream()
                .map(session -> SessionDeLaSemaine.de(session, semaine)).toList());

        assertThat(rapport.tokens().sortie()).isEqualTo(540);
    }

    @Test
    @DisplayName("RG-0013 : une session issue d'une session d'un autre projet perd aussi ses entrées reprises")
    void origine_dans_un_autre_projet() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        session("A", Path.of("D:\\dev\\emploie"), Set.of(), List.of(repris), List.of());
        session("B", DEV_JOURNAL, Set.of("A"), List.of(repris, prompt("u-2", "2026-12-03T14:00:00Z")), List.of());

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("B", 1));
    }

    @Test
    @DisplayName("RG-0013 : un projet dont la seule session ne contient que des prompts repris n'a pas de session dans la semaine (RG-0012)")
    void projet_actif_seulement_par_des_prompts_repris() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        Path emploie = Path.of("D:\\dev\\emploie");
        session("A", emploie, Set.of(), List.of(repris), List.of());
        session("B", DEV_JOURNAL, Set.of("A"), List.of(repris), List.of());
        Semaine semaine = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));

        assertThat(rattachement.sessionsParProjet().get(new Projet(DEV_JOURNAL)))
                .noneMatch(session -> session.faitPartieDe(semaine));
    }

    private Session sessionLanceeDepuis(String id, Path repertoire) {
        Session session = new Session(id, Optional.of(repertoire));
        sessions.add(session);
        return session;
    }

    @Test
    @DisplayName("RG-0002 : une session lancée depuis le répertoire du projet est rattachée au projet")
    void session_lancee_depuis_le_projet() {
        Session s1 = sessionLanceeDepuis("S1", DEV_JOURNAL);

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL))).containsExactly(s1);
    }

    @Test
    @DisplayName("RG-0002 : une session lancée depuis un répertoire sans lien avec le projet n'y est pas rattachée")
    void session_lancee_ailleurs() {
        sessionLanceeDepuis("S1", Path.of("D:\\dev\\emploie"));

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL))).isEmpty();
    }

    @Test
    @DisplayName("RG-0002 : une session lancée depuis un sous-répertoire du projet, hors de tout dépôt git, n'est pas rattachée au projet")
    void session_lancee_depuis_un_sous_repertoire_hors_depot() {
        sessionLanceeDepuis("S1", DEV_JOURNAL.resolve("src"));

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL))).isEmpty();
    }

    @Test
    @DisplayName("RG-0002 : une session lancée depuis le dossier parent du projet n'est pas rattachée au projet")
    void session_lancee_depuis_le_dossier_parent() {
        sessionLanceeDepuis("S1", DEV_JOURNAL.getParent());

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL))).isEmpty();
    }

    @Test
    @DisplayName("RG-0002 : une session lancée depuis un sous-répertoire d'un dépôt git est rattachée au projet racine du dépôt")
    void session_lancee_depuis_un_sous_repertoire_de_depot() {
        Path satisfactory = Path.of("D:\\dev\\claude\\satisfactory-copilot");
        depots.add(satisfactory);
        Session s1 = sessionLanceeDepuis("S1", satisfactory.resolve("copilot-web"));

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(satisfactory))).containsExactly(s1);
    }

    @Test
    @DisplayName("RG-0002 : un projet désigné par un sous-répertoire de dépôt est ramené à la racine du dépôt")
    void projet_designe_ramene_a_la_racine() {
        Path satisfactory = Path.of("D:\\dev\\claude\\satisfactory-copilot");
        depots.add(satisfactory);

        assertThat(rattachement.projetDesigne(satisfactory.resolve("copilot-web"))).isEqualTo(new Projet(satisfactory));
    }

    @Test
    @DisplayName("RG-0002 : une session sans répertoire de lancement n'est rattachée à aucun projet, sans erreur")
    void session_sans_repertoire_de_lancement() {
        sessions.add(new Session("S1", Optional.empty()));
        Session s2 = sessionLanceeDepuis("S2", DEV_JOURNAL);

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(DEV_JOURNAL))).containsExactly(s2);
    }

    @Test
    @DisplayName("RG-0012 : toutes les sessions sont regroupées par projet (racine du dépôt), sans celles sans répertoire")
    void sessions_regroupees_par_projet() {
        Path satisfactory = Path.of("D:\\dev\\claude\\satisfactory-copilot");
        depots.add(satisfactory);
        Session s1 = sessionLanceeDepuis("S1", DEV_JOURNAL);
        Session s2 = sessionLanceeDepuis("S2", satisfactory.resolve("copilot-web"));
        Session s3 = sessionLanceeDepuis("S3", satisfactory);
        sessions.add(new Session("S4", Optional.empty()));

        assertThat(rattachement.sessionsParProjet()).containsOnly(
                Map.entry(new Projet(DEV_JOURNAL), List.of(s1)),
                Map.entry(new Projet(satisfactory), List.of(s2, s3)));
    }

    /** Dépôts git simulés : un répertoire appartient au premier dépôt dont il est un sous-chemin. */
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
}
