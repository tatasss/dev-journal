package dev.journal.application;

import java.util.List;

/**
 * Ce que rend un lancement programmé (RG-0012, D-0018) : les rapports produits, du plus ancien au plus récent, et
 * ceux qui n'ont pas pu l'être.
 */
public record Lancement(List<RapportProduit> produits, List<EchecProduction> echecs) {
}
