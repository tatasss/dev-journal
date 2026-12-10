package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.compte;

import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Occurrence;
import dev.journal.domaine.recadrages.Recurrence;
import dev.journal.domaine.recadrages.Releve;
import dev.journal.domaine.recadrages.RevertDuProjet;
import dev.journal.domaine.recadrages.Signal;

/** RG-0009 : ce qui désigne un motif, dans la synthèse comme dans sa section. */
final class Libelles {

    private final Releve releve;
    private final Textes textes;

    Libelles(Releve releve, Textes textes) {
        this.releve = releve;
        this.textes = textes;
    }

    /** Le libellé d'un motif, masqué (RG-0015) : le texte de sa première trace, ou sa clé de regroupement. */
    String libelle(MotifMesure mesure) {
        return switch (mesure.motif().traces().getFirst()) {
            case Occurrence occurrence -> libelle(occurrence.signal(), mesure.motif().cle());
            case RevertDuProjet revert -> entreGuillemets(revert.revert().commit().commit().sujet());
            case InstructionsRepetees.Candidat candidat -> entreGuillemets(candidat.prompt().texte());
        };
    }

    /** Titre de la section d'un motif : {@code libellé — 3 occurrences, 3 sessions, 1 semaine, portée}. */
    String titre(MotifMesure mesure) {
        Recurrence recurrence = mesure.recurrence();
        return libelle(mesure) + " — " + compte(recurrence.occurrences(), "occurrence") + ", "
                + compte(recurrence.sessions(), "session") + ", " + compte(recurrence.semaines(), "semaine") + ", "
                + recurrence.portee(releve.nomsDesProjets());
    }

    /** Synthèse : {@code 3 sessions, 3 occurrences, plusieurs projets (dev-journal, emploie)}. */
    String recurrence(MotifMesure mesure) {
        return compte(mesure.recurrence().sessions(), "session") + ", "
                + compte(mesure.recurrence().occurrences(), "occurrence") + ", "
                + mesure.recurrence().portee(releve.nomsDesProjets());
    }

    private String libelle(Signal signal, String cle) {
        return switch (signal) {
            case Signal.Recadrage recadrage -> entreGuillemets(recadrage.prompt());
            case Signal.Interruption interruption -> textes.pendant(interruption);
            case Signal.Refus _, Signal.ErreurOutil _, Signal.CommandeEnEchec _ -> textes.masque(cle);
        };
    }

    private String entreGuillemets(String texte) {
        return "« " + textes.masque(texte) + " »";
    }
}
