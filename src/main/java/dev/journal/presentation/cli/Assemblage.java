package dev.journal.presentation.cli;

import dev.journal.source.config.ConfigurationProperties;
import dev.journal.persistance.fichiers.FichierJournalEchecs;
import dev.journal.persistance.fichiers.FichiersDepotRapports;
import dev.journal.source.git.GitCliCommits;
import dev.journal.source.git.GitCliHistorique;
import dev.journal.persistance.markdown.MarkdownMiseEnForme;
import dev.journal.source.sessions.JsonlSourceJournaux;
import dev.journal.source.sessions.JsonlSourceSessions;
import dev.journal.persistance.fichiers.FichiersDepotReleves;
import dev.journal.persistance.markdown.MarkdownReleve;
import dev.journal.application.recadrages.ProduireReleve;
import dev.journal.application.recadrages.ReglagesReleve;
import dev.journal.application.recadrages.ReleveProduit;
import dev.journal.domaine.conformite.C1RougeAvantVert;
import dev.journal.domaine.conformite.C2CommitSurRouge;
import dev.journal.domaine.conformite.C3FormatDuMessage;
import dev.journal.domaine.conformite.FichiersClasses;
import dev.journal.domaine.conformite.LancementTests;
import dev.journal.domaine.conformite.C4BranchePrincipale;
import dev.journal.domaine.conformite.C5GitAddGlobal;
import dev.journal.domaine.conformite.C6EcritureParScript;
import dev.journal.domaine.recadrages.Marqueurs;
import dev.journal.application.conformite.BilanProduit;
import dev.journal.application.conformite.ProduireBilan;
import dev.journal.application.conformite.ReglagesConformite;
import dev.journal.persistance.markdown.MarkdownBilan;
import dev.journal.source.sessions.JsonlSourceConformite;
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
    private final ReglagesReleve reglagesReleve;
    private final ReglagesConformite reglagesConformite;
    private final GitCliHistorique git = new GitCliHistorique();
    private final RattachementProjet rattachement;
    private final FichiersDepotRapports depot;

    Assemblage(Environnement environnement) {
        this.environnement = environnement;
        ConfigurationProperties configuration =
                new ConfigurationProperties(environnement.dossierCentral().resolve("config.properties"));
        this.reglage = configuration.reglageReset();
        this.conservation = configuration.conservation();
        this.reglagesReleve = new ReglagesReleve(new Marqueurs(configuration.marqueurs()),
                configuration.motsVides(), configuration.seuilsRepetition(),
                configuration.limitesExtrait());
        LancementTests lancements =
                configuration.motifsTests().map(LancementTests::new).orElse(LancementTests.PAR_DEFAUT);
        this.reglagesConformite =
                new ReglagesConformite(configuration.projetsActives(), configuration.projetsExclus(),
                        configuration.ecartsMax(),
                        configuration.argumentsC5().map(C5GitAddGlobal::new).orElse(C5GitAddGlobal.PAR_DEFAUT),
                        new C6EcritureParScript(
                                configuration.programmesExemptesC6().orElse(C6EcritureParScript.PROGRAMMES_EXEMPTES),
                                configuration.formesC6().orElse(C6EcritureParScript.FORMES)),
                        configuration.branchesC4().map(C4BranchePrincipale::new)
                                .orElse(C4BranchePrincipale.PAR_DEFAUT),
                        new C3FormatDuMessage(configuration.typesC3().orElse(C3FormatDuMessage.TYPES),
                                configuration.typesRefsC3().orElse(C3FormatDuMessage.TYPES_REFS)),
                        new C1RougeAvantVert(new FichiersClasses(
                                configuration.motifsTestC1().orElse(FichiersClasses.MOTIFS_TEST),
                                configuration.extensionsC1().orElse(FichiersClasses.EXTENSIONS)),
                                lancements,
                                configuration.typesExemptesC1().orElse(C1RougeAvantVert.TYPES_EXEMPTES)),
                        new C2CommitSurRouge(lancements));
        configuration.avertissements().forEach(environnement.sortie()::println);
        this.rattachement = new RattachementProjet(new JsonlSourceSessions(environnement.dossierSessions()), git);
        this.depot = new FichiersDepotRapports(environnement.dossierCentral().resolve("rapports"));
    }

    ProduireRapport produireRapport() {
        return new ProduireRapport(environnement.horloge(), reglage, rattachement, git, new MarkdownMiseEnForme(),
                depot, conservation);
    }

    /** recadrages-RG-0011 : relevés dans {@code rapports/_recadrages}, conservés aussi longtemps que les rapports. */
    ProduireReleve produireReleve() {
        return new ProduireReleve(environnement.horloge(), reglage,
                new JsonlSourceJournaux(environnement.dossierSessions()), rattachement, git, new MarkdownReleve(),
                new FichiersDepotReleves(environnement.dossierCentral().resolve("rapports")), conservation,
                reglagesReleve);
    }

    /** conformite-RG-0014 : bilans dans {@code rapports/_conformite}. */
    ProduireBilan produireBilan() {
        return new ProduireBilan(environnement.horloge(), reglage,
                new JsonlSourceConformite(environnement.dossierSessions()), rattachement,
                new MarkdownBilan(reglagesReleve.limites()),
                new FichiersDepotReleves(environnement.dossierCentral().resolve("rapports"), "_conformite"),
                conservation, reglagesConformite, new GitCliCommits());
    }

    /** conformite-RG-0014 : les bilans supprimés, puis le chemin du bilan, en dernière ligne. */
    void afficher(BilanProduit produit) {
        if (produit.supprimes() == 1) {
            environnement.sortie().println("1 bilan supprimé");
        } else if (produit.supprimes() > 1) {
            environnement.sortie().println(produit.supprimes() + " bilans supprimés");
        }
        environnement.sortie().println(produit.fichier().toAbsolutePath());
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

    /** recadrages-RG-0011 : les anciens relevés supprimés, puis le chemin, qui reste la dernière ligne. */
    void afficher(ReleveProduit produit) {
        if (produit.supprimes() == 1) {
            environnement.sortie().println("1 ancien relevé supprimé");
        } else if (produit.supprimes() > 1) {
            environnement.sortie().println(produit.supprimes() + " anciens relevés supprimés");
        }
        if (produit.nonSupprimes() == 1) {
            environnement.sortie().println("1 ancien relevé n'a pas pu être supprimé");
        } else if (produit.nonSupprimes() > 1) {
            environnement.sortie().println(produit.nonSupprimes() + " anciens relevés n'ont pas pu être supprimés");
        }
        environnement.sortie().println(produit.fichier().toAbsolutePath());
    }
}
