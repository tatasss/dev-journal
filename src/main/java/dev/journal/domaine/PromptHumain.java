package dev.journal.domaine;

import java.time.Instant;

/** Message envoyé au modèle par l'utilisateur (RG-0004). */
public record PromptHumain(Instant horodatage) {
}
