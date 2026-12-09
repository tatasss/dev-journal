package dev.journal.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Frontières de l'hexagone (D-0001) et horloge injectée (D-0009).
 * Les règles tolèrent un package encore vide : le squelette n'a pas de code.
 */
@AnalyzeClasses(packages = "dev.journal", importOptions = ImportOption.DoNotIncludeTests.class)
class HexagoneTest {

    @ArchTest
    static final ArchRule le_domaine_ne_depend_que_du_jdk =
            noClasses().that().resideInAPackage("dev.journal.domaine..")
                    .should().dependOnClassesThat()
                    .resideOutsideOfPackages("dev.journal.domaine..", "java..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule l_application_ne_depend_pas_des_adaptateurs =
            noClasses().that().resideInAPackage("dev.journal.application..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("dev.journal.adaptateur..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule l_application_ne_depend_que_du_domaine_et_du_jdk =
            noClasses().that().resideInAPackage("dev.journal.application..")
                    .should().dependOnClassesThat()
                    .resideOutsideOfPackages("dev.journal.application..", "dev.journal.domaine..", "java..")
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule le_temps_passe_par_une_horloge_injectee =
            noClasses()
                    .should().callMethodWhere(HorlogeEnDur.APPEL_NOW_SANS_HORLOGE)
                    .orShould().callMethod(System.class, "currentTimeMillis")
                    .orShould().callMethod(System.class, "nanoTime")
                    .because("D-0009 : le temps passe toujours par un java.time.Clock injecté")
                    .allowEmptyShould(true);
}
