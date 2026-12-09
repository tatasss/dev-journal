package dev.journal.adaptateur.entree.cli;

import dev.journal.adaptateur.config.ConfigurationProperties;
import dev.journal.domaine.ReglageReset;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;

/** {@code dev-journal planification} : affiche la commande qui installe la tâche planifiée (D-0006, D-0017). */
@Command(name = "planification",
        description = "Affiche la commande PowerShell qui installe la tâche planifiée ; n'exécute rien.")
final class CommandePlanification implements Callable<Integer> {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final Environnement environnement;

    CommandePlanification(Environnement environnement) {
        this.environnement = environnement;
    }

    @Override
    public Integer call() {
        environnement.sortie().print(script());
        return 0;
    }

    private String script() {
        ConfigurationProperties configuration = new ConfigurationProperties(
                environnement.dossierCentral().resolve("config.properties"));
        ReglageReset reglage = configuration.reglageReset();
        // rapportHebdo-TECH-10 : avertissements en commentaires, que PowerShell ignore à l'exécution.
        StringBuilder avertissements = new StringBuilder();
        configuration.avertissements().forEach(avertissement ->
                avertissements.append("# ").append(avertissement.replaceAll("\\R", " ")).append('\n'));
        // D-0006 : une minute après le reset du forfait.
        LocalTime heure = reglage.heure().plusMinutes(1);
        DayOfWeek jourDuLancement = heure.isBefore(reglage.heure()) ? reglage.jour().plus(1) : reglage.jour();
        String jour = jourDuLancement.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return avertissements + """
                # Installe (ou remplace) la tâche planifiée de dev-journal. À relire, puis à exécuter dans PowerShell.
                $action = New-ScheduledTaskAction -Execute '%s' -Argument 'programme'
                $hebdomadaire = New-ScheduledTaskTrigger -Weekly -DaysOfWeek %s -At %s
                $ouverture = New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME
                $reglages = New-ScheduledTaskSettingsSet -StartWhenAvailable
                Register-ScheduledTask -TaskName 'dev-journal' -Action $action -Trigger $hebdomadaire, $ouverture -Settings $reglages -Force
                """.formatted(entreApostrophes(environnement.lanceur().toString()), jour, HEURE.format(heure));
    }

    /** Contenu d'une chaîne PowerShell entre apostrophes : une apostrophe s'y écrit doublée. */
    private static String entreApostrophes(String texte) {
        return texte.replace("'", "''");
    }
}
