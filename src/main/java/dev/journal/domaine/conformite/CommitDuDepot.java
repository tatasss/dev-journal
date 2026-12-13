package dev.journal.domaine.conformite;

import java.time.Instant;
import java.util.List;

/**
 * Un commit du dépôt d'un projet, lu pour conformite (RG-0005, RG-0006, RG-0008) : hash complet et court, date
 * d'auteur, date de commit, message complet, merge ou non, et fichiers (chemins relatifs à la racine du dépôt,
 * séparateurs {@code /} ; aucun pour un merge).
 */
public record CommitDuDepot(String hash, String hashCourt, Instant dateAuteur, Instant dateCommit, String message,
                            boolean merge, List<String> fichiers) {

    public CommitDuDepot {
        fichiers = List.copyOf(fichiers);
    }
}
