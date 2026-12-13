package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Resultat;
import java.time.Instant;
import java.util.Optional;

/**
 * Un appel d'outil propre à sa session (RG-0012), avec son résultat, le moment de ce résultat et son détail : ce
 * que les contrôles examinent.
 */
public record Action(String idSession, Echange.AppelOutil appel, Optional<Resultat> resultat, Optional<Instant> fin,
                     DetailAppel detail) {

    /** Le moment de l'appel. */
    public Instant date() {
        return appel.horodatage();
    }
}
