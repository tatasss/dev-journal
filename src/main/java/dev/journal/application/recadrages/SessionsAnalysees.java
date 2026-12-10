package dev.journal.application.recadrages;

import dev.journal.application.RattachementProjet;
import dev.journal.domaine.Projet;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Reprises;
import dev.journal.domaine.recadrages.SessionCitee;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RG-0001 : les sessions qui ont un prompt humain propre dans la période, chacune avec son projet. RG-0007 : seuls
 * les prompts propres à la session comptent, pas ceux qu'elle a recopiés d'une autre.
 */
final class SessionsAnalysees {

    private final List<JournalSession> journaux;
    private final Reprises reprises;
    private final Periode periode;
    /** rapportHebdo-RG-0002 : le projet de chaque session analysée, calculé une fois (un appel git chacun). */
    private final Map<JournalSession, Optional<Projet>> projets = new IdentityHashMap<>();

    SessionsAnalysees(List<JournalSession> tous, Periode periode, RattachementProjet rattachement) {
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

    Reprises reprises() {
        return reprises;
    }

    Optional<Projet> projet(JournalSession journal) {
        return projets.get(journal);
    }

    Set<Projet> projets() {
        return projets.values().stream().flatMap(Optional::stream).collect(Collectors.toSet());
    }

    /** RG-0012 : lignes ignorées des sessions analysées seulement. */
    int lignesIgnorees() {
        return journaux.stream().mapToInt(JournalSession::lignesIgnorees).sum();
    }

    /** RG-0006 : les prompts propres de la période, seuls comparés. */
    List<InstructionsRepetees.Candidat> promptsDeLaPeriode() {
        return journaux.stream().flatMap(journal -> journal.prompts().stream()
                        .filter(prompt -> propreDansLaPeriode(journal, prompt))
                        .map(prompt -> new InstructionsRepetees.Candidat(journal.id(), prompt)))
                .toList();
    }

    /** RG-0001 : le plus ancien prompt humain des sessions analysées, pour voir si la période est couverte. */
    Optional<Instant> plusAncienPrompt() {
        return journaux.stream().flatMap(journal -> journal.prompts().stream()).map(Echange.Prompt::horodatage)
                .min(Comparator.naturalOrder());
    }

    /** RG-0010 : le titre affiché et le projet de chaque session analysée. */
    Map<String, SessionCitee> sessionsCitees() {
        Map<String, SessionCitee> sessions = new HashMap<>();
        journaux.forEach(journal -> sessions.put(journal.id(),
                new SessionCitee(journal.titreAffiche(), projets.get(journal))));
        return sessions;
    }

    /** RG-0009 : le projet de chaque session analysée, pour compter les projets d'un motif. */
    Map<String, Projet> projetsDesSessions() {
        Map<String, Projet> parSession = new HashMap<>();
        journaux.forEach(journal -> projets.get(journal).ifPresent(projet -> parSession.put(journal.id(), projet)));
        return parSession;
    }

    private boolean propreDansLaPeriode(JournalSession journal, Echange.Prompt prompt) {
        return reprises.propre(journal, prompt) && periode.contient(prompt.horodatage());
    }
}
