package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.time.Instant;
import java.util.Optional;

/** RG-0008 : un revert trouvé dans le dépôt d'un projet analysé. */
public record RevertDuProjet(Projet projet, Revert revert) implements Trace {

    /** Un revert ne compte aucune session (RG-0009). */
    @Override
    public Optional<String> idSession() {
        return Optional.empty();
    }

    @Override
    public Instant moment() {
        return revert.commit().commit().dateAuteur();
    }

    @Override
    public Optional<Projet> projetConnu() {
        return Optional.of(projet);
    }
}
