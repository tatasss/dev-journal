package dev.journal.domaine.conformite;

import dev.journal.domaine.recadrages.Resultat;
import java.util.Optional;

/** RG-0004 : l'issue d'un lancement de tests. */
public enum Issue {
    EN_ECHEC,
    REUSSIE,
    INCONNUE;

    /**
     * L'issue d'un appel reconnu comme lancement, d'après son résultat et son détail ; vide si l'appel n'est pas
     * un lancement (refusé ou arrêté avant exécution).
     */
    public static Optional<Issue> de(Optional<Resultat> resultat, DetailAppel detail) {
        if (resultat.orElse(null) instanceof Resultat.Reussi && !detail.echecCache()) {
            return Optional.of(REUSSIE);
        }
        return Optional.of(EN_ECHEC);
    }
}
