package dev.journal.domaine.recadrages;

import java.util.List;

/** Ce qu'une occurrence a de propre à sa catégorie (glossaire : Signal). */
public sealed interface Signal {

    /** RG-0002 : prompt humain qui contient au moins un marqueur, avec les marqueurs trouvés. */
    record Recadrage(String prompt, List<String> marqueurs) implements Signal {

        public Recadrage {
            marqueurs = List.copyOf(marqueurs);
        }
    }
}
