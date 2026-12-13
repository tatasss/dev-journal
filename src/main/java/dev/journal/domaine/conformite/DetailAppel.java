package dev.journal.domaine.conformite;

import java.util.Optional;

/**
 * Ce que conformite lit d'un appel d'outil en plus du journal de recadrages (docs/tech/conformite.md, « Lecture ») :
 * la branche de la session au moment de l'appel, le lancement en arrière-plan, l'échec de tests caché par un
 * code de sortie 0 et le statut de la dernière notification de fin de tâche.
 */
public record DetailAppel(Optional<String> branche, boolean arrierePlan, boolean echecCache,
                          Optional<String> finDeTache) {

    /** Un appel dont rien n'a été lu : branche inconnue (RG-0016). */
    public static final DetailAppel AUCUN = new DetailAppel(Optional.empty(), false, false, Optional.empty());

    public DetailAppel avecBranche(Optional<String> laBranche) {
        return new DetailAppel(laBranche, arrierePlan, echecCache, finDeTache);
    }

    public DetailAppel enArrierePlan() {
        return new DetailAppel(branche, true, echecCache, finDeTache);
    }

    public DetailAppel avecEchecCache() {
        return new DetailAppel(branche, arrierePlan, true, finDeTache);
    }

    /** RG-0004 : la dernière notification lue l'emporte sur les précédentes. */
    public DetailAppel avecFinDeTache(String statut) {
        return new DetailAppel(branche, arrierePlan, echecCache, Optional.of(statut));
    }
}
