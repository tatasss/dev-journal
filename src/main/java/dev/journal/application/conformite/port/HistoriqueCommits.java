package dev.journal.application.conformite.port;

import dev.journal.domaine.conformite.CommitDuDepot;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Les commits détaillés d'un dépôt, pour conformite (D-0028). */
public interface HistoriqueCommits {

    /** Tous les commits du dépôt, toutes branches, chacun une fois ; vide si ce n'est pas un dépôt lisible. */
    Optional<List<CommitDuDepot>> commits(Path depot);

    /** RG-0006 : la racine de la copie de travail d'un répertoire (un worktree est sa propre racine). */
    Optional<Path> racineCopieDeTravail(Path repertoire);
}
