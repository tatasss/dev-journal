package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Contenu calculé du relevé, indépendant de son format (RG-0011). */
public record Releve(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                     int lignesIgnorees, int fichiersIllisibles,
                     List<Occurrence> occurrences, List<InstructionsRepetees.Groupe> instructionsRepetees,
                     List<RevertDuProjet> reverts, Map<Projet, String> nomsDesProjets,
                     List<MotifMesure> motifs, List<Extrait> extraits) {

    public Releve {
        extraits = List.copyOf(extraits);
        motifs = List.copyOf(motifs);
        nomsDesProjets = Map.copyOf(nomsDesProjets);
        occurrences = List.copyOf(occurrences);
        instructionsRepetees = List.copyOf(instructionsRepetees);
        reverts = List.copyOf(reverts);
    }

    /** Un relevé sans instruction répétée ni revert. */
    public Releve(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                  int lignesIgnorees, int fichiersIllisibles, List<Occurrence> occurrences) {
        this(periode, sessionsAnalysees, projetsAnalyses, plusAncienPrompt, lignesIgnorees, fichiersIllisibles,
                occurrences, List.of(), List.of(), Map.of(), List.of(), List.of());
    }
}
