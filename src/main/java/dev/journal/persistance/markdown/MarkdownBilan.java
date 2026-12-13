package dev.journal.persistance.markdown;

import dev.journal.application.conformite.port.MiseEnFormeBilan;
import dev.journal.domaine.conformite.Bilan;

/** conformite-RG-0014 : le bilan de conformité en markdown (format : docs/tech/conformite.md). */
public final class MarkdownBilan implements MiseEnFormeBilan {

    @Override
    public String mettreEnForme(Bilan bilan) {
        return "# Bilan de conformité\n";
    }
}
