package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RecurrenceTest {

    private static final Periode QUATRE_SEMAINES = Periode.seTerminantLe(LocalDate.of(2026, 12, 13), 4,
            ReglageReset.PAR_DEFAUT, ZoneId.of("Europe/Paris"));
    private static final Projet DEV_JOURNAL = new Projet(Path.of("D:/dev/claude/dev-journal"));
    private static final Projet EMPLOIE = new Projet(Path.of("D:/dev/emploie"));

    @Test
    @DisplayName("recadrages-RG-0009 : un motif compte ses occurrences, ses sessions, ses projets et ses semaines distincts")
    void compteurs() {
        Motif motif = new Motif(Categorie.REFUS, "hook bloquer-git", List.of(
                refus("S1", "2026-12-10T09:00:00Z"),
                refus("S1", "2026-12-10T10:00:00Z"),
                refus("S2", "2026-12-02T09:00:00Z"),
                refus("S3", "2026-12-03T09:00:00Z")));
        Map<String, Projet> projets = Map.of("S1", DEV_JOURNAL, "S2", DEV_JOURNAL, "S3", EMPLOIE);

        Recurrence recurrence = Recurrence.de(motif, projets, QUATRE_SEMAINES);

        assertThat(recurrence.occurrences()).isEqualTo(4);
        assertThat(recurrence.sessions()).isEqualTo(3);
        assertThat(recurrence.projets()).containsExactlyInAnyOrder(DEV_JOURNAL, EMPLOIE);
        assertThat(recurrence.semaines()).isEqualTo(2);
        assertThat(recurrence.derniere()).isEqualTo(Instant.parse("2026-12-10T10:00:00Z"));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : un motif d'un seul projet a pour portée le nom de ce projet")
    void portee_un_projet() {
        Recurrence recurrence = new Recurrence(2, 2, Set.of(DEV_JOURNAL), 1, Instant.parse("2026-12-10T09:00:00Z"));

        assertThat(recurrence.portee(NOMS)).isEqualTo("dev-journal");
    }

    @Test
    @DisplayName("recadrages-RG-0009 : un motif de plusieurs projets a pour portée « plusieurs projets » et la liste de leurs noms")
    void portee_plusieurs_projets() {
        Recurrence recurrence = new Recurrence(3, 3, Set.of(EMPLOIE, DEV_JOURNAL), 2,
                Instant.parse("2026-12-10T09:00:00Z"));

        assertThat(recurrence.portee(NOMS)).isEqualTo("plusieurs projets (dev-journal, emploie)");
    }

    @Test
    @DisplayName("recadrages-RG-0009 : une instruction répétée compte les sessions de ses prompts (recadrages-TECH-04)")
    void sessions_d_une_instruction_repetee() {
        Motif motif = new Motif(Categorie.INSTRUCTION_REPETEE, "lance les tests", List.of(
                candidat("S1", "2026-12-10T09:00:00Z"), candidat("S2", "2026-12-11T09:00:00Z")));

        Recurrence recurrence = Recurrence.de(motif, Map.of("S1", DEV_JOURNAL, "S2", EMPLOIE), QUATRE_SEMAINES);

        assertThat(recurrence.sessions()).isEqualTo(2);
        assertThat(recurrence.projets()).containsExactlyInAnyOrder(DEV_JOURNAL, EMPLOIE);
    }

    @Test
    @DisplayName("recadrages-RG-0012 : un motif dont aucune session n'a de projet a pour portée « inconnu » (recadrages-TECH-03)")
    void portee_sans_projet() {
        Recurrence recurrence = Recurrence.de(new Motif(Categorie.REFUS, "hook bloquer-git",
                List.of(refus("S1", "2026-12-10T09:00:00Z"))), Map.of(), QUATRE_SEMAINES);

        assertThat(recurrence.portee(NOMS)).isEqualTo("inconnu");
    }

    @Test
    @DisplayName("recadrages-RG-0009 : un revert compte 0 session et son projet")
    void revert() {
        String hash = "1111111111111111111111111111111111111111";
        CommitDetaille commit = new CommitDetaille(new Commit("1111111", Instant.parse("2026-12-10T09:00:00Z"),
                "Revert", false), hash, "Revert\n\nThis reverts commit 3f2a9c4.");
        RevertDuProjet revert = new RevertDuProjet(EMPLOIE,
                new Revert(commit, List.of(new Revert.Annule("3f2a9c4", Optional.empty()))));

        Recurrence recurrence = Recurrence.de(new Motif(Categorie.REVERT, hash, List.of(revert)), Map.of(),
                QUATRE_SEMAINES);

        assertThat(recurrence.sessions()).isZero();
        assertThat(recurrence.projets()).containsExactly(EMPLOIE);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : les motifs sont triés par sessions décroissant, puis occurrences décroissant, puis dernière occurrence la plus récente")
    void tri() {
        MotifMesure cinqOccurrencesUneSession = mesure("a", 5, 1, "2026-12-11T09:00:00Z");
        MotifMesure troisSessions = mesure("b", 3, 3, "2026-12-01T09:00:00Z");
        MotifMesure sixOccurrencesUneSession = mesure("c", 6, 1, "2026-12-01T09:00:00Z");
        MotifMesure cinqOccurrencesUneSessionRecente = mesure("d", 5, 1, "2026-12-12T09:00:00Z");

        assertThat(List.of(cinqOccurrencesUneSession, troisSessions, sixOccurrencesUneSession,
                cinqOccurrencesUneSessionRecente).stream().sorted(MotifMesure.ORDRE).toList())
                .containsExactly(troisSessions, sixOccurrencesUneSession, cinqOccurrencesUneSessionRecente,
                        cinqOccurrencesUneSession);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : à égalité complète, l'ordre est stable (clé du motif)")
    void tri_stable() {
        MotifMesure b = mesure("b", 2, 1, "2026-12-01T09:00:00Z");
        MotifMesure a = mesure("a", 2, 1, "2026-12-01T09:00:00Z");

        assertThat(List.of(b, a).stream().sorted(MotifMesure.ORDRE).toList()).containsExactly(a, b);
    }

    private static MotifMesure mesure(String cle, int occurrences, int sessions, String derniere) {
        return new MotifMesure(new Motif(Categorie.ERREUR_OUTIL, cle, List.of()),
                new Recurrence(occurrences, sessions, Set.of(DEV_JOURNAL), 1, Instant.parse(derniere)));
    }

    private static final Map<Projet, String> NOMS = Map.of(DEV_JOURNAL, "dev-journal", EMPLOIE, "emploie");

    private static InstructionsRepetees.Candidat candidat(String session, String horodatage) {
        return new InstructionsRepetees.Candidat(session, new Echange.Prompt(Instant.parse(horodatage),
                Optional.empty(), new Position(Path.of(session + ".jsonl"), 1), "lance les tests avant chaque commit"));
    }

    private static Occurrence refus(String session, String horodatage) {
        return new Occurrence(Categorie.REFUS, session, Instant.parse(horodatage),
                new Position(Path.of(session + ".jsonl"), 1),
                new Signal.Refus(new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("bloquer-git"),
                        Optional.empty(), Optional.empty()), Optional.empty()));
    }
}
