package dev.journal.application.conformite;

import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.C1RougeAvantVert;
import dev.journal.domaine.conformite.C2CommitSurRouge;
import dev.journal.domaine.conformite.C3FormatDuMessage;
import dev.journal.domaine.conformite.C4BranchePrincipale;
import dev.journal.domaine.conformite.C5GitAddGlobal;
import dev.journal.domaine.conformite.C6EcritureParScript;
import dev.journal.domaine.conformite.Controle;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Les réglages du bilan de conformité, tels que lus en configuration : chemins où chaque contrôle est activé ou
 * désactivé (RG-0002), écarts listés par contrôle (RG-0013), contrôles réglés (C5 : RG-0010). Les chemins sont
 * ramenés à leur projet par {@link ProduireBilan}.
 */
public record ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                                 int ecartsMax, C5GitAddGlobal c5, C6EcritureParScript c6, C4BranchePrincipale c4,
                                 C3FormatDuMessage c3, C1RougeAvantVert c1, C2CommitSurRouge c2) {

    /** Sans réglage : C5 et C6 partout, C1 à C4 nulle part ; 20 écarts listés par contrôle. */
    public static final ReglagesConformite PAR_DEFAUT = new ReglagesConformite(Map.of(), Map.of());

    public ReglagesConformite {
        activations = Map.copyOf(activations);
        exclusions = Map.copyOf(exclusions);
    }

    /** C2 par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                              int ecartsMax, C5GitAddGlobal c5, C6EcritureParScript c6, C4BranchePrincipale c4,
                              C3FormatDuMessage c3, C1RougeAvantVert c1) {
        this(activations, exclusions, ecartsMax, c5, c6, c4, c3, c1, C2CommitSurRouge.PAR_DEFAUT);
    }

    /** C1 par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                              int ecartsMax, C5GitAddGlobal c5, C6EcritureParScript c6, C4BranchePrincipale c4,
                              C3FormatDuMessage c3) {
        this(activations, exclusions, ecartsMax, c5, c6, c4, c3, C1RougeAvantVert.PAR_DEFAUT);
    }

    /** C3 par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                              int ecartsMax, C5GitAddGlobal c5, C6EcritureParScript c6, C4BranchePrincipale c4) {
        this(activations, exclusions, ecartsMax, c5, c6, c4, C3FormatDuMessage.PAR_DEFAUT);
    }

    /** C4 par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                              int ecartsMax, C5GitAddGlobal c5, C6EcritureParScript c6) {
        this(activations, exclusions, ecartsMax, c5, c6, C4BranchePrincipale.PAR_DEFAUT);
    }

    /** C6 par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                              int ecartsMax, C5GitAddGlobal c5) {
        this(activations, exclusions, ecartsMax, c5, C6EcritureParScript.PAR_DEFAUT);
    }

    /** Portées et limite réglées, contrôles par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                              int ecartsMax) {
        this(activations, exclusions, ecartsMax, C5GitAddGlobal.PAR_DEFAUT);
    }

    /** Portées réglées, limite d'écarts par défaut (RG-0013). */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions) {
        this(activations, exclusions, Bilan.ECARTS_MAX_PAR_DEFAUT);
    }
}
