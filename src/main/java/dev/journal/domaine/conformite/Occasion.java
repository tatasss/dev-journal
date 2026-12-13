package dev.journal.domaine.conformite;

import java.time.Instant;
import java.util.Optional;

/**
 * Une situation où un contrôle s'applique, datée, avec son verdict (vocabulaire de la fiche) et, pour un écart,
 * son contexte (RG-0013).
 */
public record Occasion(Controle controle, Instant date, Verdict verdict, Optional<Ecart> ecart) {

    /** Une occasion sans contexte d'écart. */
    public Occasion(Controle controle, Instant date, Verdict verdict) {
        this(controle, date, verdict, Optional.empty());
    }

    /** Un écart avec son contexte. */
    public static Occasion ecart(Controle controle, Instant date, Ecart ecart) {
        return new Occasion(controle, date, Verdict.ECART, Optional.of(ecart));
    }
}
