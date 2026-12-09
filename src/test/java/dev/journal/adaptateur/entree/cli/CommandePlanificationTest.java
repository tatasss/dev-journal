package dev.journal.adaptateur.entree.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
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

    @Test
    @DisplayName("RG-0012 (D-0017) : le déclencheur hebdomadaire est une minute après le reset réglé")
    void declencheur_suit_le_reglage_du_reset() throws IOException {
        configuration("semaine.reset.jour=lundi", "semaine.reset.heure=09:00");

        assertThat(planification(Path.of("dev-journal.cmd")))
                .contains("New-ScheduledTaskTrigger -Weekly -DaysOfWeek Monday -At 09:01");
    }

    @Test
    @DisplayName("RG-0012 (D-0017) : un reset à 23:59 donne un lancement le jour suivant à 00:00")
    void reset_a_minuit_moins_une() throws IOException {
        configuration("semaine.reset.jour=dimanche", "semaine.reset.heure=23:59");

        assertThat(planification(Path.of("dev-journal.cmd")))
                .contains("New-ScheduledTaskTrigger -Weekly -DaysOfWeek Monday -At 00:00");
    }

    @Test
    @DisplayName("RG-0012 (D-0017) : l'action lance « <lanceur> programme », apostrophes du chemin doublées")
    void action_lance_le_lanceur() {
        String affiche = planification(Path.of("C:\\Outils d'équipe\\dev-journal\\dev-journal.cmd"));

        assertThat(affiche).contains("$action = New-ScheduledTaskAction "
                + "-Execute 'C:\\Outils d''équipe\\dev-journal\\dev-journal.cmd' -Argument 'programme'");
    }

    @Test
    @DisplayName("rapportHebdo-TECH-10 : un jour illisible est signalé en commentaire PowerShell, en tête du script")
    void jour_illisible_en_commentaire() throws IOException {
        configuration("semaine.reset.jour=lundy");

        String affiche = planification(Path.of("dev-journal.cmd"));

        assertThat(affiche.lines().findFirst()).contains(
                "# Paramètre semaine.reset.jour illisible (« lundy ») : valeur par défaut dimanche utilisée.");
        assertThat(affiche).contains("New-ScheduledTaskTrigger -Weekly -DaysOfWeek Sunday -At 11:01");
    }

    @Test
    @DisplayName("rapportHebdo-TECH-10 : un avertissement par paramètre illisible, chacun sur sa ligne de commentaire")
    void deux_parametres_illisibles() throws IOException {
        configuration("semaine.reset.jour=lundy", "semaine.reset.heure=11h");

        assertThat(planification(Path.of("dev-journal.cmd")).lines().limit(3).toList()).containsExactly(
                "# Paramètre semaine.reset.jour illisible (« lundy ») : valeur par défaut dimanche utilisée.",
                "# Paramètre semaine.reset.heure illisible (« 11h ») : valeur par défaut 11:00 utilisée.",
                "# Installe (ou remplace) la tâche planifiée de dev-journal. À relire, puis à exécuter dans PowerShell.");
    }

    @Test
    @DisplayName("rapportHebdo-TECH-10 : un saut de ligne dans la valeur illisible reste dans le commentaire")
    void saut_de_ligne_reste_en_commentaire() throws IOException {
        // Properties traduit « \n » en vrai saut de ligne : sans précaution, la suite deviendrait du PowerShell exécuté.
        configuration("semaine.reset.jour=lundy\\nRemove-Item fichier");

        List<String> lignes = planification(Path.of("dev-journal.cmd")).lines().toList();

        assertThat(lignes.getFirst()).isEqualTo(
                "# Paramètre semaine.reset.jour illisible (« lundy Remove-Item fichier ») : valeur par défaut dimanche utilisée.");
        assertThat(lignes).noneMatch(ligne -> ligne.startsWith("Remove-Item"));
    }

    @Test
    @DisplayName("rapportHebdo-TECH-10 : sans paramètre illisible, le script commence par son commentaire d'en-tête")
    void sans_avertissement() throws IOException {
        configuration("semaine.reset.jour=lundi");

        assertThat(planification(Path.of("dev-journal.cmd")).lines().findFirst()).contains(
                "# Installe (ou remplace) la tâche planifiée de dev-journal. À relire, puis à exécuter dans PowerShell.");
    }

    private void configuration(String... lignes) throws IOException {
        Path dossierCentral = Files.createDirectories(racine.resolve("central"));
        Files.write(dossierCentral.resolve("config.properties"), List.of(lignes), StandardCharsets.UTF_8);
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
