package dev.journal.application.recadrages.port;

import java.time.LocalDate;

/** Un relevé déjà produit, désigné par la fin de sa dernière semaine et son nombre de semaines (RG-0011). */
public record ReleveExistant(LocalDate dateFin, int semaines) {
}
