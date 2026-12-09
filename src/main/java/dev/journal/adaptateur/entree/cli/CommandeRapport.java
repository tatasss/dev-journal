package dev.journal.adaptateur.entree.cli;

import dev.journal.adaptateur.config.ConfigurationProperties;
import dev.journal.adaptateur.sortie.fichiers.FichiersDepotRapports;
import dev.journal.adaptateur.sortie.git.GitCliHistorique;
import dev.journal.adaptateur.sortie.markdown.MarkdownMiseEnForme;
import dev.journal.adaptateur.sortie.sessions.JsonlSourceSessions;
import dev.journal.application.ProduireRapport;
import dev.journal.application.RapportProduit;
import dev.journal.application.RattachementProjet;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Period;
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
        ConfigurationProperties configuration =
                new ConfigurationProperties(environnement.dossierCentral().resolve("config.properties"));
        ReglageReset reglage = configuration.reglageReset();
        Period conservation = configuration.conservation();
        configuration.avertissements().forEach(environnement.sortie()::println);
        GitCliHistorique git = new GitCliHistorique();
        ProduireRapport produireRapport = new ProduireRapport(
                environnement.horloge(),
                reglage,
                new RattachementProjet(new JsonlSourceSessions(environnement.dossierSessions()), git),
                git,
                new MarkdownMiseEnForme(),
                new FichiersDepotRapports(environnement.dossierCentral().resolve("rapports")),
                conservation);
        Projet cible = new Projet(projet);
        RapportProduit produit =
                semaine == null ? produireRapport.produire(cible) : produireRapport.produire(cible, semaine);
        // RG-0011 : avant le chemin, qui reste la dernière ligne affichée.
        if (produit.anciensSupprimes() == 1) {
            environnement.sortie().println("1 ancien rapport supprimé");
        } else if (produit.anciensSupprimes() > 1) {
            environnement.sortie().println(produit.anciensSupprimes() + " anciens rapports supprimés");
        }
        environnement.sortie().println(produit.fichier().toAbsolutePath());
        return 0;
    }
}
