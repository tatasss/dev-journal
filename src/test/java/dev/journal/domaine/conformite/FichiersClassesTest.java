package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

    @ParameterizedTest
    @ValueSource(strings = {"src/main/java/Semaine.java", "Contest.java", "a.py"})
    @DisplayName("conformite-RG-0006 : src/main/java/Semaine.java, Contest.java, a.py sont du code")
    void code(String chemin) {
        assertThat(FichiersClasses.PAR_DEFAUT.estCode(chemin)).isTrue();
        assertThat(FichiersClasses.PAR_DEFAUT.estTest(chemin)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"README.md", "conformite.feature", "pom.xml"})
    @DisplayName("conformite-RG-0006 : README.md, conformite.feature, pom.xml ne sont ni l'un ni l'autre")
    void ni_l_un_ni_l_autre(String chemin) {
        assertThat(FichiersClasses.PAR_DEFAUT.estCode(chemin)).isFalse();
        assertThat(FichiersClasses.PAR_DEFAUT.estTest(chemin)).isFalse();
    }

    @Test
    @DisplayName("conformite-RG-0006 : un chemin Windows est ramené à / avant le classement")
    void chemin_windows() {
        assertThat(FichiersClasses.PAR_DEFAUT.estTest("src\\test\\java\\Semaine.java")).isTrue();
    }

    @Test
    @DisplayName("conformite-RG-0006 : des listes réglées remplacent les listes par défaut")
    void listes_reglees() {
        FichiersClasses reglees = new FichiersClasses(java.util.List.of("^spec/"), java.util.List.of(".rb"));

        assertThat(reglees.estTest("spec/a.rb")).isTrue();
        assertThat(reglees.estTest("src/test/java/ATest.java")).isFalse();
        assertThat(reglees.estCode("lib/a.rb")).isTrue();
        assertThat(reglees.estCode("src/A.java")).isFalse();
    }
}
