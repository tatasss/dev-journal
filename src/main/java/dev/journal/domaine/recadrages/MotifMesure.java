package dev.journal.domaine.recadrages;

import java.util.Comparator;

/** RG-0009 : un motif et sa récurrence, dans l'ordre où le relevé les liste. */
public record MotifMesure(Motif motif, Recurrence recurrence) {

    /** Sessions décroissant, occurrences décroissant, dernière occurrence la plus récente, puis clé (ordre stable). */
    public static final Comparator<MotifMesure> ORDRE = Comparator
            .comparingInt((MotifMesure mesure) -> mesure.recurrence().sessions()).reversed()
            .thenComparing(Comparator.comparingInt((MotifMesure mesure) -> mesure.recurrence().occurrences())
                    .reversed())
            .thenComparing(Comparator.comparing((MotifMesure mesure) -> mesure.recurrence().derniere()).reversed())
            .thenComparing(mesure -> mesure.motif().cle());
}
