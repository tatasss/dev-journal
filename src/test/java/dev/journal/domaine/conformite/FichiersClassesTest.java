package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FichiersClassesTest {

    @ParameterizedTest
    @ValueSource(strings = {"src/test/java/SemaineTest.java", "tests/a.py", "web/__tests__/a.js", "SemaineIT.java",
            "a_test.go", "a.test.ts", "a.spec.js", "test_a.py"})
    @DisplayName("conformite-RG-0006 : SemaineTest.java, tests/a.py, __tests__/a.js, SemaineIT.java, a_test.go, a.test.ts, a.spec.js, test_a.py sont des tests")
    void tests(String chemin) {
        assertThat(FichiersClasses.PAR_DEFAUT.estTest(chemin)).isTrue();
        assertThat(FichiersClasses.PAR_DEFAUT.estCode(chemin)).isFalse();
    }
}
