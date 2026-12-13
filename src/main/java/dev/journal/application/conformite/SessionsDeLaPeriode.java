package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Reprises;
import java.util.List;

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

    private boolean propreDansLaPeriode(JournalSession journal, Echange.Prompt prompt) {
        return reprises.propre(journal, prompt) && periode.contient(prompt.horodatage());
    }
}
