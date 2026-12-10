package dev.journal.domaine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * RG-0013 : une entrée reprise d'une session dans une autre (même identifiant) ne compte que dans sa session
 * d'origine.
 */
public final class EntreesReprises {

    private EntreesReprises() {
    }

    /** Les sessions, chaque entrée présente dans plusieurs d'entre elles ne restant que dans sa session d'origine. */
    public static List<Session> attribuer(List<Session> sessions) {
        Map<String, List<Session>> sessionsParEntree = new HashMap<>();
        for (Session session : sessions) {
            for (PromptHumain prompt : session.prompts()) {
                prompt.idEntree().ifPresent(id -> sessionsParEntree.computeIfAbsent(id, cle -> new ArrayList<>()).add(session));
            }
        }
        return sessions.stream().map(session -> new Session(session.id(), session.repertoireLancement(),
                session.prompts().stream()
                        .filter(prompt -> prompt.idEntree().flatMap(id -> origine(sessionsParEntree.get(id)))
                                .map(origine -> origine.id().equals(session.id())).orElse(true))
                        .toList(),
                session.appels(), session.dernierCout(), session.titreDonne(), session.titreGenere(),
                session.lignesIgnorees(), session.issueDe())).toList();
    }

    /** La session d'origine parmi celles qui contiennent une même entrée : celle qui n'est issue d'aucune autre. */
    private static Optional<Session> origine(List<Session> candidates) {
        List<Session> origines = candidates.stream()
                .filter(session -> candidates.stream().noneMatch(autre -> session.issueDe().contains(autre.id())))
                .toList();
        return origines.size() == 1 ? Optional.of(origines.getFirst()) : Optional.empty();
    }
}
