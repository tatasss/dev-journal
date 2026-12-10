package dev.journal.application.recadrages;

import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.Marqueurs;
import java.util.Set;

/** Réglages du relevé lus dans {@code config.properties} (docs/tech/recadrages.md, « Réglages »). */
public record ReglagesReleve(Marqueurs marqueurs, Set<String> motsVides, InstructionsRepetees.Seuils seuils,
                             LimitesExtrait limites) {

    public ReglagesReleve {
        motsVides = Set.copyOf(motsVides);
    }

    /** Les marqueurs donnés ; mots vides, seuils et limites par défaut. */
    public ReglagesReleve(Marqueurs marqueurs) {
        this(marqueurs, InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT, InstructionsRepetees.Seuils.PAR_DEFAUT,
                LimitesExtrait.PAR_DEFAUT);
    }
}
