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

    /** Un outil et sa cible (commande, fichier…). */
    record Outil(String nom, String cible) {
    }
}
