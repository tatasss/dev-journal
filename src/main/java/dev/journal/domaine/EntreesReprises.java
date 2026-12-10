package dev.journal.domaine;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * RG-0013 : une entrée reprise d'une session dans une autre (même identifiant) ne compte que dans sa session
 * d'origine.
 */
public final class EntreesReprises {

    /** Session d'origine de chaque identifiant d'entrée, calculée une seule fois par identifiant. */
    private final Map<String, Session> origineParEntree = new HashMap<>();

    /** Entrée la plus ancienne de chaque session, calculée une seule fois par session. */
    private final Map<Session, Instant> entreeLaPlusAncienne = new IdentityHashMap<>();

    private EntreesReprises(List<Session> sessions) {
        Map<String, List<Session>> sessionsParEntree = new HashMap<>();
        for (Session session : sessions) {
            entreeLaPlusAncienne.put(session, entreeLaPlusAncienne(session));
            Stream.concat(session.prompts().stream().map(PromptHumain::idEntree),
                            session.appels().stream().map(AppelModele::idEntree))
                    .flatMap(Optional::stream)
                    .forEach(id -> sessionsParEntree.computeIfAbsent(id, cle -> new ArrayList<>()).add(session));
        }
        sessionsParEntree.forEach((id, candidates) -> origineParEntree.put(id, origine(candidates)));
    }

    /** Les sessions, chaque entrée présente dans plusieurs d'entre elles ne restant que dans sa session d'origine. */
    public static List<Session> attribuer(List<Session> sessions) {
        EntreesReprises reprises = new EntreesReprises(sessions);
        return sessions.stream().map(reprises::sansEntreesDesAutres).toList();
    }

    private Session sansEntreesDesAutres(Session session) {
        return new Session(session.id(), session.repertoireLancement(),
                session.prompts().stream().filter(prompt -> garde(prompt.idEntree(), session)).toList(),
                session.appels().stream().filter(appel -> garde(appel.idEntree(), session)).toList(),
                session.dernierCout(), session.titreDonne(), session.titreGenere(), session.lignesIgnorees(),
                session.issueDe());
    }

    /** Une entrée reste dans la session si elle n'a pas d'identifiant, ou si la session est son origine. */
    private boolean garde(Optional<String> idEntree, Session session) {
        return idEntree.map(origineParEntree::get)
                .map(origine -> origine.id().equals(session.id()))
                .orElse(true);
    }

    /**
     * La session d'origine parmi celles qui contiennent une même entrée : celle qui n'est issue d'aucune autre ;
     * à défaut d'une seule (aucun lien, liens circulaires), celle dont l'entrée la plus ancienne est la plus ancienne,
     * puis celle dont l'identifiant est le plus petit, pour ne pas dépendre de l'ordre de lecture des fichiers.
     */
    private Session origine(List<Session> candidates) {
        List<Session> origines = candidates.stream()
                .filter(session -> candidates.stream().noneMatch(autre -> session.issueDe().contains(autre.id())))
                .toList();
        if (origines.size() == 1) {
            return origines.getFirst();
        }
        return (origines.isEmpty() ? candidates : origines).stream()
                .min(Comparator.comparing((Session session) -> entreeLaPlusAncienne.get(session))
                        .thenComparing(Session::id))
                .orElseThrow();
    }

    private static Instant entreeLaPlusAncienne(Session session) {
        return Stream.concat(session.prompts().stream().map(PromptHumain::horodatage),
                        session.appels().stream().map(AppelModele::horodatage))
                .min(Comparator.naturalOrder())
                .orElse(Instant.MAX);
    }
}
