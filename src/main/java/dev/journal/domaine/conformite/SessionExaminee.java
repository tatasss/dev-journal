package dev.journal.domaine.conformite;

import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * D-0029 : ce qu'on sait d'une session analysée, déjà résolu par l'application (git, rattachement) : son projet, la
 * session citée par ses écarts, ses actions, ses commits de session, la racine de sa copie de travail et ses lignes
 * ignorées.
 */
public record SessionExaminee(Optional<Projet> projet, Ecart.SessionCitee session, List<Action> actions,
                              List<CommitsDeSession.CommitDeSession> commitsDeSession, Optional<Path> racine,
                              int lignesIgnorees) {

    public SessionExaminee {
        actions = List.copyOf(actions);
        commitsDeSession = List.copyOf(commitsDeSession);
    }
}
