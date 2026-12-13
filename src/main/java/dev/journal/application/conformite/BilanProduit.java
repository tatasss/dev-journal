package dev.journal.application.conformite;

import java.nio.file.Path;

/** Ce qu'a fait une production de bilan (RG-0014) : le fichier écrit. */
public record BilanProduit(Path fichier) {
}
