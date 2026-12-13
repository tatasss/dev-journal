package dev.journal.domaine.conformite;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Ce que conformite lit d'un appel d'outil en plus du journal de recadrages (docs/tech/conformite.md, « Lecture ») :
 * la branche de la session au moment de l'appel, le lancement en arrière-plan, l'échec de tests caché par un
 * code de sortie 0, l'arrêt par Claude Code avant exécution ({@code <tool_use_error>}), les fichiers qu'une
 * commande a modifiés et le statut de la dernière notification de fin de tâche.
 */
public record DetailAppel(Optional<String> branche, boolean arrierePlan, boolean echecCache,
                          boolean arretAvantExecution, List<Path> fichiersModifies, Optional<String> finDeTache) {

    /** Un appel dont rien n'a été lu : branche inconnue (RG-0016). */
    public static final DetailAppel AUCUN =
            new DetailAppel(Optional.empty(), false, false, false, List.of(), Optional.empty());

    public DetailAppel {
        fichiersModifies = List.copyOf(fichiersModifies);
    }

    public DetailAppel avecBranche(Optional<String> laBranche) {
        return new DetailAppel(laBranche, arrierePlan, echecCache, arretAvantExecution, fichiersModifies,
                finDeTache);
    }

    public DetailAppel enArrierePlan() {
        return new DetailAppel(branche, true, echecCache, arretAvantExecution, fichiersModifies, finDeTache);
    }

    public DetailAppel avecEchecCache() {
        return new DetailAppel(branche, arrierePlan, true, arretAvantExecution, fichiersModifies, finDeTache);
    }

    /** RG-0004 : l'outil a refusé l'appel avant de l'exécuter ({@code <tool_use_error>}). */
    public DetailAppel arreteAvantExecution() {
        return new DetailAppel(branche, arrierePlan, echecCache, true, fichiersModifies, finDeTache);
    }

    public DetailAppel avecFichiersModifies(List<Path> fichiers) {
        return new DetailAppel(branche, arrierePlan, echecCache, arretAvantExecution, fichiers, finDeTache);
    }

    /** RG-0004 : la dernière notification lue l'emporte sur les précédentes. */
    public DetailAppel avecFinDeTache(String statut) {
        return new DetailAppel(branche, arrierePlan, echecCache, arretAvantExecution, fichiersModifies,
                Optional.of(statut));
    }
}
