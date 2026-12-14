package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Resultat;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/**
 * Un appel d'outil propre à sa session (RG-0012), avec son résultat, le moment de ce résultat et son détail : ce
 * que les contrôles examinent.
 */
public record Action(String idSession, Echange.AppelOutil appel, Optional<Resultat> resultat, Optional<Instant> fin,
                     DetailAppel detail) {

    /** Les outils shell observés (docs/session-format.md) : seule leur cible est une commande. */
    private static final Set<String> SHELLS = Set.of("Bash", "PowerShell");

    /**
     * RG-0004, RG-0005, RG-0010, RG-0011 : la commande d'un appel shell ; vide pour un autre outil, dont la cible
     * (motif de recherche, chemin…) n'est pas une commande (conformite-TECH-01).
     */
    public Optional<String> commande() {
        return SHELLS.contains(appel.nom()) ? appel.cible() : Optional.empty();
    }

    /** Le moment de l'appel. */
    public Instant date() {
        return appel.horodatage();
    }
}
