package dev.journal.domaine;

import java.time.Instant;

/** Un appel au modèle, compté une seule fois même s'il est enregistré en plusieurs morceaux (RG-0005). */
public record AppelModele(Instant horodatage, Tokens tokens) {
}
