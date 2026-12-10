package dev.journal.application.recadrages.port;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/** Rangement des relevés produits (RG-0011, D-0022). */
public interface DepotReleves {

    /** Écrit le relevé des {@code semaines} semaines se terminant à {@code dateFin} et renvoie son emplacement. */
    Path ecrire(LocalDate dateFin, int semaines, String contenu);

    /** Les relevés déjà produits, du plus ancien au plus récent. */
    List<ReleveExistant> lister();

    /** Supprime le relevé ; {@code false} si un autre programme l'en empêche (le relevé reste alors en place). */
    boolean supprimer(ReleveExistant releve);
}
