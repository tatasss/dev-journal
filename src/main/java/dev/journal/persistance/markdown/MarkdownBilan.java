package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.aucunOuCompte;
import static dev.journal.persistance.markdown.Nombres.compte;
import static dev.journal.persistance.markdown.Nombres.nombre;

import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Taux;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.Masquage;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.Semaine;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** conformite-RG-0014 : le bilan de conformité en markdown (format : docs/tech/conformite.md). */
public final class MarkdownBilan implements MiseEnFormeBilan {

    /** RG-0003 : jamais 0 % ni 100 % sans occasion déterminée. */
    private static final String SANS_OCCASION = "sans occasion";
    private static final String CASE_DU_TABLEAU =
            "Case du tableau : taux de respect · écarts / occasions (indéterminées).\n";

    /** RG-0013 : la limite des textes cités, celle des extraits de recadrages. */
    private final LimitesExtrait limites;

    public MarkdownBilan(LimitesExtrait limites) {
        this.limites = limites;
    }

    /** Avec les limites par défaut de recadrages. */
    public MarkdownBilan() {
        this(LimitesExtrait.PAR_DEFAUT);
    }

    @Override
    public String mettreEnForme(Bilan bilan) {
        String entete = entete(bilan);
        StringBuilder suite = new StringBuilder("\n## Synthèse\n\n").append(synthese(bilan)).append('\n');
        for (Controle controle : Controle.values()) {
            suite.append("## ").append(controle).append(' ').append(controle.nom()).append("\n\n")
                    .append(section(bilan, controle));
        }
        // Comme recadrages-RG-0015 : la ligne de masquage compte les masques de tout le bilan.
        return entete + ModeDEmploi.masquage(masques(entete + suite)) + CASE_DU_TABLEAU
                + ControlesDuBilan.controles(bilan.portee(), bilan.reglages()) + suite;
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
                "fichier illisible", "fichiers illisibles") + ".\n"
                + "Détection mécanique : faux positifs possibles, à écarter à la lecture.\n";
    }

    /** RG-0014 : une ligne par contrôle, une colonne par semaine, puis la période. */
    private static String synthese(Bilan bilan) {
        List<Semaine> semaines = bilan.semaines();
        StringBuilder texte = new StringBuilder("| Contrôle |");
        semaines.forEach(semaine -> texte.append(" S. au ").append(semaine.fin().toLocalDate()).append(" |"));
        texte.append(" Période |\n|").append(" --- |".repeat(semaines.size() + 2)).append('\n');
        for (Controle controle : Controle.values()) {
            texte.append("| ").append(controle).append(' ').append(controle.nom()).append(" |");
            semaines.forEach(semaine -> texte.append(' ').append(caseDu(bilan.taux(controle, semaine))).append(" |"));
            texte.append(' ').append(caseDu(bilan.taux(controle))).append(" |\n");
        }
        return texte.toString();
    }

    /** RG-0014 : les chiffres d'un contrôle par semaine et sur la période, puis ses écarts. */
    private String section(Bilan bilan, Controle controle) {
        StringBuilder texte = new StringBuilder("| Semaine | Occasions | Écarts | Indéterminées | Taux |\n"
                + "| --- | ---: | ---: | ---: | ---: |\n");
        for (Semaine semaine : bilan.semaines()) {
            texte.append(ligneDe("au " + semaine.fin().toLocalDate(), bilan.taux(controle, semaine)));
        }
        texte.append(ligneDe("Période", bilan.taux(controle))).append('\n')
                .append(EcartsDuBilan.de(bilan, limites).ecarts(bilan, controle));
        if (controle == Controle.C2) {
            // RG-0007, Q6 : pour information, pas une occasion.
            texte.append("Commits sans lancement de tests avant eux : ").append(nombre(bilan.commitsSansLancement()))
                    .append(" (information, pas une occasion).\n\n");
        }
        return texte.toString();
    }

    private static String ligneDe(String libelle, Taux taux) {
        return "| " + libelle + " | " + nombre(taux.occasions()) + " | " + nombre(taux.ecarts()) + " | "
                + nombre(taux.indeterminees()) + " | "
                + taux.pourcentage().map(pourcentage -> nombre(pourcentage) + " %").orElse(SANS_OCCASION) + " |\n";
    }

    /** RG-0003 : {@code 83 % · 3 / 20 (2)} : taux, écarts / occasions, indéterminées si non nulles. */
    private static String caseDu(Taux taux) {
        return taux.pourcentage().map(pourcentage -> nombre(pourcentage) + " % · " + nombre(taux.ecarts()) + " / "
                        + nombre(taux.occasions())
                        + (taux.indeterminees() > 0 ? " (" + nombre(taux.indeterminees()) + ")" : ""))
                .orElse(SANS_OCCASION);
    }

    private static long masques(String texte) {
        long masques = 0;
        for (int i = texte.indexOf(Masquage.MASQUE); i >= 0; i = texte.indexOf(Masquage.MASQUE, i + 1)) {
            masques++;
        }
        return masques;
    }
}
