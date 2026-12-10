package dev.journal.application.port;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Accès à l'historique git des projets. */
public interface HistoriqueGit {

    /** Racine du dépôt git qui contient ce répertoire, s'il y en a un. */
    Optional<Path> racineDepot(Path repertoire);

    /**
     * RG-0008 : tous les commits connus du dépôt, toutes branches confondues, chacun une seule fois ;
     * vide si ce répertoire n'est pas un dépôt git lisible.
     */
    Optional<List<Commit>> commits(Path depot);

    /**
     * recadrages-RG-0008 (D-0025) : les mêmes commits, avec leur hash et leur message complets ; vide si ce
     * répertoire n'est pas un dépôt git lisible. Par défaut, aucun détail (adaptateurs qui ne le lisent pas).
     */
    default Optional<List<CommitDetaille>> commitsDetailles(Path depot) {
        return Optional.empty();
    }
}
