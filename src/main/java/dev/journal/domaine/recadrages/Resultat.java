package dev.journal.domaine.recadrages;

/** Ce qu'a donné un appel d'outil (docs/tech/recadrages.md, « Lecture »). */
public sealed interface Resultat {

    /** L'outil a abouti ; rien n'est relevé. */
    record Reussi() implements Resultat {
    }

    /** RG-0003 : l'utilisateur a arrêté l'outil ; ce n'est ni une erreur ni une commande en échec. */
    record Interrompu() implements Resultat {
    }
}
