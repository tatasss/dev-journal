package dev.journal.domaine.conformite;

import dev.journal.domaine.Projet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * RG-0002 : les projets où chaque contrôle s'applique. C5 et C6 s'appliquent partout par défaut, C1 à C4 nulle
 * part ; {@code activations} ajoute des projets, {@code exclusions} en retire.
 */
public record Portee(Map<Controle, Set<Projet>> activations, Map<Controle, Set<Projet>> exclusions) {

    public Portee {
        activations = Map.copyOf(activations);
        exclusions = Map.copyOf(exclusions);
    }

    /** Le contrôle s'applique-t-il aux occasions d'une session de ce projet ? */
    public boolean appliquee(Controle controle, Optional<Projet> projet) {
        if (projet.filter(exclusions.getOrDefault(controle, Set.of())::contains).isPresent()) {
            return false;
        }
        return controle == Controle.C5 || controle == Controle.C6
                || projet.filter(activations.getOrDefault(controle, Set.of())::contains).isPresent();
    }
}
