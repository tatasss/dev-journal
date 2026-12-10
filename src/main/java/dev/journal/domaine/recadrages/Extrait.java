package dev.journal.domaine.recadrages;

import dev.journal.domaine.Projet;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * RG-0010 : une occurrence située, pour que le lecteur la retrouve : projet, session (identifiant et titre affiché),
 * date et heure locales ; la position (fichier, ligne) est celle de l'occurrence. Un recadrage ou une interruption
 * porte aussi son contexte.
 */
public record Extrait(Occurrence occurrence, Optional<Projet> projet, String idSession, String titreSession,
                      LocalDateTime moment, Optional<Contexte> contexte) {
}
