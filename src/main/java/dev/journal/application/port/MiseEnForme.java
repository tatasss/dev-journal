package dev.journal.application.port;

import dev.journal.domaine.RapportHebdo;

/** Transforme un rapport calculé en texte. */
public interface MiseEnForme {

    String mettreEnForme(RapportHebdo rapport);
}
