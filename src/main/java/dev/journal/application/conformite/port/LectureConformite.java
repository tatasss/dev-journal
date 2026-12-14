package dev.journal.application.conformite.port;

import dev.journal.domaine.conformite.JournalConformite;
import java.util.List;

/** Ce que rend la lecture des sessions pour le bilan : les journaux lisibles et le nombre de fichiers illisibles. */
public record LectureConformite(List<JournalConformite> journaux, int fichiersIllisibles) {

    public LectureConformite {
        journaux = List.copyOf(journaux);
    }
}
