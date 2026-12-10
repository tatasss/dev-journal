package dev.journal.persistance.markdown;

import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.Masquage;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Releve;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/** Relevé des recadrages au format markdown (format : docs/tech/recadrages.md). */
public final class MarkdownReleve implements MiseEnFormeReleve {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    @Override
    public String mettreEnForme(Releve releve) {
        Periode periode = releve.periode();
        long semaines = ChronoUnit.WEEKS.between(periode.debut(), periode.fin());
        StringBuilder texte = new StringBuilder()
                .append("# Relevé des recadrages — ").append(compte(semaines, "semaine"))
                .append(" se terminant le ").append(periode.fin().toLocalDate()).append("\n\n")
                .append("## Mode d'emploi\n\n")
                .append("Période : du ").append(MOMENT.format(periode.debut()))
                .append(" au ").append(MOMENT.format(periode.fin())).append(". ")
                .append(compte(releve.sessionsAnalysees(), "session")).append(", ")
                .append(compte(releve.projetsAnalyses(), "projet")).append(".\n")
                .append("Plus ancien prompt humain trouvé : ")
                .append(releve.plusAncienPrompt()
                        .map(instant -> MOMENT.format(instant.atZone(periode.fin().getZone())))
                        .orElse("aucun")).append(".\n")
                .append("Lecture : ")
                .append(aucunOuCompte(releve.lignesIgnorees(), "aucune ligne ignorée", "ligne ignorée", "lignes ignorées"))
                .append(", ")
                .append(aucunOuCompte(releve.fichiersIllisibles(), "aucun fichier illisible", "fichier illisible",
                        "fichiers illisibles"))
                .append(".\n")
                .append("Détection heuristique : faux positifs possibles, à écarter à la lecture.\n");
        synthese(texte, releve);
        premiersMotifs(texte, releve);
        for (Categorie categorie : Categorie.values()) {
            texte.append("\n## ").append(categorie.titre()).append("\n\naucun\n");
        }
        return texte.toString();
    }

    /** RG-0011 : par catégorie, motifs, occurrences, sessions et projets distincts (une session comptée une fois). */
    private static void synthese(StringBuilder texte, Releve releve) {
        texte.append("\n## Synthèse\n\n")
                .append("| Catégorie | Motifs | Occurrences | Sessions | Projets |\n")
                .append("| --- | ---: | ---: | ---: | ---: |\n");
        for (Categorie categorie : Categorie.values()) {
            List<MotifMesure> motifs = releve.motifs().stream()
                    .filter(mesure -> mesure.motif().categorie() == categorie).toList();
            long occurrences = motifs.stream().mapToLong(mesure -> mesure.recurrence().occurrences()).sum();
            long sessions = motifs.stream().flatMap(mesure -> mesure.motif().traces().stream())
                    .flatMap(trace -> trace.idSession().stream()).distinct().count();
            long projets = motifs.stream().flatMap(mesure -> mesure.recurrence().projets().stream()).distinct().count();
            texte.append("| ").append(categorie.titre()).append(" | ").append(nombre(motifs.size()))
                    .append(" | ").append(nombre(occurrences)).append(" | ").append(nombre(sessions))
                    .append(" | ").append(nombre(projets)).append(" |\n");
        }
    }

    /** RG-0011 : les 10 premiers motifs, toutes catégories confondues, dans l'ordre de RG-0009. */
    private static void premiersMotifs(StringBuilder texte, Releve releve) {
        texte.append("\n### Les 10 motifs qui touchent le plus de sessions\n\n");
        if (releve.motifs().isEmpty()) {
            texte.append("aucun\n");
        }
        List<MotifMesure> premiers = releve.motifs().subList(0, Math.min(10, releve.motifs().size()));
        for (int i = 0; i < premiers.size(); i++) {
            MotifMesure mesure = premiers.get(i);
            texte.append(i + 1).append(". ").append(mesure.motif().categorie().singulier()).append(" · ")
                    .append(libelle(mesure)).append(" — ").append(recurrence(mesure, releve)).append("\n");
        }
    }

    /** Le libellé d'un motif, masqué (RG-0015). */
    private static String libelle(MotifMesure mesure) {
        return Masquage.masquer(mesure.motif().cle()).texte();
    }

    /** {@code 3 sessions, 3 occurrences, plusieurs projets (dev-journal, emploie)}. */
    private static String recurrence(MotifMesure mesure, Releve releve) {
        return compte(mesure.recurrence().sessions(), "session") + ", "
                + compte(mesure.recurrence().occurrences(), "occurrence") + ", "
                + mesure.recurrence().portee(releve.nomsDesProjets());
    }

    /** {@code 1 session}, {@code 1 200 sessions} : chiffres groupés par trois, nom accordé. */
    private static String compte(long nombre, String nom) {
        return nombre(nombre) + " " + nom + (nombre > 1 ? "s" : "");
    }

    /** {@code aucune ligne ignorée}, {@code 1 ligne ignorée}, {@code 1 200 lignes ignorées}. */
    private static String aucunOuCompte(long nombre, String aucun, String singulier, String pluriel) {
        if (nombre == 0) {
            return aucun;
        }
        return nombre(nombre) + " " + (nombre == 1 ? singulier : pluriel);
    }

    /** Chiffres groupés par trois, séparés par une espace ordinaire, comme rapportHebdo. */
    private static String nombre(long nombre) {
        DecimalFormatSymbols symboles = DecimalFormatSymbols.getInstance(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0", symboles).format(nombre);
    }
}
