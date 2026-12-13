package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Reprises;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * conformite-RG-0001 : les sessions qui ont un prompt humain propre dans la période, comme recadrages-RG-0001 (règle
 * réécrite : {@code SessionsAnalysees} est interne à recadrages, D-0028). RG-0012 : un prompt recopié d'une autre
 * session ne compte pas.
 */
final class SessionsDeLaPeriode {

    private final List<JournalSession> journaux;
    private final Reprises reprises;
    private final Periode periode;

    SessionsDeLaPeriode(List<JournalSession> tous, Periode periode, RattachementProjet rattachement) {
        this.reprises = Reprises.de(tous);
        this.periode = periode;
        this.journaux = tous.stream().filter(journal -> journal.prompts().stream()
                .anyMatch(prompt -> propreDansLaPeriode(journal, prompt))).toList();
    }

    List<JournalSession> journaux() {
        return journaux;
    }

    /** RG-0001 : le plus ancien prompt humain des sessions analysées, pour voir si la période est couverte. */
    Optional<Instant> plusAncienPrompt() {
        return journaux.stream().flatMap(journal -> journal.prompts().stream()).map(Echange.Prompt::horodatage)
                .min(Comparator.naturalOrder());
    }

    private boolean propreDansLaPeriode(JournalSession journal, Echange.Prompt prompt) {
        return reprises.propre(journal, prompt) && periode.contient(prompt.horodatage());
    }
}
