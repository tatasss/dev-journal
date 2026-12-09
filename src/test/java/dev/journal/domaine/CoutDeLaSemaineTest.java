package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CoutDeLaSemaineTest {

    @Test
    @DisplayName("RG-0006 : le total additionne les coûts connus et dit sur combien de sessions il porte")
    void total_des_couts_connus() {
        CoutDeLaSemaine total = CoutDeLaSemaine.de(List.of(
                connu("1.00"), connu("2.00"), connu("0.50"), connu("0.50"), new Cout.NonDisponible()));

        assertThat(total).isEqualTo(new CoutDeLaSemaine(Optional.of(new BigDecimal("4.00")), 4, 5));
    }

    private static Cout connu(String montant) {
        return new Cout.Connu(new BigDecimal(montant));
    }
}
