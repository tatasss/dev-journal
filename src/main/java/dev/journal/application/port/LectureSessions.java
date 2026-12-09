package dev.journal.application.port;

import dev.journal.domaine.Session;
import java.util.List;

/** Ce que rend la lecture des sessions : celles qui ont pu être lues, et le nombre de fichiers illisibles (RG-0009). */
public record LectureSessions(List<Session> sessions, int fichiersIllisibles) {

    public LectureSessions {
        sessions = List.copyOf(sessions);
    }
}
