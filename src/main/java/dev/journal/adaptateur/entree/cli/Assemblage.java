package dev.journal.adaptateur.entree.cli;

import dev.journal.adaptateur.config.ConfigurationProperties;
import dev.journal.adaptateur.sortie.fichiers.FichierJournalEchecs;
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

/**
 * Câblage commun aux commandes : configuration lue (avertissements affichés), adaptateurs et cas d'usage
 * branchés sur l'environnement.
 */
final class Assemblage {

    private final Environnement environnement;
    private final ReglageReset reglage;
    private final Period conservation;
    private final GitCliHistorique git = new GitCliHistorique();
    private final RattachementProjet rattachement;
    private final FichiersDepotRapports depot;

    Assemblage(Environnement environnement) {
        this.environnement = environnement;
        ConfigurationProperties configuration =
                new ConfigurationProperties(environnement.dossierCentral().resolve("config.properties"));
        this.reglage = configuration.reglageReset();
        this.conservation = configuration.conservation();
        configuration.avertissements().forEach(environnement.sortie()::println);
        this.rattachement = new RattachementProjet(new JsonlSourceSessions(environnement.dossierSessions()), git);
        this.depot = new FichiersDepotRapports(environnement.dossierCentral().resolve("rapports"));
    }

    ProduireRapport produireRapport() {
        return new ProduireRapport(environnement.horloge(), reglage, rattachement, git, new MarkdownMiseEnForme(),
                depot, conservation);
    }

    LancementProgramme lancementProgramme() {
        return new LancementProgramme(environnement.horloge(), reglage, rattachement, produireRapport(), depot,
                conservation, new FichierJournalEchecs(environnement.dossierCentral().resolve("journal.txt"),
                        environnement.horloge().getZone()));
    }

    /** RG-0011 puis RG-0010 : les anciens rapports supprimés, puis le chemin, qui reste la dernière ligne. */
    void afficher(RapportProduit produit) {
        if (produit.anciensSupprimes() == 1) {
            environnement.sortie().println("1 ancien rapport supprimé");
        } else if (produit.anciensSupprimes() > 1) {
            environnement.sortie().println(produit.anciensSupprimes() + " anciens rapports supprimés");
        }
        if (produit.anciensNonSupprimes() == 1) {
            environnement.sortie().println("1 ancien rapport n'a pas pu être supprimé");
        } else if (produit.anciensNonSupprimes() > 1) {
            environnement.sortie().println(produit.anciensNonSupprimes() + " anciens rapports n'ont pas pu être supprimés");
        }
        environnement.sortie().println(produit.fichier().toAbsolutePath());
    }
}
