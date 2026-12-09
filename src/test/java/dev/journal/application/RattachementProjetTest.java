package dev.journal.application;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.port.HistoriqueGit;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Projet;
import dev.journal.domaine.Session;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RattachementProjetTest {

    private static final Path DEV_JOURNAL = Path.of("D:\\dev\\claude\\dev-journal");

    private final List<Session> sessions = new ArrayList<>();
    private final List<Path> depots = new ArrayList<>();
    private final RattachementProjet rattachement =
            new RattachementProjet(() -> sessions, new DepotsEnMemoire(depots));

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

    @Disabled("rapportHebdo-TECH-01 : preuve rouge, correction en attente de décision (docs/revues/rapportHebdo-tech.md)")
    @Test
    @DisplayName("RG-0002 (rapportHebdo-TECH-01) : un projet hors dépôt désigné par un chemin relatif retrouve ses sessions")
    void projet_designe_par_un_chemin_relatif() {
        Path relatif = Path.of("projet-sans-depot", "..", "projet-sans-depot");
        Session s1 = sessionLanceeDepuis("S1", Path.of("projet-sans-depot").toAbsolutePath());

        assertThat(rattachement.sessionsDu(rattachement.projetDesigne(relatif))).containsExactly(s1);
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
