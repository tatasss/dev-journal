package dev.journal.domaine;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Total indicatif de la semaine (RG-0006) : somme des coûts connus, absente si aucun ne l'est,
 * avec le nombre de sessions retenues sur le nombre de sessions de la semaine.
 */
public record CoutDeLaSemaine(Optional<BigDecimal> montant, int retenues, int sessions) {

    public static CoutDeLaSemaine de(List<Cout> couts) {
        List<BigDecimal> connus = couts.stream()
                .<BigDecimal>mapMulti((cout, retenu) -> {
                    if (cout instanceof Cout.Connu(BigDecimal montant)) {
                        retenu.accept(montant);
                    }
                })
                .toList();
        return new CoutDeLaSemaine(Optional.of(connus.stream().reduce(BigDecimal.ZERO, BigDecimal::add)),
                connus.size(), couts.size());
    }
}
