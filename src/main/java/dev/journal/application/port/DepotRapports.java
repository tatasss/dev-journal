package dev.journal.application.port;

import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Rangement des rapports produits (RG-0010). */
public interface DepotRapports {

    /** Écrit le rapport du projet pour la semaine se terminant à {@code dateFin} et renvoie son emplacement. */
    Path ecrire(Projet projet, LocalDate dateFin, String contenu);

    /** RG-0011 : dates de fin des semaines dont le projet a un rapport, de la plus ancienne à la plus récente. */
    List<LocalDate> lister(Projet projet);

    /**
     * RG-0011 : supprime le rapport du projet pour la semaine se terminant à {@code dateFin} ;
     * {@code false} si un autre programme en empêche la suppression (le rapport reste alors en place).
     */
    boolean supprimer(Projet projet, LocalDate dateFin);
}
