package dev.journal.adaptateur.entree.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CommandePlanificationTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @TempDir
    Path racine;

    @Test
    @DisplayName("RG-0012 (D-0017) : planification affiche la tâche dev-journal, ses deux déclencheurs et le rattrapage")
    void affiche_la_tache_et_ses_declencheurs() {
        String affiche = planification(Path.of("C:\\outils\\dev-journal\\dev-journal.cmd"));

        assertThat(affiche)
                .contains("New-ScheduledTaskTrigger -Weekly -DaysOfWeek Sunday -At 11:01")
                .contains("New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME")
                .contains("New-ScheduledTaskSettingsSet -StartWhenAvailable")
                .contains("Register-ScheduledTask -TaskName 'dev-journal'");
    }

    private String planification(Path lanceur) {
        ByteArrayOutputStream ecran = new ByteArrayOutputStream();
        Environnement environnement = new Environnement(
                Clock.fixed(LocalDateTime.of(2026, 12, 9, 15, 0).atZone(PARIS).toInstant(), PARIS),
                racine.resolve("sessions"),
                racine.resolve("central"),
                new PrintStream(ecran, true, StandardCharsets.UTF_8),
                lanceur);

        assertThat(DevJournal.executer(new String[] {"planification"}, environnement)).isZero();

        return ecran.toString(StandardCharsets.UTF_8);
    }
}
