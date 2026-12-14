package dev.journal.domaine.conformite;

import dev.journal.domaine.Semaine;
import dev.journal.domaine.recadrages.Periode;
import dev.journal.domaine.recadrages.Position;
import java.util.Comparator;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Contenu calculé du bilan de conformité, indépendant de son format (RG-0014). */
public record Bilan(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                    int lignesIgnorees, int fichiersIllisibles, Portee portee, List<Occasion> occasions,
                    int ecartsMax, List<Instant> datesCommitsSansLancement, ReglagesDesControles reglages) {

    /** Sans réglage de portée : C5 et C6 partout, C1 à C4 nulle part (RG-0002). */
    private static final Portee PORTEE_PAR_DEFAUT = new Portee(Map.of(), Map.of());

    /** RG-0013 : écarts listés par contrôle, sans réglage. */
    public static final int ECARTS_MAX_PAR_DEFAUT = 20;

    public Bilan {
        occasions = List.copyOf(occasions);
        datesCommitsSansLancement = List.copyOf(datesCommitsSansLancement);
    }

    /** Un bilan avec les réglages par défaut des contrôles. */
    public Bilan(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                 int lignesIgnorees, int fichiersIllisibles, Portee portee, List<Occasion> occasions,
                 int ecartsMax, List<Instant> datesCommitsSansLancement) {
        this(periode, sessionsAnalysees, projetsAnalyses, plusAncienPrompt, lignesIgnorees, fichiersIllisibles,
                portee, occasions, ecartsMax, datesCommitsSansLancement, ReglagesDesControles.PAR_DEFAUT);
    }

    /** Un bilan sans commit sans lancement de tests. */
    public Bilan(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                 int lignesIgnorees, int fichiersIllisibles, Portee portee, List<Occasion> occasions,
                 int ecartsMax) {
        this(periode, sessionsAnalysees, projetsAnalyses, plusAncienPrompt, lignesIgnorees, fichiersIllisibles,
                portee, occasions, ecartsMax, List.of());
    }

    /** RG-0007 : les commandes de commit réussies sans lancement de tests avant elles, sur la période (Q6). */
    public long commitsSansLancement() {
        return datesCommitsSansLancement.size();
    }

    /** RG-0007 : les mêmes, dans une semaine. */
    public long commitsSansLancement(Semaine semaine) {
        return datesCommitsSansLancement.stream().filter(semaine::contient).count();
    }

    /** Un bilan avec la limite d'écarts par défaut. */
    public Bilan(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                 int lignesIgnorees, int fichiersIllisibles, Portee portee, List<Occasion> occasions) {
        this(periode, sessionsAnalysees, projetsAnalyses, plusAncienPrompt, lignesIgnorees, fichiersIllisibles,
                portee, occasions, ECARTS_MAX_PAR_DEFAUT);
    }

    /** Un bilan avec la portée par défaut. */
    public Bilan(Periode periode, int sessionsAnalysees, int projetsAnalyses, Optional<Instant> plusAncienPrompt,
                 int lignesIgnorees, int fichiersIllisibles, List<Occasion> occasions) {
        this(periode, sessionsAnalysees, projetsAnalyses, plusAncienPrompt, lignesIgnorees, fichiersIllisibles,
                PORTEE_PAR_DEFAUT, occasions);
    }

    /** Un bilan sans session analysée. */
    public Bilan(Periode periode, List<Occasion> occasions) {
        this(periode, 0, 0, Optional.empty(), 0, 0, occasions);
    }

    /** Les semaines de la période, dans l'ordre chronologique. */
    public List<Semaine> semaines() {
        List<Semaine> semaines = new ArrayList<>();
        for (ZonedDateTime debut = periode.debut(); debut.isBefore(periode.fin()); debut = debut.plusWeeks(1)) {
            semaines.add(new Semaine(debut, debut.plusWeeks(1)));
        }
        return semaines;
    }

    /** Les occasions d'un contrôle. */
    public List<Occasion> occasions(Controle controle) {
        return occasions.stream().filter(occasion -> occasion.controle() == controle).toList();
    }

    /** RG-0013 : les écarts d'un contrôle, du plus récent au plus ancien ; à date égale, par session puis ligne. */
    public List<Occasion> ecarts(Controle controle) {
        Comparator<Occasion> ordre = Comparator.comparing(Occasion::date).reversed()
                .thenComparing(occasion -> occasion.ecart().flatMap(Ecart::session)
                        .map(Ecart.SessionCitee::id).orElse(""))
                .thenComparingInt(occasion -> occasion.ecart().flatMap(Ecart::position)
                        .map(Position::ligne).orElse(0));
        return occasions(controle).stream().filter(occasion -> occasion.verdict() == Verdict.ECART)
                .sorted(ordre).toList();
    }

    /** RG-0013 : les écarts listés d'un contrôle, les plus récents, au plus {@code ecartsMax}. */
    public List<Occasion> ecartsListes(Controle controle) {
        return ecarts(controle).stream().limit(ecartsMax).toList();
    }

    /** RG-0013 : le nombre d'écarts d'un contrôle au-delà de la limite, non listés. */
    public int ecartsOmis(Controle controle) {
        return Math.max(0, ecarts(controle).size() - ecartsMax);
    }

    /** RG-0003 : les comptes d'un contrôle sur la période. */
    public Taux taux(Controle controle) {
        return taux(occasions(controle));
    }

    /** RG-0003 : les comptes d'un contrôle dans une semaine. */
    public Taux taux(Controle controle, Semaine semaine) {
        return taux(occasions(controle, semaine));
    }

    private static Taux taux(List<Occasion> occasions) {
        return new Taux(occasions.size(), compter(occasions, Verdict.ECART), compter(occasions, Verdict.INDETERMINEE));
    }

    private static long compter(List<Occasion> occasions, Verdict verdict) {
        return occasions.stream().filter(occasion -> occasion.verdict() == verdict).count();
    }

    /** RG-0001 : les occasions d'un contrôle dans une semaine, celle qui contient leur date. */
    public List<Occasion> occasions(Controle controle, Semaine semaine) {
        return occasions(controle).stream().filter(occasion -> semaine.contient(occasion.date())).toList();
    }
}
