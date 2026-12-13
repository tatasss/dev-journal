package dev.journal.persistance.markdown;

import dev.journal.domaine.Projet;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.conformite.Portee;
import dev.journal.domaine.recadrages.NomsDesProjets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** conformite-RG-0014 : la définition de chaque contrôle dans le mode d'emploi, avec les projets où il s'applique. */
final class ControlesDuBilan {

    private ControlesDuBilan() {
    }

    static String controles(Portee portee) {
        Set<Projet> tous = new HashSet<>();
        portee.activations().values().forEach(tous::addAll);
        portee.exclusions().values().forEach(tous::addAll);
        Map<Projet, String> noms = NomsDesProjets.de(tous);
        StringBuilder texte = new StringBuilder("Contrôles :\n");
        for (Controle controle : Controle.values()) {
            texte.append("- ").append(controle).append(' ').append(controle.nom()).append(". Projets : ")
                    .append(projets(portee, controle, noms)).append(".\n");
        }
        return texte.toString();
    }

    /** RG-0002 : « tous » (sauf les exclus) pour C5 et C6 ; pour C1 à C4, les activés non exclus, « aucun » sinon. */
    private static String projets(Portee portee, Controle controle, Map<Projet, String> noms) {
        Set<Projet> exclus = portee.exclusions().getOrDefault(controle, Set.of());
        if (controle == Controle.C5 || controle == Controle.C6) {
            return exclus.isEmpty() ? "tous" : "tous sauf " + liste(exclus, noms);
        }
        Set<Projet> actives = new HashSet<>(portee.activations().getOrDefault(controle, Set.of()));
        actives.removeAll(exclus);
        return actives.isEmpty() ? "aucun" : liste(actives, noms);
    }

    private static String liste(Set<Projet> projets, Map<Projet, String> noms) {
        return projets.stream().map(noms::get).sorted().collect(Collectors.joining(", "));
    }
}
