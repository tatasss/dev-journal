package dev.journal.domaine.recadrages;

import java.time.Instant;

/** Un signal relevé à un moment et à un endroit précis d'une session (glossaire : Occurrence). */
public record Occurrence(Categorie categorie, String session, Instant horodatage, Position position, Signal signal) {
}
