package dev.journal.domaine;

import java.nio.file.Path;

/** Projet sur lequel porte un rapport, désigné par son répertoire (RG-0002). */
public record Projet(Path chemin) {
}
