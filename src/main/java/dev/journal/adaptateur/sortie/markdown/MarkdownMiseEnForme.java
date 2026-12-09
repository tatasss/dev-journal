package dev.journal.adaptateur.sortie.markdown;

import dev.journal.application.port.MiseEnForme;
import dev.journal.domaine.Commit;
import dev.journal.domaine.Cout;
import dev.journal.domaine.CoutDeLaSemaine;
import dev.journal.domaine.RapportHebdo;
import dev.journal.domaine.SessionDeLaSemaine;
import dev.journal.domaine.Tokens;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Rapport hebdomadaire au format markdown (format : docs/tech/rapportHebdo.md). */
public final class MarkdownMiseEnForme implements MiseEnForme {

    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm", Locale.FRENCH);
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
            texte.append("- ").append(session.titre())
                    .append(" : ").append(session.prompts())
                    .append(session.prompts() == 1 ? " prompt humain" : " prompts humains")
                    .append(session.aCheval() ? ", à cheval" : "")
                    .append(" — tokens : ").append(nombre(session.tokens().entree())).append(" en entrée, ")
                    .append(nombre(session.tokens().sortie())).append(" en sortie, ")
                    .append(nombre(session.tokens().lusCache())).append(" lus du cache, ")
                    .append(nombre(session.tokens().ecritsCache())).append(" écrits dans le cache")
                    .append(" — coût : ").append(cout(session.cout())).append("\n");
        }
        Tokens tokens = rapport.tokens();
        texte.append("\n## Tokens de la semaine\n\n")
                .append("- ").append(nombre(tokens.entree())).append(" en entrée\n")
                .append("- ").append(nombre(tokens.sortie())).append(" en sortie\n")
                .append("- ").append(nombre(tokens.lusCache())).append(" lus du cache\n")
                .append("- ").append(nombre(tokens.ecritsCache())).append(" écrits dans le cache\n");
        CoutDeLaSemaine cout = rapport.cout();
        texte.append("\n## Coût indicatif de la semaine\n\n")
                .append(cout.montant().map(MarkdownMiseEnForme::montant).orElse("non disponible"))
                .append(", calculé sur ").append(cout.retenues())
                .append(cout.retenues() <= 1 ? " session" : " sessions").append(" sur ").append(cout.sessions())
                .append(cout.montant().isPresent() ? " (équivalent tarif API, pas une dépense réelle)" : "")
                .append("\n");
        commits(rapport, texte);
        lignesIgnorees(rapport.lignesIgnorees(), texte);
        fichiersIllisibles(rapport.fichiersIllisibles(), texte);
        return texte.toString();
    }

    /** RG-0009 : fichiers de session illisibles, tous projets confondus ; rien s'il n'y en a aucun. */
    private static void fichiersIllisibles(int fichiersIllisibles, StringBuilder texte) {
        if (fichiersIllisibles == 1) {
            texte.append("1 fichier de session illisible\n");
        } else if (fichiersIllisibles > 1) {
            texte.append(fichiersIllisibles).append(" fichiers de session illisibles\n");
        }
    }

    /** RG-0009 : lignes ignorées dans les sessions du rapport. */
    private static void lignesIgnorees(int lignesIgnorees, StringBuilder texte) {
        texte.append("\n## Lecture des sessions\n\n");
        if (lignesIgnorees == 0) {
            texte.append("aucune ligne ignorée\n");
        } else if (lignesIgnorees == 1) {
            texte.append("1 ligne ignorée (illisible ou d'un format inconnu)\n");
        } else {
            texte.append(lignesIgnorees).append(" lignes ignorées (illisibles ou d'un format inconnu)\n");
        }
    }

    /** RG-0008 : {@code - <hash> · <date d'auteur> · <première ligne>[ (merge)]}. */
    private static void commits(RapportHebdo rapport, StringBuilder texte) {
        if (rapport.commits().isEmpty()) {
            texte.append("\n## Commits\n\npas de dépôt git\n");
            return;
        }
        List<Commit> commits = rapport.commits().get();
        texte.append("\n## Commits (").append(commits.size()).append(")\n\n");
        if (commits.isEmpty()) {
            texte.append("Aucun commit cette semaine.\n");
        }
        ZoneId zone = rapport.semaine().fin().getZone();
        for (Commit commit : commits) {
            texte.append("- ").append(commit.hashCourt())
                    .append(" · ").append(MOMENT.format(commit.dateAuteur().atZone(zone)))
                    .append(" · ").append(commit.sujet())
                    .append(commit.merge() ? " (merge)" : "").append("\n");
        }
    }

    private static String cout(Cout cout) {
        return switch (cout) {
            case Cout.Connu(BigDecimal montant) -> montant(montant);
            case Cout.NonDisponible() -> "non disponible";
            case Cout.NonRepartissable() -> "non répartissable";
        };
    }

    /** Montant en dollars, arrondi au centime à l'affichage seulement (format : docs/tech/rapportHebdo.md). */
    private static String montant(BigDecimal valeur) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        symboles.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.00", symboles);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(valeur) + " $";
    }

    /** Chiffres groupés par trois, séparés par une espace ordinaire (format : docs/tech/rapportHebdo.md). */
    private static String nombre(long valeur) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0", symboles).format(valeur);
    }
}
