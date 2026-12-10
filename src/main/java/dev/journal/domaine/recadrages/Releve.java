package dev.journal.domaine.recadrages;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Contenu calculé du relevé, indépendant de son format (RG-0011). */
public record Releve(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                     int lignesIgnorees, int fichiersIllisibles,
                     List<Occurrence> occurrences, List<InstructionsRepetees.Groupe> instructionsRepetees) {

    public Releve {
        occurrences = List.copyOf(occurrences);
        instructionsRepetees = List.copyOf(instructionsRepetees);
    }

    /** Un relevé sans instruction répétée. */
    public Releve(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                  int lignesIgnorees, int fichiersIllisibles, List<Occurrence> occurrences) {
        this(periode, sessionsAnalysees, projetsAnalyses, plusAncienPrompt, lignesIgnorees, fichiersIllisibles,
                occurrences, List.of());
    }
}
