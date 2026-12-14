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

    @ParameterizedTest
    @ValueSource(strings = {"./mvnw test-compile pitest:mutationCoverage", "mvnw compile -Dtest=X", "mvnw package",
        "git commit -m \"fix: mvnw test en échec\""})
    @DisplayName("conformite-RG-0004 : mvnw test-compile, mvnw compile -Dtest=X, mvnw package et un message de commit qui cite mvnw test n'en sont pas")
    void pas_des_lancements(String commande) {
        assertThat(LancementTests.PAR_DEFAUT.reconnait(commande)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"gradlew test", "pytest", "python -m unittest", "npm test", "npm run test", "vitest",
        "jest", "go test ./...", "cargo test", "dotnet test", "cd D:\\x && mvnw test | tail -20"})
    @DisplayName("conformite-RG-0004 : gradlew test, pytest, python -m unittest, npm test, npm run test, vitest, jest, go test, cargo test, dotnet test, et mvnw test au milieu d'une chaîne en sont")
    void autres_outils(String commande) {
        assertThat(LancementTests.PAR_DEFAUT.reconnait(commande)).isTrue();
    }

    @Test
    @DisplayName("conformite-RG-0004 : une liste de motifs réglée remplace la liste par défaut")
    void motifs_regles() {
        LancementTests regles = new LancementTests(List.of("\\bmake\\s+check\\b"));

        assertThat(regles.reconnait("make check")).isTrue();
        assertThat(regles.reconnait("mvnw test")).isFalse();
    }
}
