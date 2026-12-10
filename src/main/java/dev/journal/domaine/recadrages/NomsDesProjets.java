package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * RG-0009 : le nom d'un projet dans le relevé, le nom de son répertoire ; son chemin complet si un autre projet du
 * relevé porte le même. Le registre des noms de rapportHebdo n'est ni lu ni écrit.
 */
public final class NomsDesProjets {

    private NomsDesProjets() {
    }

    public static Map<Projet, String> de(Set<Projet> projets) {
        Map<String, Long> parNom = projets.stream()
                .collect(Collectors.groupingBy(NomsDesProjets::repertoire, Collectors.counting()));
        Map<Projet, String> noms = new HashMap<>();
        for (Projet projet : projets) {
            String nom = repertoire(projet);
            noms.put(projet, parNom.get(nom) > 1 ? projet.chemin().toString() : nom);
        }
        return Map.copyOf(noms);
    }

    private static String repertoire(Projet projet) {
        Path nom = projet.chemin().getFileName();
        return nom == null ? projet.chemin().toString() : nom.toString();
    }
}
