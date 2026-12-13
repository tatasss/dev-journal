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
            "(^|[\\s/\\\\])mvnw?(\\.cmd)?\\s(.*\\s)?(test|verify)(\\s|$)"));

    private final List<Pattern> motifs;

    public LancementTests(List<String> motifs) {
        this.motifs = motifs.stream().map(Pattern::compile).toList();
    }

    public boolean reconnait(String commande) {
        return CommandeShell.de(commande).segments().stream()
                .anyMatch(segment -> motifs.stream().anyMatch(motif -> motif.matcher(segment).find()));
    }
}
