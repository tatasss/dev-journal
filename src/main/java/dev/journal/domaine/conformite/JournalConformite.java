package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.JournalSession;
import java.util.Map;

/**
 * Une session principale lue pour le bilan : son journal d'échanges, lu comme pour recadrages, et le détail de
 * chaque appel d'outil, par id d'appel (D-0028).
 */
public record JournalConformite(JournalSession journal, Map<String, DetailAppel> details) {

    public JournalConformite {
        details = Map.copyOf(details);
    }

    /** Un journal sans détail d'appel. */
    public JournalConformite(JournalSession journal) {
        this(journal, Map.of());
    }

    /** Le détail d'un appel ; rien de lu pour lui : {@link DetailAppel#AUCUN}. */
    public DetailAppel detail(String idAppel) {
        return details.getOrDefault(idAppel, DetailAppel.AUCUN);
    }
}
