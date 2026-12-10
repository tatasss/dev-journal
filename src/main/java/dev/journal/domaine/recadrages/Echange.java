package dev.journal.domaine.recadrages;

import java.time.Instant;
import java.util.Optional;

/**
 * Une entrée d'une session qui compte pour le relevé, dans l'ordre du fichier. L'identifiant de son entrée, s'il est
 * connu, sert à reconnaître la même entrée recopiée dans une autre session (RG-0007).
 */
public sealed interface Echange {

    Instant horodatage();

    Optional<String> idEntree();

    Position position();

    /** Prompt humain (rapportHebdo-RG-0004), avec son texte. */
    record Prompt(Instant horodatage, Optional<String> idEntree, Position position, String texte) implements Echange {
    }

    /** Réponse en texte de Claude. */
    record Reponse(Instant horodatage, Optional<String> idEntree, Position position, String texte) implements Echange {
    }

    /** RG-0003 : l'utilisateur arrête Claude pendant qu'il répond ou qu'il exécute un outil. */
    record Interruption(Instant horodatage, Optional<String> idEntree, Position position) implements Echange {
    }

    /** Résultat d'un appel d'outil, relié à l'appel par son identifiant. */
    record ResultatOutil(Instant horodatage, Optional<String> idEntree, Position position, String idAppel,
                         Resultat resultat) implements Echange {
    }

    /** Appel d'outil par Claude : son identifiant, le nom de l'outil et sa cible (commande, fichier…), vide si elle est inconnue. */
    record AppelOutil(Instant horodatage, Optional<String> idEntree, Position position, String id, String nom,
                      Optional<String> cible) implements Echange {

        public AppelOutil(Instant horodatage, Optional<String> idEntree, Position position, String id, String nom,
                          String cible) {
            this(horodatage, idEntree, position, id, nom, Optional.of(cible));
        }
    }
}
