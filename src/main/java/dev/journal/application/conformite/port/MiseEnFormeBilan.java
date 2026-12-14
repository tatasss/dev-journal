package dev.journal.application.conformite.port;

import dev.journal.domaine.conformite.Bilan;

/** Mise en forme du bilan de conformité (RG-0014). */
public interface MiseEnFormeBilan {

    String mettreEnForme(Bilan bilan);
}
