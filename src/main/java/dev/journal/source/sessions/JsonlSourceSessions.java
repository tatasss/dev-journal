package dev.journal.source.sessions;

import dev.journal.application.port.LectureSessions;
import dev.journal.application.port.SourceSessions;
import dev.journal.domaine.Session;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Sessions principales lues dans {@code ~/.claude/projects/<dossier>/<id>.jsonl}.
 * Toute la traduction du format (docs/session-format.md) reste ici, dans {@link LectureSession} et dans
 * {@link LectureJsonl}.
 */
public final class JsonlSourceSessions implements SourceSessions {

    private final Path dossierSessions;

    public JsonlSourceSessions(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public LectureSessions sessions() {
        LectureJsonl.Lus<Session> lues = LectureJsonl.lireDossier(dossierSessions, JsonlSourceSessions::lire);
        return new LectureSessions(lues.elements(), lues.illisibles());
    }

    /** La session du fichier ; vide si le fichier ne peut pas être lu du tout (RG-0009). */
    private static Optional<Session> lire(Path fichier) {
        LectureSession lecture = new LectureSession(LectureJsonl.idSession(fichier));
        try {
            return Optional.of(lecture.session(LectureJsonl.parcourir(fichier, lecture::lire)));
        } catch (IOException e) {
            // RG-0009 : fichier verrouillé ou interdit, sauté sans faire échouer la lecture des autres.
            return Optional.empty();
        }
    }
}
