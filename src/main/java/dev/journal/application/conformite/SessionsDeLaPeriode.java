package dev.journal.application.conformite;

import dev.journal.application.RattachementProjet;
import dev.journal.domaine.Projet;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Reprises;
import java.time.Instant;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * conformite-RG-0001 : les sessions qui ont un prompt humain propre dans la période, chacune avec son projet, comme
 * recadrages-RG-0001 (règle réécrite : {@code SessionsAnalysees} est interne à recadrages, D-0028). RG-0012 : un
 * prompt recopié d'une autre session ne compte pas.
 */
final class SessionsDeLaPeriode {

    private final List<JournalSession> journaux;
    private final Reprises reprises;
    private final Periode periode;
    /** RG-0002 : le projet de chaque session analysée, calculé une fois (des appels git chacun). */
    private final Map<JournalSession, Optional<Projet>> projets = new IdentityHashMap<>();

    SessionsDeLaPeriode(List<JournalSession> tous, Periode periode, RattachementProjet rattachement) {
        this.reprises = Reprises.de(tous);
        this.periode = periode;
        this.journaux = tous.stream().filter(journal -> journal.prompts().stream()
                .anyMatch(prompt -> propreDansLaPeriode(journal, prompt))).toList();
        journaux.forEach(journal -> projets.put(journal, journal.repertoireLancement()
                .map(rattachement::projetDesigne)));
    }

    List<JournalSession> journaux() {
        return journaux;
    }

    Optional<Projet> projet(JournalSession journal) {
        return projets.get(journal);
    }

    Set<Projet> projets() {
        return projets.values().stream().flatMap(Optional::stream).collect(Collectors.toSet());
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
