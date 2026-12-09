package dev.journal.application;

import dev.journal.domaine.Projet;
import java.time.LocalDate;

/** Rapport que le lancement programmé n'a pas pu produire (RG-0012, D-0018) ; la cause est le message de l'erreur. */
public record EchecProduction(Projet projet, LocalDate dateFin, String cause) {
}
