package dev.journal.domaine;

import java.util.List;
import java.util.Optional;

/**
 * Contenu calculé d'un rapport, indépendant de sa mise en forme.
 * {@code commits} est vide quand le projet n'est pas un dépôt git (RG-0008) ;
 * {@code fichiersIllisibles} compte les fichiers de session qui n'ont pas pu être lus, tous projets confondus (RG-0009).
 */
public record RapportHebdo(Projet projet, Semaine semaine, List<SessionDeLaSemaine> sessions,
                           Optional<List<Commit>> commits, int fichiersIllisibles) {

    public RapportHebdo {
        sessions = List.copyOf(sessions);
        commits = commits.map(List::copyOf);
    }

    /** Rapport dont tous les fichiers de session ont pu être lus. */
    public RapportHebdo(Projet projet, Semaine semaine, List<SessionDeLaSemaine> sessions,
                        Optional<List<Commit>> commits) {
        this(projet, semaine, sessions, commits, 0);
    }

    /** Rapport d'un projet hors dépôt git. */
    public RapportHebdo(Projet projet, Semaine semaine, List<SessionDeLaSemaine> sessions) {
        this(projet, semaine, sessions, Optional.empty());
    }

    /** RG-0005 : total de la semaine, somme des tokens des sessions limités à la semaine. */
    public Tokens tokens() {
        return sessions.stream().map(SessionDeLaSemaine::tokens).reduce(Tokens.AUCUN, Tokens::plus);
    }

    /** RG-0006 : total indicatif de la semaine. */
    public CoutDeLaSemaine cout() {
        return CoutDeLaSemaine.de(sessions.stream().map(SessionDeLaSemaine::cout).toList());
    }

    /** RG-0009 : lignes ignorées dans les sessions du rapport. */
    public int lignesIgnorees() {
        return sessions.stream().mapToInt(SessionDeLaSemaine::lignesIgnorees).sum();
    }

    /** Rapport sans session. */
    public RapportHebdo(Projet projet, Semaine semaine) {
        this(projet, semaine, List.of());
    }
}
