package dev.journal.domaine;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;

/** Semaine de rapport : du reset (inclus) au reset suivant (exclu), en heure locale (RG-0001). */
public record Semaine(ZonedDateTime debut, ZonedDateTime fin) {

    public static Semaine seTerminantLe(LocalDate dateFin, ReglageReset reglage, ZoneId zone) {
        return new Semaine(
                ZonedDateTime.of(dateFin.minusWeeks(1), reglage.heure(), zone),
                ZonedDateTime.of(dateFin, reglage.heure(), zone));
    }

    public static Semaine derniereComplete(Instant maintenant, ReglageReset reglage, ZoneId zone) {
        LocalDate dateFin = maintenant.atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(reglage.jour()));
        Semaine candidate = seTerminantLe(dateFin, reglage, zone);
        if (candidate.fin().toInstant().isAfter(maintenant)) {
            return seTerminantLe(dateFin.minusWeeks(1), reglage, zone);
        }
        return candidate;
    }

    public Duration duree() {
        return Duration.between(debut, fin);
    }

    public boolean contient(Instant instant) {
        return !instant.isBefore(debut.toInstant()) && instant.isBefore(fin.toInstant());
    }
}
