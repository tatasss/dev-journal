package dev.journal.domaine.recadrages;

import java.time.Instant;
import java.util.Optional;

/** Contenu calculé du relevé, indépendant de son format (RG-0011). */
public record Releve(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                     int lignesIgnorees, int fichiersIllisibles) {
}
