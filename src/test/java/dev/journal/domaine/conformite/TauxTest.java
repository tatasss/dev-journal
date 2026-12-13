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

    @Test
    @DisplayName("conformite-RG-0003 : 0 écart donne 100 % ; aucune occasion déterminée donne « sans occasion », même avec des indéterminées")
    void sans_ecart_et_sans_occasion() {
        assertThat(new Taux(5, 0, 0).pourcentage()).contains(100);
        assertThat(new Taux(0, 0, 0).pourcentage()).isEmpty();
        assertThat(new Taux(2, 0, 2).pourcentage()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0003 : tous en écart donne 0 %")
    void tous_en_ecart() {
        assertThat(new Taux(4, 4, 0).pourcentage()).contains(0);
    }

    @Test
    @DisplayName("conformite-RG-0003 : arrondi à l'unité la plus proche, moitié vers le haut (1 sur 8 respectées : 13 % ; 199 sur 200 : 100 %)")
    void arrondi() {
        assertThat(new Taux(8, 7, 0).pourcentage()).contains(13);
        assertThat(new Taux(200, 1, 0).pourcentage()).contains(100);
    }
}
