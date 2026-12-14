package dev.journal.application.conformite;

import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.ReglagesDesControles;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Les réglages du bilan de conformité, tels que lus en configuration : chemins où chaque contrôle est activé ou
 * désactivé (RG-0002), écarts listés par contrôle (RG-0013), réglages des contrôles C1 à C6. Les chemins sont
 * ramenés à leur projet par {@link ProduireBilan}.
 */
public record ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions,
                                 int ecartsMax, ReglagesDesControles controles) {

    /** Sans réglage : C5 et C6 partout, C1 à C4 nulle part ; 20 écarts listés par contrôle. */
    public static final ReglagesConformite PAR_DEFAUT = new ReglagesConformite(Map.of(), Map.of());

    public ReglagesConformite {
        activations = Map.copyOf(activations);
        exclusions = Map.copyOf(exclusions);
    }

    /** Portées réglées ; limite d'écarts (RG-0013) et contrôles par défaut. */
    public ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions) {
        this(activations, exclusions, Bilan.ECARTS_MAX_PAR_DEFAUT, ReglagesDesControles.PAR_DEFAUT);
    }
}
