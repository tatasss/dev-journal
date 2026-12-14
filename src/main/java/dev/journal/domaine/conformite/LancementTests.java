package dev.journal.domaine.conformite;

import java.util.List;
import java.util.regex.Pattern;

/**
 * RG-0004 : reconnaît un lancement de tests dans le texte actif d'une commande : un segment qui correspond à l'un
 * des motifs (expressions régulières Java).
 */
public final class LancementTests {

    /** Motifs par défaut (docs/tech/conformite.md, « Lancement de tests »). */
    public static final LancementTests PAR_DEFAUT = new LancementTests(List.of(
            "(^|[\\s/\\\\])mvnw?(\\.cmd)?\\s(.*\\s)?(test|verify)(\\s|$)",
            "(^|[\\s/\\\\])gradlew?(\\.bat)?\\s(.*\\s)?test(\\s|$)",
            "\\bpytest\\b", "\\bpython3?\\s+-m\\s+unittest\\b", "\\bnpm\\s+(run\\s+)?test\\b", "\\bvitest\\b",
            "\\bjest\\b", "\\bgo\\s+test\\b", "\\bcargo\\s+test\\b", "\\bdotnet\\s+test\\b"));

    private final List<Pattern> motifs;

    public LancementTests(List<String> motifs) {
        this.motifs = motifs.stream().map(Pattern::compile).toList();
    }

    /** RG-0014 : réglage en vigueur, pour le mode d'emploi. */
    public List<String> motifs() {
        return motifs.stream().map(Pattern::pattern).toList();
    }

    public boolean reconnait(String commande) {
        return CommandeShell.de(commande).segments().stream()
                .anyMatch(segment -> motifs.stream().anyMatch(motif -> motif.matcher(segment).find()));
    }
}
