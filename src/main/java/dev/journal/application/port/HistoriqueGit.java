package dev.journal.application.port;

import java.nio.file.Path;
import java.util.Optional;

/** Accès à l'historique git des projets. */
public interface HistoriqueGit {

    /** Racine du dépôt git qui contient ce répertoire, s'il y en a un. */
    Optional<Path> racineDepot(Path repertoire);
}
