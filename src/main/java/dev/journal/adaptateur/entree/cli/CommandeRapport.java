package dev.journal.adaptateur.entree.cli;

import dev.journal.application.ProduireRapport;
import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/** {@code dev-journal rapport --projet <chemin> [--semaine <AAAA-MM-JJ>]} : production manuelle d'un rapport. */
@Command(name = "rapport", description = "Produit le rapport hebdomadaire d'un projet.")
final class CommandeRapport implements Callable<Integer> {

    private final Environnement environnement;

    @Option(names = "--projet", required = true, description = "Répertoire du projet.")
    private Path projet;

    @Option(names = "--semaine", paramLabel = "AAAA-MM-JJ",
            description = "Date de fin de la semaine. Par défaut : la dernière semaine complète.")
    private LocalDate semaine;

    CommandeRapport(Environnement environnement) {
        this.environnement = environnement;
    }

    @Override
    public Integer call() {
        Assemblage assemblage = new Assemblage(environnement);
        ProduireRapport produireRapport = assemblage.produireRapport();
        // Les sessions portent des chemins absolus : un chemin relatif se lit depuis le dossier courant (rapportHebdo-TECH-01).
        Projet cible = new Projet(projet.toAbsolutePath().normalize());
        assemblage.afficher(
                semaine == null ? produireRapport.produire(cible) : produireRapport.produire(cible, semaine));
        return 0;
    }
}
