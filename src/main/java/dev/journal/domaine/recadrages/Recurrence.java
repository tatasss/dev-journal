package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** RG-0009 : combien de fois, dans combien de sessions, de projets et de semaines un motif se produit. */
public record Recurrence(int occurrences, int sessions, Set<Projet> projets, int semaines, Instant derniere) {

    public Recurrence {
        projets = Set.copyOf(projets);
    }

    /** {@code projetsDesSessions} : le projet de chaque session analysée. */
    public static Recurrence de(Motif motif, Map<String, Projet> projetsDesSessions, Periode periode) {
        Set<String> sessions = motif.traces().stream().map(Trace::idSession).flatMap(Optional::stream)
                .collect(Collectors.toSet());
        Set<Projet> projets = new LinkedHashSet<>();
        for (Trace trace : motif.traces()) {
            trace.projetConnu().or(() -> trace.idSession().map(projetsDesSessions::get)).ifPresent(projets::add);
        }
        long semaines = motif.traces().stream().map(trace -> periode.semaineDe(trace.moment()))
                .flatMap(Optional::stream).distinct().count();
        Instant derniere = motif.traces().stream().map(Trace::moment).max(Comparator.naturalOrder()).orElseThrow();
        return new Recurrence(motif.traces().size(), sessions.size(), projets, (int) semaines, derniere);
    }
}
