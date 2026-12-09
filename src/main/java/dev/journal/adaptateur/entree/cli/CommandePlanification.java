package dev.journal.adaptateur.entree.cli;

import java.util.concurrent.Callable;
import picocli.CommandLine.Command;

/** {@code dev-journal planification} : affiche la commande qui installe la tâche planifiée (D-0006, D-0017). */
@Command(name = "planification",
        description = "Affiche la commande PowerShell qui installe la tâche planifiée ; n'exécute rien.")
final class CommandePlanification implements Callable<Integer> {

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
        return """
                # Installe (ou remplace) la tâche planifiée de dev-journal. À relire, puis à exécuter dans PowerShell.
                $action = New-ScheduledTaskAction -Execute '%s' -Argument 'programme'
                $hebdomadaire = New-ScheduledTaskTrigger -Weekly -DaysOfWeek Sunday -At 11:01
                $ouverture = New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME
                $reglages = New-ScheduledTaskSettingsSet -StartWhenAvailable
                Register-ScheduledTask -TaskName 'dev-journal' -Action $action -Trigger $hebdomadaire, $ouverture -Settings $reglages -Force
                """.formatted(environnement.lanceur());
    }
}
