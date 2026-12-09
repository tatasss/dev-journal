package dev.journal.application;

import java.nio.file.Path;

/**
 * Ce que rend la production d'un rapport : son fichier (RG-0010), le nombre d'anciens rapports supprimés et celui
 * des anciens rapports qu'un autre programme a empêché de supprimer (RG-0011).
 */
public record RapportProduit(Path fichier, int anciensSupprimes, int anciensNonSupprimes) {

    /** Production dont toutes les suppressions ont eu lieu. */
    public RapportProduit(Path fichier, int anciensSupprimes) {
        this(fichier, anciensSupprimes, 0);
    }
}
