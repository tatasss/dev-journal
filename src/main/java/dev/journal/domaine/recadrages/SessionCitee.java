package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.util.Optional;

/** RG-0010 : ce que le relevé cite d'une session analysée : son titre affiché et son projet. */
public record SessionCitee(String titre, Optional<Projet> projet) {
}
