package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;

/** RG-0008 : un revert trouvé dans le dépôt d'un projet analysé. */
public record RevertDuProjet(Projet projet, Revert revert) {
}
