package dev.journal.adaptateur.entree.cli;

import dev.journal.adaptateur.config.ConfigurationProperties;
import dev.journal.adaptateur.sortie.fichiers.FichiersDepotRapports;
import dev.journal.adaptateur.sortie.git.GitCliHistorique;
import dev.journal.adaptateur.sortie.markdown.MarkdownMiseEnForme;
import dev.journal.adaptateur.sortie.sessions.JsonlSourceSessions;
import dev.journal.application.LancementProgramme;
import dev.journal.application.ProduireRapport;
import dev.journal.application.RapportProduit;
import dev.journal.application.RattachementProjet;
import dev.journal.domaine.ReglageReset;
import java.time.Period;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;

/** {@code dev-journal programme} : ce que lance la tâche planifiée (RG-0012). */
@Command(name = "programme",
        description = "Produit les rapports manquants de tous les projets actifs (lancement programmé).")
final class CommandeProgramme implements Callable<Integer> {

    private final Environnement environnement;

    CommandeProgramme(Environnement environnement) {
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
        RattachementProjet rattachement =
                new RattachementProjet(new JsonlSourceSessions(environnement.dossierSessions()), git);
        FichiersDepotRapports depot = new FichiersDepotRapports(environnement.dossierCentral().resolve("rapports"));
        ProduireRapport produireRapport = new ProduireRapport(environnement.horloge(), reglage, rattachement, git,
                new MarkdownMiseEnForme(), depot, conservation);
        LancementProgramme lancement =
                new LancementProgramme(environnement.horloge(), reglage, rattachement, produireRapport, depot,
                        conservation);
        for (RapportProduit produit : lancement.lancer()) {
            if (produit.anciensSupprimes() == 1) {
                environnement.sortie().println("1 ancien rapport supprimé");
            } else if (produit.anciensSupprimes() > 1) {
                environnement.sortie().println(produit.anciensSupprimes() + " anciens rapports supprimés");
            }
            environnement.sortie().println(produit.fichier().toAbsolutePath());
        }
        return 0;
    }
}
