package dev.journal.application.conformite;

import dev.journal.domaine.conformite.Controle;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Les réglages du bilan de conformité, tels que lus en configuration : chemins où chaque contrôle est activé ou
 * désactivé (RG-0002). Les chemins sont ramenés à leur projet par {@link ProduireBilan}.
 */
public record ReglagesConformite(Map<Controle, List<Path>> activations, Map<Controle, List<Path>> exclusions) {

    /** Sans réglage : C5 et C6 partout, C1 à C4 nulle part. */
    public static final ReglagesConformite PAR_DEFAUT = new ReglagesConformite(Map.of(), Map.of());

    public ReglagesConformite {
        activations = Map.copyOf(activations);
        exclusions = Map.copyOf(exclusions);
    }
}
