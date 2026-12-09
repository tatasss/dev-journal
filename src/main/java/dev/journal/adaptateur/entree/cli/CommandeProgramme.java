package dev.journal.adaptateur.entree.cli;

import dev.journal.application.Lancement;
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
        Assemblage assemblage = new Assemblage(environnement);
        Lancement lancement = assemblage.lancementProgramme().lancer();
        lancement.produits().forEach(assemblage::afficher);
        // RG-0012 : les échecs sont affichés et consignés au journal ; le lancement a fait ce qu'il pouvait (D-0018).
        lancement.echecs().forEach(echec -> environnement.sortie().println("Échec du rapport de "
                + echec.projet().chemin() + ", semaine se terminant le " + echec.dateFin() + " : " + echec.cause()));
        return 0;
    }
}
