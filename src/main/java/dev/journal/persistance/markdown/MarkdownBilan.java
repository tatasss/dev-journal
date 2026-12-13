package dev.journal.persistance.markdown;

import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.Controle;
import java.time.temporal.ChronoUnit;

/** conformite-RG-0014 : le bilan de conformité en markdown (format : docs/tech/conformite.md). */
public final class MarkdownBilan implements MiseEnFormeBilan {

    @Override
    public String mettreEnForme(Bilan bilan) {
        StringBuilder texte = new StringBuilder();
        long semaines = ChronoUnit.WEEKS.between(bilan.periode().debut().toLocalDate(),
                bilan.periode().fin().toLocalDate());
        texte.append("# Bilan de conformité — ").append(semaines).append(" semaine").append(semaines > 1 ? "s" : "")
                .append(" se terminant le ").append(bilan.periode().fin().toLocalDate()).append("\n\n");
        texte.append("## Mode d'emploi\n\n");
        texte.append("## Synthèse\n\n");
        for (Controle controle : Controle.values()) {
            texte.append("## ").append(controle).append(' ').append(controle.nom()).append("\n\n");
        }
        return texte.toString();
    }
}
