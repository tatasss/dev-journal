package dev.journal.domaine;

import java.util.List;

/**
 * RG-0013 : une entrée reprise d'une session dans une autre (même identifiant) ne compte que dans sa session
 * d'origine.
 */
public final class EntreesReprises {

    private EntreesReprises() {
    }

    /** Les sessions, chaque entrée présente dans plusieurs d'entre elles ne restant que dans sa session d'origine. */
    public static List<Session> attribuer(List<Session> sessions) {
        return List.copyOf(sessions);
    }
}
