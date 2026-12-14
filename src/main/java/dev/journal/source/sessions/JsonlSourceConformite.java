package dev.journal.source.sessions;

import dev.journal.application.conformite.port.LectureConformite;
import dev.journal.application.conformite.port.SourceConformite;
import dev.journal.domaine.conformite.JournalConformite;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Sessions principales lues pour le bilan de conformité (docs/tech/conformite.md, « Lecture ») : le journal
 * d'échanges de recadrages, par {@link LectureJournal} inchangée (D-0028), et le détail des appels, par
 * {@link LectureDetails}, dans un seul parcours du fichier.
 */
public final class JsonlSourceConformite implements SourceConformite {

    private final Path dossierSessions;

    public JsonlSourceConformite(Path dossierSessions) {
        this.dossierSessions = dossierSessions;
    }

    @Override
    public LectureConformite lire() {
        LectureJsonl.Lus<JournalConformite> lus = LectureJsonl.lireDossier(dossierSessions, JsonlSourceConformite::lire);
        return new LectureConformite(lus.elements(), lus.illisibles());
    }

    /** Le journal du fichier ; vide si le fichier ne peut pas être lu du tout (RG-0016). */
    private static Optional<JournalConformite> lire(Path fichier) {
        LectureJournal lecture = new LectureJournal(fichier);
        LectureDetails details = new LectureDetails();
        try {
            int ignorees = LectureJsonl.parcourir(fichier, lue -> {
                lecture.lire(lue);
                details.lire(lue);
            });
            return Optional.of(new JournalConformite(lecture.journal(ignorees), details.details()));
        } catch (IOException e) {
            // RG-0016 : fichier verrouillé ou interdit, sauté sans faire échouer la lecture des autres.
            return Optional.empty();
        }
    }
}
