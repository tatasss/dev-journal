package dev.journal.domaine.recadrages;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.Semaine;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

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
}
