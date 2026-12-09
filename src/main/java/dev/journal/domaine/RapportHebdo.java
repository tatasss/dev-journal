package dev.journal.domaine;

import java.util.List;

/** Contenu calculé d'un rapport, indépendant de sa mise en forme. */
public record RapportHebdo(Projet projet, Semaine semaine, List<SessionDeLaSemaine> sessions) {

    public RapportHebdo {
        sessions = List.copyOf(sessions);
    }

    /** Rapport sans session. */
    public RapportHebdo(Projet projet, Semaine semaine) {
        this(projet, semaine, List.of());
    }
}
