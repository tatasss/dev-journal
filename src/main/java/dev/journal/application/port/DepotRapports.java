package dev.journal.application.port;

import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.time.LocalDate;

/** Rangement des rapports produits (RG-0010). */
public interface DepotRapports {

    /** Écrit le rapport du projet pour la semaine se terminant à {@code dateFin} et renvoie son emplacement. */
    Path ecrire(Projet projet, LocalDate dateFin, String contenu);
}
