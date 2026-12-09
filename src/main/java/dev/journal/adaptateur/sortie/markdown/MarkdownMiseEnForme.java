package dev.journal.adaptateur.sortie.markdown;

import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.SessionDeLaSemaine;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Rapport hebdomadaire au format markdown (format : docs/tech/rapportHebdo.md). */
public final class MarkdownMiseEnForme implements MiseEnForme {

    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm", Locale.FRENCH);
    /** Titre de secours de RG-0007, en attendant les titres de session. */
    private static final int ID_COURT = 8;

    @Override
    public String mettreEnForme(RapportHebdo rapport) {
        StringBuilder texte = new StringBuilder()
                .append("Semaine du ").append(MOMENT.format(rapport.semaine().debut()))
                .append(" au ").append(MOMENT.format(rapport.semaine().fin())).append("\n\n")
                .append("## Sessions (").append(rapport.sessions().size()).append(")\n\n");
        if (rapport.sessions().isEmpty()) {
            texte.append("Aucune session cette semaine.\n");
        }
        for (SessionDeLaSemaine session : rapport.sessions()) {
            texte.append("- ").append(session.id(), 0, ID_COURT)
                    .append(" : ").append(session.prompts())
                    .append(session.prompts() == 1 ? " prompt humain" : " prompts humains")
                    .append(session.aCheval() ? ", à cheval" : "").append("\n");
        }
        return texte.toString();
    }
}
