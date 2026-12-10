package dev.journal.application.recadrages.port;

import dev.journal.domaine.recadrages.Releve;

/** Transforme un relevé calculé en texte (D-0022). */
public interface MiseEnFormeReleve {

    String mettreEnForme(Releve releve);
}
