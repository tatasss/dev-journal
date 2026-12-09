package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TokensTest {

    @Test
    @DisplayName("RG-0005 : additionner deux consommations additionne chacun des quatre totaux séparément")
    void addition() {
        Tokens premier = new Tokens(1, 20, 300, 4_000);
        Tokens second = new Tokens(50_000, 600_000, 7_000_000, 80_000_000);

        assertThat(premier.plus(second)).isEqualTo(new Tokens(50_001, 600_020, 7_000_300, 80_004_000));
    }
}
