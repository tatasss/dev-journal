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

    /** Extensions des fichiers de code par défaut (liste modifiable). */
    public static final List<String> EXTENSIONS =
            List.of(".java", ".kt", ".py", ".ts", ".tsx", ".js", ".jsx", ".go", ".rs", ".cs");

    public static final FichiersClasses PAR_DEFAUT = new FichiersClasses(MOTIFS_TEST, EXTENSIONS);

    private final List<Pattern> motifsTest;
    private final List<String> extensions;

    public FichiersClasses(List<String> motifsTest, List<String> extensions) {
        this.motifsTest = motifsTest.stream().map(Pattern::compile).toList();
        this.extensions = List.copyOf(extensions);
    }

    /** RG-0014 : réglages en vigueur, pour le mode d'emploi. */
    public List<String> motifsTest() {
        return motifsTest.stream().map(Pattern::pattern).toList();
    }

    public List<String> extensions() {
        return extensions;
    }

    /** Un chemin Windows est ramené à {@code /} avant le classement. */
    public boolean estTest(String chemin) {
        String avecBarres = chemin.replace('\\', '/');
        return motifsTest.stream().anyMatch(motif -> motif.matcher(avecBarres).find());
    }

    public boolean estCode(String chemin) {
        return !estTest(chemin) && extensions.stream().anyMatch(chemin::endsWith);
    }
}
