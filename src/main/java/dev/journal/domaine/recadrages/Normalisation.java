package dev.journal.domaine.recadrages;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * RG-0002, RG-0006 : texte ramené à une suite de mots comparables, sans casse ni accents (docs/tech/recadrages.md,
 * « Normalisation »).
 */
public final class Normalisation {

    private Normalisation() {
    }

    public static List<String> mots(String texte) {
        String sansAccents = Normalizer.normalize(texte.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return Arrays.stream(sansAccents.split(" ")).toList();
    }
}
