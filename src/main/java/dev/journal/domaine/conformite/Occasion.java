package dev.journal.domaine.conformite;

import java.time.Instant;

/** Une situation où un contrôle s'applique, datée, avec son verdict (vocabulaire de la fiche). */
public record Occasion(Controle controle, Instant date, Verdict verdict) {
}
