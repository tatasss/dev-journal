package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.InstructionsRepetees.Candidat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InstructionsRepeteesTest {

    private static final String TESTS = "lance les tests avant de commiter et montre le résultat";

    private final InstructionsRepetees parDefaut =
            new InstructionsRepetees(InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT, InstructionsRepetees.Seuils.PAR_DEFAUT);

    @Test
    @DisplayName("recadrages-RG-0006 : les mots vides par défaut sont ceux du cadrage technique, comparés après normalisation")
    void mots_vides_par_defaut() {
        assertThat(parDefaut.significatifs("Après le déjeuner, ÇA marche and THE build")).containsExactlyInAnyOrder(
                "dejeuner", "marche", "build");
        assertThat(InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT).hasSize(149).contains("apres", "deja", "ete", "your");
    }

    @Test
    @DisplayName("recadrages-RG-0006 : le nombre de mots d'un prompt (seuil de 200) compte tous les mots, mots vides compris")
    void nombre_de_mots() {
        assertThat(parDefaut.nombreDeMots("lance les tests et montre-moi le résultat, le résultat")).isEqualTo(10);
    }

    @Test
    @DisplayName("recadrages-RG-0006 : le nombre de mots significatifs (seuil de 4) compte les mots distincts hors mots vides")
    void nombre_de_mots_significatifs() {
        assertThat(parDefaut.significatifs("tests TESTS tests, lance le build et le déploiement")).hasSize(4);
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un prompt de 200 mots est comparé ; un prompt de 201 mots ne l'est pas")
    void seuil_de_200_mots() {
        String base = "lance les tests avant de commiter ";
        String deuxCents = base + "mot ".repeat(194);
        String deuxCentUn = deuxCents + "mot";

        assertThat(parDefaut.nombreDeMots(deuxCents)).isEqualTo(200);
        assertThat(parDefaut.proches(deuxCents, deuxCents)).isTrue();
        assertThat(parDefaut.proches(deuxCentUn, deuxCentUn)).isFalse();
    }

    @Test
    @DisplayName("recadrages-RG-0006 : deux prompts sont proches quand les mots communs font au moins 60 % des mots distincts des deux (60 % pile compte)")
    void soixante_pour_cent() {
        // Communs : lance, tests, build (3) ; distincts des deux : 5.
        assertThat(parDefaut.proches("lance les tests, le build et commit", "lance les tests, le build et deploie"))
                .isTrue();
        assertThat(parDefaut.proches("lance les tests du module", "corrige le build du site")).isFalse();
    }

    @Test
    @DisplayName("recadrages-RG-0006 : deux prompts à 59 % de mots communs ne sont pas proches")
    void cinquante_neuf_pour_cent() {
        // 10 mots communs, 4 et 3 mots propres : 10 / 17 = 58,8 %, arrondi à 59 %.
        String communs = "alpha bravo charlie delta echo foxtrot golf hotel india juliett ";
        assertThat(parDefaut.proches(communs + "kilo lima mike november", communs + "oscar papa quebec")).isFalse();
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un prompt de 3 mots significatifs n'est proche d'aucun autre, même identique")
    void trois_mots_significatifs() {
        assertThat(parDefaut.proches("lance les tests et le build", "lance les tests et le build")).isFalse();
    }

    @Test
    @DisplayName("recadrages-RG-0006 : les prompts sont pris dans l'ordre chronologique, puis par identifiant de session à égalité")
    void ordre_chronologique() {
        Candidat tardif = candidat("S1", 120, TESTS);
        Candidat s2 = candidat("S2", 60, TESTS);
        Candidat s3 = candidat("S3", 60, TESTS);

        assertThat(parDefaut.groupes(List.of(tardif, s3, s2))).singleElement()
                .extracting(InstructionsRepetees.Groupe::prompts).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(s2, s3, tardif);
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un prompt libre ouvre un groupe ; les prompts suivants libres et proches de lui s'y ajoutent")
    void ouverture_d_un_groupe() {
        Candidat a = candidat("S1", 0, TESTS);
        Candidat autre = candidat("S2", 30, "corrige la faute dans le titre du rapport");
        Candidat b = candidat("S2", 60, TESTS);

        assertThat(parDefaut.groupes(List.of(a, autre, b))).extracting(InstructionsRepetees.Groupe::prompts)
                .containsExactly(List.of(a, b));
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un prompt proche d'un membre du groupe mais pas de celui qui l'a ouvert n'y entre pas")
    void jamais_de_proche_en_proche() {
        Candidat a = candidat("A", 0, "alpha bravo charlie delta echo");
        Candidat b = candidat("B", 60, "alpha bravo charlie delta foxtrot");
        Candidat c = candidat("C", 120, "alpha bravo charlie foxtrot golf");

        assertThat(parDefaut.groupes(List.of(a, b, c))).extracting(InstructionsRepetees.Groupe::prompts)
                .containsExactly(List.of(a, b));
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un prompt déjà dans un groupe n'en ouvre pas et n'entre dans aucun autre")
    void un_seul_groupe_par_prompt() {
        Candidat a = candidat("A", 0, "alpha bravo charlie delta echo");
        Candidat b = candidat("B", 60, "alpha bravo charlie delta foxtrot");
        Candidat c = candidat("C", 120, "alpha bravo charlie delta foxtrot");

        assertThat(parDefaut.groupes(List.of(a, b, c))).extracting(InstructionsRepetees.Groupe::prompts)
                .containsExactly(List.of(a, b, c));
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un groupe dont tous les prompts viennent d'une seule session n'est pas une instruction répétée")
    void une_seule_session() {
        assertThat(parDefaut.groupes(List.of(candidat("S1", 0, TESTS), candidat("S1", 60, TESTS)))).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0006 : un groupe de prompts venant de 2 sessions est une instruction répétée et donne tous ses prompts")
    void deux_sessions() {
        Candidat premier = candidat("S1", 0, TESTS);
        Candidat second = candidat("S1", 60, TESTS);
        Candidat autreSession = candidat("S2", 120, TESTS);

        assertThat(parDefaut.groupes(List.of(premier, second, autreSession)))
                .extracting(InstructionsRepetees.Groupe::prompts).containsExactly(List.of(premier, second, autreSession));
    }

    private static Candidat candidat(String session, int secondes, String texte) {
        Instant quand = Instant.parse("2026-12-10T09:00:00Z").plusSeconds(secondes);
        return new Candidat(session, new Echange.Prompt(quand, Optional.of(session + "-" + secondes),
                new Position(Path.of(session + ".jsonl"), secondes + 1), texte));
    }

    @Test
    @DisplayName("recadrages-RG-0006 : l'ordre des mots ne compte pas")
    void ordre_des_mots() {
        assertThat(parDefaut.proches("lance les tests avant de commiter et montre le résultat",
                "montre le résultat, commiter avant : tests lance")).isTrue();
    }
}
