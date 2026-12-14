package dev.journal.application.conformite;

import java.nio.file.Path;

/**
 * Ce qu'a fait une production de bilan (RG-0014) : le fichier écrit, le nombre d'anciens bilans supprimés et le
 * nombre de ceux qu'un autre programme a empêché de supprimer.
 */
public record BilanProduit(Path fichier, int supprimes, int nonSupprimes) {
}
