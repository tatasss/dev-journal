package dev.journal.application.recadrages.port;

import dev.journal.domaine.recadrages.JournalSession;
import java.util.List;

/** Ce que rend la lecture des sessions en journaux : ceux qui ont pu être lus, et le nombre de fichiers illisibles. */
public record LectureJournaux(List<JournalSession> journaux, int fichiersIllisibles) {

    public LectureJournaux {
        journaux = List.copyOf(journaux);
    }
}
