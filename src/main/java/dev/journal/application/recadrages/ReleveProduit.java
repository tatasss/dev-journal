package dev.journal.application.recadrages;

import java.nio.file.Path;

/**
 * Ce qu'a fait une production de relevé (RG-0011) : le fichier écrit, le nombre d'anciens relevés supprimés et le
 * nombre de ceux qu'un autre programme a empêché de supprimer.
 */
public record ReleveProduit(Path fichier, int supprimes, int nonSupprimes) {
}
