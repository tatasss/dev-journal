package dev.journal.domaine.conformite;

import java.util.List;
import java.util.regex.Pattern;

/**
 * RG-0006 : classe un chemin (relatif, séparateurs {@code /}) en fichier de test ou de code. Motifs de test :
 * expressions régulières Java, sensibles à la casse (docs/tech/conformite.md, « Fichiers de test et de code »).
 */
public final class FichiersClasses {

    /** Motifs de test par défaut (liste modifiable). */
    public static final List<String> MOTIFS_TEST = List.of(
            "(^|/)(test|tests|__tests__)/",
            "(Test|Tests|IT)\\.[^/.]+$",
            "(^|/)[^/]*(_test|\\.test|\\.spec)\\.[^/]*$",
            "(^|/)test_[^/]*$");

    public static final FichiersClasses PAR_DEFAUT = new FichiersClasses(MOTIFS_TEST);

    private final List<Pattern> motifsTest;

    public FichiersClasses(List<String> motifsTest) {
        this.motifsTest = motifsTest.stream().map(Pattern::compile).toList();
    }

    public boolean estTest(String chemin) {
        return motifsTest.stream().anyMatch(motif -> motif.matcher(chemin).find());
    }

    public boolean estCode(String chemin) {
        return !estTest(chemin);
    }
}
