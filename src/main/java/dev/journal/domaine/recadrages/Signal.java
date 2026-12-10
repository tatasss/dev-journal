package dev.journal.domaine.recadrages;

import java.util.List;
import java.util.Optional;

/** Ce qu'une occurrence a de propre à sa catégorie (glossaire : Signal). */
public sealed interface Signal {

    /** RG-0002 : prompt humain qui contient au moins un marqueur, avec les marqueurs trouvés. */
    record Recadrage(String prompt, List<String> marqueurs) implements Signal {

        public Recadrage {
            marqueurs = List.copyOf(marqueurs);
        }
    }

    /** RG-0003 : ce que Claude faisait (l'outil, sinon « réponse en cours ») et le prompt humain rattaché. */
    record Interruption(Optional<Outil> outil, Optional<String> prompt) implements Signal {
    }

    /** RG-0004 : l'action bloquée (outil et cible de l'appel refusé) et le refus (origine, hook, message, catégorie). */
    record Refus(Resultat.Refus refus, Optional<Outil> outil) implements Signal {
    }

    /** RG-0005 : l'outil et la cible de l'appel que l'outil n'a pas pu exécuter, et le message d'erreur. */
    record ErreurOutil(Optional<Outil> outil, String message) implements Signal {
    }

    /** RG-0014 : la commande, le programme lancé, le code de sortie et la première ligne non vide de la sortie. */
    record CommandeEnEchec(Optional<String> commande, String programme, long code, Optional<String> premiereLigne)
            implements Signal {
    }

    /** Un outil et sa cible (commande, fichier…), vide si elle est inconnue. */
    record Outil(String nom, Optional<String> cible) {

        public Outil(String nom, String cible) {
            this(nom, Optional.of(cible));
        }
    }
}
