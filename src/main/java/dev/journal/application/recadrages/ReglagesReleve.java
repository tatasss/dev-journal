package dev.journal.application.recadrages;

import dev.journal.domaine.recadrages.Marqueurs;

/** Réglages du relevé lus dans {@code config.properties} (docs/tech/recadrages.md, « Réglages »). */
public record ReglagesReleve(Marqueurs marqueurs) {
}
