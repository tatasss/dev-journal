package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    /** Du dimanche 29 novembre 2026 à 11:00 au dimanche 6 décembre 2026 à 11:00, heure de Paris. */
    private static final Semaine SEMAINE = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS);

    @Test
    @DisplayName("RG-0003 : une session qui a un prompt humain dans la semaine en fait partie")
    void prompt_dans_la_semaine() {
        assertThat(sessionAvecPrompts(LocalDateTime.of(2026, 12, 3, 10, 0)).faitPartieDe(SEMAINE)).isTrue();
    }

    private static Session sessionAvecPrompts(LocalDateTime... moments) {
        return new Session("3f2b8c1e-0000-4000-8000-000000000001", Optional.empty(), Arrays.stream(moments)
                .map(moment -> new PromptHumain(moment.atZone(PARIS).toInstant()))
                .toList());
    }
}
