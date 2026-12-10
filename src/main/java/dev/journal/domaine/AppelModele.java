package dev.journal.domaine;

import java.time.Instant;
import java.util.Optional;

/**
 * Un appel au modèle, compté une seule fois même s'il est enregistré en plusieurs morceaux (RG-0005). Son
 * identifiant, s'il est connu, sert à reconnaître le même appel repris dans une autre session (RG-0013).
 */
public record AppelModele(Instant horodatage, Tokens tokens, Optional<String> idEntree) {

    /** Appel sans identifiant connu : il n'est jamais considéré comme repris. */
    public AppelModele(Instant horodatage, Tokens tokens) {
        this(horodatage, tokens, Optional.empty());
    }
}
