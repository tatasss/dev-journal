package dev.journal.adaptateur.entree.cli;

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
        assemblage.lancementProgramme().lancer().produits().forEach(assemblage::afficher);
        return 0;
    }
}
