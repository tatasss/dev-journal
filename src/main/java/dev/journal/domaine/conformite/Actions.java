package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Reprises;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * RG-0012 : les actions de chaque session, sans les appels recopiés d'une autre (docs/tech/conformite.md, « Appels
 * recopiés »).
 */
public final class Actions {

    private final Map<JournalConformite, List<Action>> parSession;

    private Actions(Map<JournalConformite, List<Action>> parSession) {
        this.parSession = parSession;
    }

    public static Actions de(List<JournalConformite> journaux) {
        Reprises reprises = Reprises.de(journaux.stream().map(JournalConformite::journal).toList());
        Map<JournalConformite, List<Action>> parSession = new IdentityHashMap<>();
        // Un même id d'appel sous deux ids d'entrée (non observé) : le premier appel propre lu est gardé.
        Set<String> dejaVus = new HashSet<>();
        for (JournalConformite journal : journaux) {
            JournalSession session = journal.journal();
            List<Action> actions = new ArrayList<>();
            session.echanges().stream()
                    .filter(Echange.AppelOutil.class::isInstance).map(Echange.AppelOutil.class::cast)
                    .filter(appel -> reprises.propre(session, appel))
                    .filter(appel -> dejaVus.add(appel.id()))
                    .forEach(appel -> {
                        Optional<Echange.ResultatOutil> resultat = resultatDe(session, appel.id());
                        actions.add(new Action(session.id(), appel, resultat.map(Echange.ResultatOutil::resultat),
                                resultat.map(Echange.ResultatOutil::horodatage), journal.detail(appel.id())));
                    });
            parSession.put(journal, actions);
        }
        return new Actions(parSession);
    }

    /** Les actions d'une session, dans l'ordre du fichier. */
    public List<Action> de(JournalConformite journal) {
        return parSession.getOrDefault(journal, List.of());
    }

    /** Le dernier résultat lu pour l'appel (une interruption suit le résultat qu'elle remplace). */
    private static Optional<Echange.ResultatOutil> resultatDe(JournalSession session, String idAppel) {
        return session.echanges().stream()
                .filter(Echange.ResultatOutil.class::isInstance).map(Echange.ResultatOutil.class::cast)
                .filter(resultat -> resultat.idAppel().equals(idAppel))
                .reduce((premier, second) -> second);
    }
}
