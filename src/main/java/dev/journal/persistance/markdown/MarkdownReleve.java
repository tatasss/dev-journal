package dev.journal.persistance.markdown;

import dev.journal.application.recadrages.port.MiseEnFormeReleve;
import dev.journal.domaine.recadrages.Categorie;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Releve;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** Relevé des recadrages au format markdown (format : docs/tech/recadrages.md). */
public final class MarkdownReleve implements MiseEnFormeReleve {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    @Override
    public String mettreEnForme(Releve releve) {
        Periode periode = releve.periode();
        long semaines = ChronoUnit.WEEKS.between(periode.debut(), periode.fin());
        StringBuilder texte = new StringBuilder()
                .append("# Relevé des recadrages — ").append(semaines).append(semaines == 1 ? " semaine" : " semaines")
                .append(" se terminant le ").append(periode.fin().toLocalDate()).append("\n\n")
                .append("## Mode d'emploi\n\n")
                .append("Période : du ").append(MOMENT.format(periode.debut()))
                .append(" au ").append(MOMENT.format(periode.fin())).append(". ")
                .append(releve.sessionsAnalysees()).append(" sessions, ")
                .append(releve.projetsAnalyses()).append(" projets.\n")
                .append("Plus ancien prompt humain trouvé : ")
                .append(releve.plusAncienPrompt()
                        .map(instant -> MOMENT.format(instant.atZone(periode.fin().getZone())))
                        .orElse("aucun")).append(".\n")
                .append("Détection heuristique : faux positifs possibles, à écarter à la lecture.\n");
        for (Categorie categorie : Categorie.values()) {
            texte.append("\n## ").append(categorie.titre()).append("\n\naucun\n");
        }
        return texte.toString();
    }
}
