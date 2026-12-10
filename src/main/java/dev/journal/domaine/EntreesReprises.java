package dev.journal.domaine;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * RG-0013 : une entrée reprise d'une session dans une autre (même identifiant) ne compte que dans sa session
 * d'origine.
 */
public final class EntreesReprises {

    /** Ce que la règle regarde d'une session : son identifiant, les sessions dont elle est issue, ses entrées. */
    public record Candidate(String id, Set<String> issueDe, List<Entree> entrees) {

        /** Horodatage de l'entrée la plus ancienne ; {@link Instant#MAX} sans entrée. */
        public Instant entreeLaPlusAncienne() {
            return entrees.stream().map(Entree::horodatage).min(Comparator.naturalOrder()).orElse(Instant.MAX);
        }
    }

    /** Une entrée horodatée, avec son identifiant s'il est connu. */
    public record Entree(Optional<String> id, Instant horodatage) {
    }

    private EntreesReprises() {
    }

    /** Les sessions, chaque entrée présente dans plusieurs d'entre elles ne restant que dans sa session d'origine. */
    public static List<Session> attribuer(List<Session> sessions) {
        Map<String, String> origines = origines(sessions.stream().map(EntreesReprises::candidate).toList());
        return sessions.stream().map(session -> session.avecEntrees(
                session.prompts().stream().filter(prompt -> garde(origines, prompt.idEntree(), session.id())).toList(),
                session.appels().stream().filter(appel -> garde(origines, appel.idEntree(), session.id())).toList()))
                .toList();
    }

    /** Session d'origine (son identifiant) de chaque identifiant d'entrée présent dans les candidates. */
    public static Map<String, String> origines(List<Candidate> candidates) {
        Map<String, List<Candidate>> candidatesParEntree = new HashMap<>();
        for (Candidate candidate : candidates) {
            candidate.entrees().stream().map(Entree::id).flatMap(Optional::stream)
                    .forEach(id -> candidatesParEntree.computeIfAbsent(id, cle -> new ArrayList<>()).add(candidate));
        }
        Map<Candidate, Instant> anciennetes = new HashMap<>();
        Map<String, String> origines = new HashMap<>();
        candidatesParEntree.forEach((id, avecEntree) -> origines.put(id, origine(avecEntree, anciennetes).id()));
        return origines;
    }

    /** Une entrée reste dans la session si elle n'a pas d'identifiant, ou si la session est son origine. */
    private static boolean garde(Map<String, String> origines, Optional<String> idEntree, String idSession) {
        return idEntree.map(origines::get).map(idSession::equals).orElse(true);
    }

    private static Candidate candidate(Session session) {
        return new Candidate(session.id(), session.issueDe(), Stream.concat(
                        session.prompts().stream().map(prompt -> new Entree(prompt.idEntree(), prompt.horodatage())),
                        session.appels().stream().map(appel -> new Entree(appel.idEntree(), appel.horodatage())))
                .toList());
    }

    /**
     * La session d'origine parmi celles qui contiennent une même entrée : celle qui n'est issue d'aucune autre ;
     * à défaut d'une seule (aucun lien, liens circulaires), celle dont l'entrée la plus ancienne est la plus ancienne,
     * puis celle dont l'identifiant est le plus petit, pour ne pas dépendre de l'ordre de lecture des fichiers.
     */
    private static Candidate origine(List<Candidate> candidates, Map<Candidate, Instant> anciennetes) {
        List<Candidate> origines = candidates.stream()
                .filter(session -> candidates.stream().noneMatch(autre -> session.issueDe().contains(autre.id())))
                .toList();
        if (origines.size() == 1) {
            return origines.getFirst();
        }
        return (origines.isEmpty() ? candidates : origines).stream()
                .min(Comparator.comparing((Candidate session) ->
                                anciennetes.computeIfAbsent(session, Candidate::entreeLaPlusAncienne))
                        .thenComparing(Candidate::id))
                .orElseThrow();
    }
}
