package dev.journal.adaptateur.entree.cli;

import dev.journal.adaptateur.config.ConfigurationProperties;
import dev.journal.adaptateur.sortie.fichiers.FichiersDepotRapports;
import dev.journal.adaptateur.sortie.git.GitCliHistorique;
import dev.journal.adaptateur.sortie.markdown.MarkdownMiseEnForme;
import dev.journal.adaptateur.sortie.sessions.JsonlSourceSessions;
import dev.journal.application.ProduireRapport;
import dev.journal.application.RattachementProjet;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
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
        ConfigurationProperties configuration =
                new ConfigurationProperties(environnement.dossierCentral().resolve("config.properties"));
        ReglageReset reglage = configuration.reglageReset();
        configuration.avertissements().forEach(environnement.sortie()::println);
        GitCliHistorique git = new GitCliHistorique();
        ProduireRapport produireRapport = new ProduireRapport(
                environnement.horloge(),
                reglage,
                new RattachementProjet(new JsonlSourceSessions(environnement.dossierSessions()), git),
                git,
                new MarkdownMiseEnForme(),
                new FichiersDepotRapports(environnement.dossierCentral().resolve("rapports")));
        Projet cible = new Projet(projet);
        Path fichier = semaine == null ? produireRapport.produire(cible) : produireRapport.produire(cible, semaine);
        environnement.sortie().println(fichier.toAbsolutePath());
        return 0;
    }
}
