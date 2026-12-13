package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.aucunOuCompte;
import static dev.journal.persistance.markdown.Nombres.compte;

import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.recadrages.Masquage;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.Semaine;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** conformite-RG-0014 : le bilan de conformité en markdown (format : docs/tech/conformite.md). */
public final class MarkdownBilan implements MiseEnFormeBilan {

    @Override
    public String mettreEnForme(Bilan bilan) {
        String entete = entete(bilan);
        StringBuilder suite = new StringBuilder("\n## Synthèse\n\n").append(synthese(bilan)).append('\n');
        for (Controle controle : Controle.values()) {
            suite.append("## ").append(controle).append(' ').append(controle.nom()).append("\n\n");
        }
        // Comme recadrages-RG-0015 : la ligne de masquage compte les masques de tout le bilan.
        return entete + ModeDEmploi.masquage(masques(entete + suite)) + suite;
    }

    /** Le titre, puis la période, les sessions et projets, le plus ancien prompt et la lecture. */
    private static String entete(Bilan bilan) {
        Periode periode = bilan.periode();
        long semaines = ChronoUnit.WEEKS.between(periode.debut(), periode.fin());
        return "# Bilan de conformité — " + compte(semaines, "semaine") + " se terminant le "
                + periode.fin().toLocalDate() + "\n\n"
                + "## Mode d'emploi\n\n"
                + "Ce bilan compte, pour chaque contrôle, les occasions où une règle s'applique et les écarts. "
                + "Il ne juge pas.\n"
                + "Période : du " + Textes.moment(periode.debut().toLocalDateTime()) + " au "
                + Textes.moment(periode.fin().toLocalDateTime()) + ". "
                + compte(bilan.sessionsAnalysees(), "session") + ", " + compte(bilan.projetsAnalyses(), "projet")
                + ".\n"
                + "Plus ancien prompt humain trouvé : " + bilan.plusAncienPrompt()
                .map(instant -> Textes.moment(LocalDateTime.ofInstant(instant, periode.fin().getZone())))
                .orElse("aucun") + ".\n"
                + "Lecture : " + aucunOuCompte(bilan.lignesIgnorees(), "aucune ligne ignorée", "ligne ignorée",
                "lignes ignorées") + ", " + aucunOuCompte(bilan.fichiersIllisibles(), "aucun fichier illisible",
                "fichier illisible", "fichiers illisibles") + ".\n";
    }

    /** RG-0014 : une ligne par contrôle, une colonne par semaine, puis la période. */
    private static String synthese(Bilan bilan) {
        List<Semaine> semaines = bilan.semaines();
        StringBuilder texte = new StringBuilder("| Contrôle |");
        semaines.forEach(semaine -> texte.append(" S. au ").append(semaine.fin().toLocalDate()).append(" |"));
        texte.append(" Période |\n|").append(" --- |".repeat(semaines.size() + 2)).append('\n');
        for (Controle controle : Controle.values()) {
            texte.append("| ").append(controle).append(' ').append(controle.nom()).append(" |")
                    .append("  |".repeat(semaines.size() + 1)).append('\n');
        }
        return texte.toString();
    }

    private static long masques(String texte) {
        long masques = 0;
        for (int i = texte.indexOf(Masquage.MASQUE); i >= 0; i = texte.indexOf(Masquage.MASQUE, i + 1)) {
            masques++;
        }
        return masques;
    }
}
