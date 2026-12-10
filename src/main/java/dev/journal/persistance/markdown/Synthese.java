package dev.journal.persistance.markdown;

import static dev.journal.persistance.markdown.Nombres.nombre;

import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.MotifMesure;
import dev.journal.domaine.recadrages.Releve;
import java.util.List;

/** RG-0011 : la synthèse du relevé, un tableau par catégorie puis les 10 premiers motifs. */
final class Synthese {

    private static final int PREMIERS = 10;

    private Synthese() {
    }

    static String de(Releve releve, Libelles libelles) {
        return tableau(releve) + premiersMotifs(releve, libelles);
    }

    /** Par catégorie : motifs, occurrences, sessions et projets distincts (une session une fois). */
    private static String tableau(Releve releve) {
        StringBuilder texte = new StringBuilder("\n## Synthèse\n\n")
                .append("| Catégorie | Motifs | Occurrences | Sessions | Projets |\n")
                .append("| --- | ---: | ---: | ---: | ---: |\n");
        for (Categorie categorie : Categorie.values()) {
            texte.append(ligne(categorie, motifs(releve, categorie)));
        }
        return texte.toString();
    }

    private static String ligne(Categorie categorie, List<MotifMesure> motifs) {
        long occurrences = motifs.stream().mapToLong(mesure -> mesure.recurrence().occurrences()).sum();
        long sessions = motifs.stream().flatMap(mesure -> mesure.motif().traces().stream())
                .flatMap(trace -> trace.idSession().stream()).distinct().count();
        long projets = motifs.stream().flatMap(mesure -> mesure.recurrence().projets().stream()).distinct().count();
        return "| " + categorie.titre() + " | " + nombre(motifs.size()) + " | " + nombre(occurrences) + " | "
                + nombre(sessions) + " | " + nombre(projets) + " |\n";
    }

    /** Les 10 premiers motifs, toutes catégories confondues, dans l'ordre de RG-0009. */
    private static String premiersMotifs(Releve releve, Libelles libelles) {
        StringBuilder texte = new StringBuilder("\n### Les 10 motifs qui touchent le plus de sessions\n\n");
        if (releve.motifs().isEmpty()) {
            texte.append("aucun\n");
        }
        List<MotifMesure> premiers = releve.motifs().subList(0, Math.min(PREMIERS, releve.motifs().size()));
        for (int i = 0; i < premiers.size(); i++) {
            MotifMesure mesure = premiers.get(i);
            texte.append(i + 1).append(". ").append(mesure.motif().categorie().singulier()).append(" · ")
                    .append(libelles.libelle(mesure)).append(" — ").append(libelles.recurrence(mesure)).append("\n");
        }
        return texte.toString();
    }

    static List<MotifMesure> motifs(Releve releve, Categorie categorie) {
        return releve.motifs().stream().filter(mesure -> mesure.motif().categorie() == categorie).toList();
    }
}
