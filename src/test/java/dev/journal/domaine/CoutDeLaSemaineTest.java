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

    @Test
    @DisplayName("RG-0006 : une session « non répartissable » est exclue du total")
    void non_repartissable_exclu() {
        CoutDeLaSemaine total = CoutDeLaSemaine.de(List.of(connu("1.00"), new Cout.NonRepartissable()));

        assertThat(total).isEqualTo(new CoutDeLaSemaine(Optional.of(new BigDecimal("1.00")), 1, 2));
    }

    @Test
    @DisplayName("RG-0006 : sans aucun coût connu, le total est « non disponible », pas 0 $")
    void aucun_cout_connu() {
        CoutDeLaSemaine total = CoutDeLaSemaine.de(List.of(new Cout.NonRepartissable()));

        assertThat(total).isEqualTo(new CoutDeLaSemaine(Optional.empty(), 0, 1));
    }

    @Test
    @DisplayName("RG-0006 : les montants s'additionnent sans erreur d'arrondi")
    void addition_exacte() {
        assertThat(CoutDeLaSemaine.de(List.of(connu("0.10"), connu("0.20"))).montant())
                .contains(new BigDecimal("0.30"));
    }

    private static Cout connu(String montant) {
        return new Cout.Connu(new BigDecimal(montant));
    }
}
