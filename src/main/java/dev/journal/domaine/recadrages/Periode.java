package dev.journal.domaine.recadrages;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

/** recadrages-RG-0001 : plusieurs semaines consécutives, au sens de rapportHebdo-RG-0001. */
public record Periode(ZonedDateTime debut, ZonedDateTime fin) {

    /**
     * Les {@code semaines} semaines dont la dernière se termine à {@code dateFin}. Le début est calculé en dates
     * locales, jamais en heures : une période peut traverser un changement d'heure.
     */
    public static Periode seTerminantLe(LocalDate dateFin, int semaines, ReglageReset reglage, ZoneId zone) {
        Semaine premiere = Semaine.seTerminantLe(dateFin.minusWeeks(semaines - 1L), reglage, zone);
        Semaine derniere = Semaine.seTerminantLe(dateFin, reglage, zone);
        return new Periode(premiere.debut(), derniere.fin());
    }

    /** Le début est inclus, la fin exclue, comme pour une semaine. */
    public boolean contient(Instant instant) {
        return !instant.isBefore(debut.toInstant()) && instant.isBefore(fin.toInstant());
    }

    /** RG-0009 : la semaine de la période qui contient cet instant ; aucune s'il est hors de la période. */
    public Optional<Semaine> semaineDe(Instant instant) {
        for (ZonedDateTime finSemaine = fin; finSemaine.isAfter(debut); finSemaine = finSemaine.minusWeeks(1)) {
            Semaine semaine = new Semaine(finSemaine.minusWeeks(1), finSemaine);
            if (semaine.contient(instant)) {
                return Optional.of(semaine);
            }
        }
        return Optional.empty();
    }
}
