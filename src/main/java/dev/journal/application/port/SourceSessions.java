package dev.journal.application.port;

import dev.journal.domaine.Session;
import java.util.List;

/** Sessions principales disponibles sur la machine. */
public interface SourceSessions {

    List<Session> sessions();
}
