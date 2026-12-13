package dev.journal.application.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.application.RattachementProjet;
import dev.journal.application.port.HistoriqueGit;
import dev.journal.application.port.LectureSessions;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionsDeLaPeriodeTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Periode QUATRE_SEMAINES =
            Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4, ReglageReset.PAR_DEFAUT, PARIS);

    private final List<Path> depots = new ArrayList<>();
    private final RattachementProjet rattachement =
            new RattachementProjet(() -> new LectureSessions(List.of(), 0), new DepotsEnMemoire(depots));

    private static Instant paris(int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(2026, mois, jour, heure, minute).atZone(PARIS).toInstant();
    }

    private static Echange.Prompt prompt(Instant horodatage) {
        return new Echange.Prompt(horodatage, Optional.empty(), new Position(Path.of("s.jsonl"), 1), "texte");
    }

    private static JournalSession journal(String id, String repertoire, Echange... echanges) {
        return new JournalSession(id, Optional.of(Path.of(repertoire)), List.of(echanges), Set.of(), 0);
    }

    @Test
    @DisplayName("conformite-RG-0001 : une session avec un prompt humain propre dans la période est analysée")
    void session_de_la_periode() {
        JournalSession s1 = journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)));

        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(List.of(s1), QUATRE_SEMAINES, rattachement);

        assertThat(sessions.journaux()).containsExactly(s1);
    }

    @Test
    @DisplayName("conformite-RG-0001 : une session sans prompt humain dans la période n'est pas analysée, même avec des commandes dans la période")
    void session_hors_periode() {
        JournalSession s1 = journal("S1", "D:/dev/emploie", prompt(paris(11, 10, 10, 0)),
                new Echange.AppelOutil(paris(12, 10, 10, 0), Optional.empty(), new Position(Path.of("s.jsonl"), 2),
                        "toolu_1", "Bash", "git add -A"));

        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(List.of(s1), QUATRE_SEMAINES, rattachement);

        assertThat(sessions.journaux()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0001 : une session dont les seuls prompts de la période sont recopiés d'une autre n'est pas analysée")
    void session_qui_ne_fait_que_recopier() {
        Echange.Prompt original = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-1"),
                new Position(Path.of("a.jsonl"), 2), "commite tout");
        Echange.Prompt copie = new Echange.Prompt(paris(12, 10, 10, 0), Optional.of("u-1"),
                new Position(Path.of("b.jsonl"), 2), "commite tout");
        JournalSession a = journal("A", "D:/dev/claude/dev-journal", original);
        JournalSession b = new JournalSession("B", Optional.of(Path.of("D:/dev/emploie")),
                List.of(copie, prompt(paris(10, 1, 10, 0))), Set.of("A"), 0);

        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(List.of(a, b), QUATRE_SEMAINES, rattachement);

        assertThat(sessions.journaux()).containsExactly(a);
    }

    @Test
    @DisplayName("conformite-RG-0001 : le plus ancien prompt humain est celui des sessions analysées, même avant la période ; absent sans session")
    void plus_ancien_prompt() {
        JournalSession s1 = journal("S1", "D:/dev/claude/dev-journal", prompt(paris(11, 2, 9, 30)),
                prompt(paris(12, 10, 10, 0)));
        JournalSession s2 = journal("S2", "D:/dev/emploie", prompt(paris(10, 1, 10, 0)));

        assertThat(new SessionsDeLaPeriode(List.of(s1, s2), QUATRE_SEMAINES, rattachement).plusAncienPrompt())
                .contains(paris(11, 2, 9, 30));
        assertThat(new SessionsDeLaPeriode(List.of(s2), QUATRE_SEMAINES, rattachement).plusAncienPrompt())
                .isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0001 : le nombre de projets compte les projets distincts des sessions analysées")
    void projets_distincts() {
        depots.add(Path.of("D:/dev/claude/dev-journal"));
        JournalSession s1 = journal("S1", "D:/dev/claude/dev-journal", prompt(paris(12, 10, 10, 0)));
        JournalSession s2 = journal("S2", "D:/dev/claude/dev-journal/src", prompt(paris(12, 10, 11, 0)));
        JournalSession s3 = journal("S3", "D:/dev/emploie", prompt(paris(12, 11, 10, 0)));

        SessionsDeLaPeriode sessions = new SessionsDeLaPeriode(List.of(s1, s2, s3), QUATRE_SEMAINES, rattachement);

        assertThat(sessions.projets()).hasSize(2);
        assertThat(sessions.projet(s2)).map(Projet::chemin).contains(Path.of("D:/dev/claude/dev-journal"));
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
}
