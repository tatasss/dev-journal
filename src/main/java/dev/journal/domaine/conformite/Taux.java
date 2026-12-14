package dev.journal.domaine.conformite;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/** RG-0003 : les comptes d'une case du bilan et son taux de respect. */
public record Taux(long occasions, long ecarts, long indeterminees) {

    /**
     * (occasions − écarts − indéterminées) ÷ (occasions − indéterminées), en pourcentage arrondi à l'unité, moitié
     * vers le haut ; vide sans occasion déterminée (« sans occasion », jamais 0 % ni 100 %).
     */
    public Optional<Integer> pourcentage() {
        long determinees = occasions - indeterminees;
        if (determinees == 0) {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf((determinees - ecarts) * 100L)
                .divide(BigDecimal.valueOf(determinees), 0, RoundingMode.HALF_UP).intValueExact());
    }
}
