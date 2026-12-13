package dev.journal.domaine.conformite;

import java.util.Optional;

/**
 * Ce que conformite lit d'un appel d'outil en plus du journal de recadrages (docs/tech/conformite.md, « Lecture ») :
 * la branche de la session au moment de l'appel, le lancement en arrière-plan et l'échec de tests caché par un
 * code de sortie 0.
 */
public record DetailAppel(Optional<String> branche, boolean arrierePlan, boolean echecCache) {

    /** Un appel dont rien n'a été lu : branche inconnue (RG-0016). */
    public static final DetailAppel AUCUN = new DetailAppel(Optional.empty(), false, false);

    public DetailAppel avecBranche(Optional<String> laBranche) {
        return new DetailAppel(laBranche, arrierePlan, echecCache);
    }

    public DetailAppel enArrierePlan() {
        return new DetailAppel(branche, true, echecCache);
    }

    public DetailAppel avecEchecCache() {
        return new DetailAppel(branche, arrierePlan, true);
    }
}
