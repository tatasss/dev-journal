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
        if (resultat.isEmpty()) {
            return Optional.of(INCONNUE);
        }
        return switch (resultat.get()) {
            case Resultat.Refus refus -> Optional.empty();
            case Resultat.Erreur erreur -> detail.arretAvantExecution() ? Optional.empty() : Optional.of(INCONNUE);
            case Resultat.Interrompu interrompu -> Optional.of(INCONNUE);
            case Resultat.EchecCommande echec -> Optional.of(EN_ECHEC);
            case Resultat.Reussi reussi -> Optional.of(detail.echecCache() ? EN_ECHEC : apresCodeZero(detail));
        };
    }

    /** En arrière-plan, le code 0 dit seulement que la tâche est lancée : seule une fin {@code failed} conclut. */
    private static Issue apresCodeZero(DetailAppel detail) {
        if (!detail.arrierePlan()) {
            return REUSSIE;
        }
        return detail.finDeTache().filter("failed"::equals).isPresent() ? EN_ECHEC : INCONNUE;
    }
}
