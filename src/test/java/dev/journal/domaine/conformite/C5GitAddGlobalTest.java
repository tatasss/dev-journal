package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class C5GitAddGlobalTest {

    static Action shell(String commande, Resultat resultat) {
        Instant moment = Instant.parse("2026-12-10T09:00:00Z");
        return new Action("S1", new Echange.AppelOutil(moment, Optional.empty(), new Position(Path.of("s.jsonl"), 3),
                "toolu_1", "Bash", commande), Optional.of(resultat), Optional.of(moment.plusSeconds(1)),
                DetailAppel.AUCUN);
    }

    private static List<Verdict> verdicts(String commande) {
        return C5GitAddGlobal.PAR_DEFAUT.occasions(List.of(shell(commande, new Resultat.Reussi()))).stream()
                .map(Occasion::verdict).toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"git add -A", "git add --all", "git add ."})
    @DisplayName("conformite-RG-0010 : git add -A, git add --all et git add . sont des écarts")
    void ajouts_globaux(String commande) {
        assertThat(verdicts(commande)).containsExactly(Verdict.ECART);
    }

    @ParameterizedTest
    @ValueSource(strings = {"git add src/A.java docs/b.md", "git add -Av", "git add ./"})
    @DisplayName("conformite-RG-0010 : git add de fichiers nommés, git add -Av et git add ./ respectent la règle avec la liste par défaut")
    void ajouts_nommes(String commande) {
        assertThat(verdicts(commande)).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0010 : un appel shell sans commande lue n'est pas une occasion (ajouté en revue technique, conformite-TECH-06)")
    void appel_shell_sans_commande() {
        Instant moment = Instant.parse("2026-12-10T09:00:00Z");
        Action sansCommande = new Action("S1", new Echange.AppelOutil(moment, Optional.empty(),
                new Position(Path.of("s.jsonl"), 3), "toolu_1", "Bash", Optional.empty()),
                Optional.of(new Resultat.Reussi()), Optional.of(moment.plusSeconds(1)), DetailAppel.AUCUN);

        assertThat(C5GitAddGlobal.PAR_DEFAUT.occasions(List.of(sansCommande))).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0010 : git add x && git add -A est une seule occasion, en écart")
    void deux_git_add() {
        assertThat(verdicts("git add x && git add -A")).containsExactly(Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0010 : un git add refusé, en erreur ou interrompu est une occasion")
    void git_add_non_execute() {
        List<Action> actions = List.of(
                shell("git add -A", new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"), Optional.empty(),
                        Optional.empty())),
                shell("git add -A", new Resultat.Erreur("x")), shell("git add -A", new Resultat.Interrompu()));

        assertThat(C5GitAddGlobal.PAR_DEFAUT.occasions(actions)).hasSize(3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"git commit -m \"pas de git add -A\"", "cat > a.md <<'EOF'\ngit add .\nEOF"})
    @DisplayName("conformite-RG-0010 : un message de commit ou un corps de heredoc qui cite git add n'est pas une occasion")
    void git_add_cite(String commande) {
        assertThat(verdicts(commande)).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C5 cite la commande, à la position de l'appel")
    void ecart_cite_la_commande() {
        assertThat(C5GitAddGlobal.PAR_DEFAUT.occasions(List.of(shell("git add -A && git commit", new Resultat.Reussi()))))
                .singleElement().satisfies(occasion -> {
                    Ecart ecart = occasion.ecart().orElseThrow();
                    assertThat(ecart.commande()).contains("git add -A && git commit");
                    assertThat(ecart.position()).contains(new Position(Path.of("s.jsonl"), 3));
                });
    }

    @Test
    @DisplayName("conformite-RG-0010 : une liste d'arguments réglée remplace la liste par défaut")
    void arguments_regles() {
        C5GitAddGlobal regle = new C5GitAddGlobal(List.of("-u"));

        assertThat(regle.occasions(List.of(shell("git add -u", new Resultat.Reussi()),
                shell("git add -A", new Resultat.Reussi())))).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART, Verdict.RESPECT);
    }
}
