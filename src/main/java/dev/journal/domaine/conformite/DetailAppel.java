package dev.journal.domaine.conformite;

import java.util.Optional;

/**
 * Ce que conformite lit d'un appel d'outil en plus du journal de recadrages (docs/tech/conformite.md, « Lecture ») :
 * la branche de la session au moment de l'appel.
 */
public record DetailAppel(Optional<String> branche) {

    /** Un appel dont rien n'a été lu : branche inconnue (RG-0016). */
    public static final DetailAppel AUCUN = new DetailAppel(Optional.empty());
}
