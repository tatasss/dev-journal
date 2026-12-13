package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.JournalSession;

/** Une session principale lue pour le bilan : son journal d'échanges, lu comme pour recadrages (D-0028). */
public record JournalConformite(JournalSession journal) {
}
