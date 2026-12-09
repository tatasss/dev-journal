package dev.journal.adaptateur.sortie.markdown;

import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.RapportHebdo;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Rapport hebdomadaire au format markdown. */
public final class MarkdownMiseEnForme implements MiseEnForme {

    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm", Locale.FRENCH);

    @Override
    public String mettreEnForme(RapportHebdo rapport) {
        return "Semaine du " + MOMENT.format(rapport.semaine().debut())
                + " au " + MOMENT.format(rapport.semaine().fin()) + "\n";
    }
}
