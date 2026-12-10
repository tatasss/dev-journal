package dev.journal.domaine.recadrages;

import java.text.Normalizer;
import java.util.ArrayList;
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
        // Un mot est une suite de lettres ou de chiffres ; tout le reste sépare.
        List<String> mots = new ArrayList<>();
        StringBuilder mot = new StringBuilder();
        sansAccents.codePoints().forEach(caractere -> {
            if (Character.isLetterOrDigit(caractere)) {
                mot.appendCodePoint(caractere);
            } else if (!mot.isEmpty()) {
                mots.add(mot.toString());
                mot.setLength(0);
            }
        });
        if (!mot.isEmpty()) {
            mots.add(mot.toString());
        }
        return List.copyOf(mots);
    }
}
