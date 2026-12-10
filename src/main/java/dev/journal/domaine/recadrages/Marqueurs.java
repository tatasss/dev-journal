package dev.journal.domaine.recadrages;

import java.util.Collections;
import java.util.List;

/**
 * RG-0002 : marqueurs de recadrage, cherchés comme mots entiers et consécutifs, sans casse ni accents
 * (docs/tech/recadrages.md, « Marqueurs »).
 */
public final class Marqueurs {

    /** Liste par défaut de la fiche (Q2). */
    public static final List<String> PAR_DEFAUT = List.of("non", "pas ça", "annule", "annules", "annuler", "arrête",
            "arrêtes", "arrêter", "stop", "stoppe", "stopper", "je t'ai dit", "j'ai dit", "pourquoi as-tu",
            "tu n'as pas", "reviens", "remets", "faux", "erreur");

    private final List<String> liste;

    public Marqueurs(List<String> liste) {
        this.liste = List.copyOf(liste);
    }

    /** Les marqueurs en vigueur, sous leur forme de la liste (RG-0011, mode d'emploi). */
    public List<String> liste() {
        return liste;
    }

    /** Les marqueurs trouvés dans le texte, sous leur forme de la liste. */
    public List<String> trouves(String texte) {
        List<String> mots = Normalisation.mots(texte);
        return liste.stream()
                .filter(marqueur -> Collections.indexOfSubList(mots, Normalisation.mots(marqueur)) >= 0)
                .toList();
    }
}
