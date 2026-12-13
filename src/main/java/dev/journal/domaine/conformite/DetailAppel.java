package dev.journal.domaine.conformite;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Ce que conformite lit d'un appel d'outil en plus du journal de recadrages (docs/tech/conformite.md, « Lecture ») :
 * la branche de la session au moment de l'appel, le lancement en arrière-plan, l'échec de tests caché par un
 * code de sortie 0, les fichiers qu'une commande a modifiés et le statut de la dernière notification de fin de tâche.
 */
public record DetailAppel(Optional<String> branche, boolean arrierePlan, boolean echecCache,
                          List<Path> fichiersModifies, Optional<String> finDeTache) {

    /** Un appel dont rien n'a été lu : branche inconnue (RG-0016). */
    public static final DetailAppel AUCUN =
            new DetailAppel(Optional.empty(), false, false, List.of(), Optional.empty());

    public DetailAppel {
        fichiersModifies = List.copyOf(fichiersModifies);
    }

    public DetailAppel avecBranche(Optional<String> laBranche) {
        return new DetailAppel(laBranche, arrierePlan, echecCache, fichiersModifies, finDeTache);
    }

    public DetailAppel enArrierePlan() {
        return new DetailAppel(branche, true, echecCache, fichiersModifies, finDeTache);
    }

    public DetailAppel avecEchecCache() {
        return new DetailAppel(branche, arrierePlan, true, fichiersModifies, finDeTache);
    }

    public DetailAppel avecFichiersModifies(List<Path> fichiers) {
        return new DetailAppel(branche, arrierePlan, echecCache, fichiers, finDeTache);
    }

    /** RG-0004 : la dernière notification lue l'emporte sur les précédentes. */
    public DetailAppel avecFinDeTache(String statut) {
        return new DetailAppel(branche, arrierePlan, echecCache, fichiersModifies, Optional.of(statut));
    }
}
