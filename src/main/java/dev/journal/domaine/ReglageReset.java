package dev.journal.domaine;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Jour et heure du reset hebdomadaire du forfait, qui bornent les semaines (RG-0001). */
public record ReglageReset(DayOfWeek jour, LocalTime heure) {

    public static final ReglageReset PAR_DEFAUT = new ReglageReset(DayOfWeek.SUNDAY, LocalTime.of(11, 0));
}
