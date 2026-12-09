package dev.journal.adaptateur.entree.cli;

import dev.journal.adaptateur.sortie.fichiers.FichiersDepotRapports;
import dev.journal.adaptateur.sortie.markdown.MarkdownMiseEnForme;
import dev.journal.application.ProduireRapport;
import dev.journal.domaine.Projet;
import dev.journal.domaine.ReglageReset;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/** {@code dev-journal rapport --projet <chemin>} : production manuelle d'un rapport. */
@Command(name = "rapport", description = "Produit le rapport hebdomadaire d'un projet.")
final class CommandeRapport implements Callable<Integer> {

    private final Environnement environnement;

    @Option(names = "--projet", required = true, description = "Répertoire du projet.")
    private Path projet;

    CommandeRapport(Environnement environnement) {
        this.environnement = environnement;
    }

    @Override
    public Integer call() {
        ProduireRapport produireRapport = new ProduireRapport(
                environnement.horloge(),
                ReglageReset.PAR_DEFAUT,
                new MarkdownMiseEnForme(),
                new FichiersDepotRapports(environnement.dossierCentral().resolve("rapports")));
        Path fichier = produireRapport.produire(new Projet(projet));
        environnement.sortie().println(fichier.toAbsolutePath());
        return 0;
    }
}
