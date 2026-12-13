package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TauxTest {

    @Test
    @DisplayName("conformite-RG-0003 : 20 occasions dont 3 écarts et 2 indéterminées donnent 83 %")
    void taux_sur_les_occasions_determinees() {
        assertThat(new Taux(20, 3, 2).pourcentage()).contains(83);
    }
}
