package dev.journal.application;

import java.nio.file.Path;

/** Ce que rend la production d'un rapport : son fichier (RG-0010) et le nombre d'anciens rapports supprimés (RG-0011). */
public record RapportProduit(Path fichier, int anciensSupprimes) {
}
