package dev.journal.domaine;

import java.time.Instant;
import java.util.Optional;

/**
 * Message envoyé au modèle par l'utilisateur (RG-0004). L'identifiant de son entrée, s'il est connu, sert à
 * reconnaître le même prompt repris dans une autre session (RG-0013).
 */
public record PromptHumain(Instant horodatage, Optional<String> idEntree) {

    /** Prompt sans identifiant d'entrée connu : il n'est jamais considéré comme repris. */
    public PromptHumain(Instant horodatage) {
        this(horodatage, Optional.empty());
    }
}
