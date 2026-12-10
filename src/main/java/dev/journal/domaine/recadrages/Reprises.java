package dev.journal.domaine.recadrages;

import dev.journal.domaine.EntreesReprises;
import java.util.List;
import java.util.Map;

/**
 * RG-0007 : une entrée recopiée dans plusieurs journaux n'appartient qu'à sa session d'origine, selon la règle de
 * rapportHebdo-RG-0013 ({@link EntreesReprises}).
 */
public final class Reprises {

    /** Session d'origine (son identifiant) de chaque identifiant d'entrée. */
    private final Map<String, String> origines;

    private Reprises(Map<String, String> origines) {
        this.origines = origines;
    }

    public static Reprises de(List<JournalSession> journaux) {
        return new Reprises(EntreesReprises.origines(journaux.stream()
                .map(journal -> new EntreesReprises.Candidate(journal.id(), journal.issueDe(),
                        journal.echanges().stream()
                                .map(echange -> new EntreesReprises.Entree(echange.idEntree(), echange.horodatage()))
                                .toList()))
                .toList()));
    }

    /** Un échange est propre au journal s'il n'a pas d'identifiant, ou si le journal est son origine. */
    public boolean propre(JournalSession journal, Echange echange) {
        return echange.idEntree().map(origines::get).map(journal.id()::equals).orElse(true);
    }

    /** Le journal « recopie » si au moins une de ses entrées a pour origine une autre session (RG-0002-CA-05). */
    public boolean recopie(JournalSession journal) {
        return journal.echanges().stream().anyMatch(echange -> !propre(journal, echange));
    }
}
