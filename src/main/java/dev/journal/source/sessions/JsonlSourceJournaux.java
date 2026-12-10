package dev.journal.source.sessions;

import dev.journal.application.recadrages.port.LectureJournaux;
import dev.journal.application.recadrages.port.SourceJournaux;
import dev.journal.domaine.recadrages.JournalSession;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Sessions principales lues comme des suites d'échanges pour le relevé des recadrages (format :
 * docs/tech/recadrages.md, « Lecture »). Ce qui est commun avec rapportHebdo est dans {@link LectureJsonl} ; la
 * lecture d'un fichier est dans {@link LectureJournal}, celle d'un résultat d'outil dans {@link LectureResultat}.
 */
public final class JsonlSourceJournaux implements SourceJournaux {

    private final Path dossierSessions;

    public JsonlSourceJournaux(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public LectureJournaux journaux() {
        LectureJsonl.Lus<JournalSession> lus = LectureJsonl.lireDossier(dossierSessions, JsonlSourceJournaux::lire);
        return new LectureJournaux(lus.elements(), lus.illisibles());
    }

    /** Le journal du fichier ; vide si le fichier ne peut pas être lu du tout (RG-0012). */
    private static Optional<JournalSession> lire(Path fichier) {
        LectureJournal lecture = new LectureJournal(fichier);
        try {
            return Optional.of(lecture.journal(LectureJsonl.parcourir(fichier, lecture::lire)));
        } catch (IOException e) {
            // RG-0012 : fichier verrouillé ou interdit, sauté sans faire échouer la lecture des autres.
            return Optional.empty();
        }
    }
}
