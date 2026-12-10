package dev.journal.domaine.recadrages;

import java.util.Collections;
import java.util.List;

/**
 * RG-0002 : marqueurs de recadrage, cherchés comme mots entiers et consécutifs, sans casse ni accents
 * (docs/tech/recadrages.md, « Marqueurs »).
 */
public final class Marqueurs {

    private final List<String> liste;

    public Marqueurs(List<String> liste) {
        this.liste = List.copyOf(liste);
    }

    /** Les marqueurs trouvés dans le texte, sous leur forme de la liste. */
    public List<String> trouves(String texte) {
        List<String> mots = Normalisation.mots(texte);
        return liste.stream()
                .filter(marqueur -> Collections.indexOfSubList(mots, Normalisation.mots(marqueur)) >= 0)
                .toList();
    }
}
