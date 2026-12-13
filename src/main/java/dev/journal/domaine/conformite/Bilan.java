package dev.journal.domaine.conformite;

import dev.journal.domaine.Semaine;
import dev.journal.domaine.recadrages.Periode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Contenu calculé du bilan de conformité, indépendant de son format (RG-0014). */
public record Bilan(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                    int lignesIgnorees, int fichiersIllisibles, List<Occasion> occasions) {

    public Bilan {
        occasions = List.copyOf(occasions);
    }

    /** Un bilan sans session analysée. */
    public Bilan(Periode periode, List<Occasion> occasions) {
        this(periode, 0, 0, Optional.empty(), 0, 0, occasions);
    }

    /** Les occasions d'un contrôle. */
    public List<Occasion> occasions(Controle controle) {
        return occasions.stream().filter(occasion -> occasion.controle() == controle).toList();
    }

    /** RG-0001 : les occasions d'un contrôle dans une semaine, celle qui contient leur date. */
    public List<Occasion> occasions(Controle controle, Semaine semaine) {
        return occasions(controle).stream().filter(occasion -> semaine.contient(occasion.date())).toList();
    }
}
