package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import java.util.List;

/**
 * conformite-RG-0001 : les sessions qui ont un prompt humain dans la période, comme recadrages-RG-0001 (règle
 * réécrite : {@code SessionsAnalysees} est interne à recadrages, D-0028).
 */
final class SessionsDeLaPeriode {

    private final List<JournalSession> journaux;

    SessionsDeLaPeriode(List<JournalSession> tous, Periode periode, RattachementProjet rattachement) {
        this.journaux = tous.stream().filter(journal -> journal.prompts().stream()
                .anyMatch(prompt -> periode.contient(prompt.horodatage()))).toList();
    }

    List<JournalSession> journaux() {
        return journaux;
    }
}
