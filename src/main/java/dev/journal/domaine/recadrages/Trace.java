package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.time.Instant;
import java.util.Optional;

/** RG-0009 : ce qu'un motif regroupe (occurrence, prompt d'une instruction répétée, revert), pour sa récurrence. */
public sealed interface Trace permits Occurrence, InstructionsRepetees.Candidat, RevertDuProjet {

    /** La session où la trace a été relevée ; vide pour un revert. */
    Optional<String> idSession();

    /** Le moment de la trace. */
    Instant moment();

    /** Le projet, quand la trace le porte elle-même (revert) ; sinon celui de sa session. */
    default Optional<Projet> projetConnu() {
        return Optional.empty();
    }
}
