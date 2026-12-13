package dev.journal.presentation.cli;

import java.io.PrintWriter;
import picocli.CommandLine;
import picocli.CommandLine.Command;

/** Point d'entrée de la ligne de commande. */
@Command(name = "dev-journal", mixinStandardHelpOptions = true,
        description = "Bilan hebdomadaire du travail fait avec Claude Code.")
public final class DevJournal {

    public static void main(String[] args) {
        System.exit(executer(args, Environnement.reel()));
    }

    /** Exécute la commande dans l'environnement donné et renvoie le code de sortie. */
    public static int executer(String[] args, Environnement environnement) {
        // Même encodage que les autres messages : celui de l'écran (stdout.encoding pour la console Windows).
        PrintWriter ecran = new PrintWriter(environnement.sortie(), true, environnement.sortie().charset());
        return new CommandLine(new DevJournal())
                .addSubcommand(new CommandeRapport(environnement))
                .addSubcommand(new CommandeProgramme(environnement))
                .addSubcommand(new CommandePlanification(environnement))
                .addSubcommand(new CommandeRecadrages(environnement))
                .addSubcommand(new CommandeConformite(environnement))
                .setOut(ecran)
                .setErr(ecran)
                .execute(args);
    }
}
