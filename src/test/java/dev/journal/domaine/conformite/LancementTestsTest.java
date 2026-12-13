package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LancementTestsTest {

    @ParameterizedTest
    @ValueSource(strings = {"mvnw test", "./mvnw verify", ".\\mvnw.cmd test -Dtest=X", "mvn -q verify"})
    @DisplayName("conformite-RG-0004 : mvnw test, ./mvnw verify, .\\mvnw.cmd test -Dtest=X, mvn -q verify sont des lancements")
    void lancements_maven(String commande) {
        assertThat(LancementTests.PAR_DEFAUT.reconnait(commande)).isTrue();
    }
}
