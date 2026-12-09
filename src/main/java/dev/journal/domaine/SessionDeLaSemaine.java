package dev.journal.domaine;

/** Une session telle qu'elle apparaît dans le rapport d'une semaine : ses chiffres limités à la semaine (RG-0003). */
public record SessionDeLaSemaine(String id, int prompts, boolean aCheval, Tokens tokens, Cout cout) {

    /** Session dont le coût n'est pas connu ou pas utile. */
    public SessionDeLaSemaine(String id, int prompts, boolean aCheval, Tokens tokens) {
        this(id, prompts, aCheval, tokens, new Cout.NonDisponible());
    }

    /** Session dont les tokens et le coût ne sont pas connus ou pas utiles. */
    public SessionDeLaSemaine(String id, int prompts, boolean aCheval) {
        this(id, prompts, aCheval, Tokens.AUCUN);
    }

    public static SessionDeLaSemaine de(Session session, Semaine semaine) {
        return new SessionDeLaSemaine(session.id(), session.promptsDans(semaine).size(), session.estACheval(semaine),
                session.tokensDans(semaine), session.coutDans(semaine));
    }
}
