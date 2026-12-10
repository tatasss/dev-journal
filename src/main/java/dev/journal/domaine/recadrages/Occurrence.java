package dev.journal.domaine.recadrages;

import java.time.Instant;
import java.util.Optional;

/** Un signal relevé à un moment et à un endroit précis d'une session (glossaire : Occurrence). */
public record Occurrence(Categorie categorie, String session, Instant horodatage, Position position, Signal signal)
        implements Trace {

    @Override
    public Optional<String> idSession() {
        return Optional.of(session);
    }

    @Override
    public Instant moment() {
        return horodatage;
    }
}
