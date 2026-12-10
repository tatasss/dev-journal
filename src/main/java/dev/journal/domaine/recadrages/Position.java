package dev.journal.domaine.recadrages;

import java.nio.file.Path;

/** recadrages-RG-0010 : où retrouver une entrée : le fichier de session et son numéro de ligne, à partir de 1. */
public record Position(Path fichier, int ligne) {
}
