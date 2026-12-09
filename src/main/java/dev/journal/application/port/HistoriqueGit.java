package dev.journal.application.port;

import dev.journal.domaine.Commit;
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
}
