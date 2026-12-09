package dev.journal.adaptateur.sortie.markdown;

import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.SessionDeLaSemaine;
import dev.journal.domaine.Tokens;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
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
                    .append(session.aCheval() ? ", à cheval" : "")
                    .append(" — tokens : ").append(nombre(session.tokens().entree())).append(" en entrée, ")
                    .append(nombre(session.tokens().sortie())).append(" en sortie, ")
                    .append(nombre(session.tokens().lusCache())).append(" lus du cache, ")
                    .append(nombre(session.tokens().ecritsCache())).append(" écrits dans le cache\n");
        }
        Tokens tokens = rapport.tokens();
        texte.append("\n## Tokens de la semaine\n\n")
                .append("- ").append(nombre(tokens.entree())).append(" en entrée\n")
                .append("- ").append(nombre(tokens.sortie())).append(" en sortie\n")
                .append("- ").append(nombre(tokens.lusCache())).append(" lus du cache\n")
                .append("- ").append(nombre(tokens.ecritsCache())).append(" écrits dans le cache\n");
        return texte.toString();
    }

    /** Chiffres groupés par trois, séparés par une espace ordinaire (format : docs/tech/rapportHebdo.md). */
    private static String nombre(long valeur) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0", symboles).format(valeur);
    }
}
