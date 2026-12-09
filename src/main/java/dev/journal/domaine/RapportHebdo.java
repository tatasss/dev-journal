package dev.journal.domaine;

import java.util.List;

/** Contenu calculé d'un rapport, indépendant de sa mise en forme. */
public record RapportHebdo(Projet projet, Semaine semaine, List<SessionDeLaSemaine> sessions) {

    public RapportHebdo {
        sessions = List.copyOf(sessions);
    }

    /** RG-0005 : total de la semaine, somme des tokens des sessions limités à la semaine. */
    public Tokens tokens() {
        return sessions.stream().map(SessionDeLaSemaine::tokens).reduce(Tokens.AUCUN, Tokens::plus);
    }

    /** RG-0006 : total indicatif de la semaine. */
    public CoutDeLaSemaine cout() {
        return CoutDeLaSemaine.de(sessions.stream().map(SessionDeLaSemaine::cout).toList());
    }

    /** Rapport sans session. */
    public RapportHebdo(Projet projet, Semaine semaine) {
        this(projet, semaine, List.of());
    }
}
