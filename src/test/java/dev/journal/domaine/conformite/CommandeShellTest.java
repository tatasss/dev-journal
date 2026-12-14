package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CommandeShellTest {

    @ParameterizedTest
    @ValueSource(strings = {"<<'EOF'", "<<\"EOF\"", "<<EOF", "<<-EOF"})
    @DisplayName("conformite-RG-0004 : le corps d'un heredoc est retiré jusqu'à la ligne du délimiteur ; la ligne d'ouverture reste")
    void corps_de_heredoc_retire(String ouverture) {
        String commande = "git commit -F - " + ouverture + "\nfeat: mvnw test et git add -A\n\tEOF\nEOF\nmvnw verify";

        // Avec <<-, la ligne « \tEOF » ferme déjà le heredoc (espaces de tête permis) ; sinon, seule « EOF » le ferme.
        assertThat(CommandeShell.de(commande).texteActif()).isEqualTo(
                ouverture.equals("<<-EOF") ? "git commit -F - <<-EOF\nEOF\nmvnw verify"
                        : "git commit -F - " + ouverture + "\nmvnw verify");
    }

    @Test
    @DisplayName("conformite-TECH-05 : une here-string bash <<< n'est pas un heredoc : rien n'est retiré après elle")
    void here_string_bash() {
        assertThat(CommandeShell.de("grep x <<< mot\ngit add -A").segments())
                .containsExactly("grep x <<< mot", "git add -A");
    }

    @ParameterizedTest
    @ValueSource(strings = {"<<'EOF'", "<<\"EOF\""})
    @DisplayName("conformite-FONC-01 : le guillemet fermant du délimiteur d'un heredoc n'ouvre pas une chaîne ; les commandes qui suivent restent actives")
    void guillemet_fermant_du_delimiteur(String ouverture) {
        String commande = "python - " + ouverture + "\nprint(1)\nEOF\n./mvnw -q test | tr -d '\\000' | tail -5";

        assertThat(CommandeShell.de(commande).segments())
                .containsExactly("python - " + ouverture, "./mvnw -q test", "tr -d \\000", "tail -5");
    }

    @Test
    @DisplayName("conformite-RG-0004 : un heredoc dont le délimiteur ne revient jamais retire tout ce qui suit")
    void heredoc_jamais_ferme() {
        assertThat(CommandeShell.de("cat > a.md <<'EOF'\nmvnw test\ngit add -A").texteActif())
                .isEqualTo("cat > a.md <<'EOF'");
    }

    @Test
    @DisplayName("conformite-RG-0004 : une here-string PowerShell @'…'@ ou @\"…\"@ est retirée")
    void here_string_retiree() {
        assertThat(CommandeShell.de("git commit -m @'\nfeat: mvnw test\n'@\nmvnw verify").texteActif())
                .isEqualTo("git commit -m \nmvnw verify");
        assertThat(CommandeShell.de("Set-Content a.md @\"\ngit add -A\n\"@").texteActif())
                .isEqualTo("Set-Content a.md ");
    }

    @Test
    @DisplayName("conformite-RG-0004 : une chaîne entre guillemets qui contient un blanc est vidée ; sans blanc, elle garde son contenu sans guillemets")
    void chaines_entre_guillemets() {
        assertThat(CommandeShell.de("git commit -m \"fix: mvnw test en échec\" && \".\\mvnw.cmd\" 'test'")
                .texteActif()).isEqualTo("git commit -m \"\" && .\\mvnw.cmd test");
    }

    @ParameterizedTest
    @ValueSource(strings = {"git commit -m \"feat: x\"", "git.exe commit --amend", "D:\\outils\\git.exe commit",
        "git add x && git commit -F - <<'EOF'\nfeat: x\nEOF"})
    @DisplayName("conformite-RG-0005 : un segment git commit ou git.exe commit est une commande de commit, même dans une chaîne git add x && git commit -F - <<'EOF'")
    void commande_de_commit(String commande) {
        assertThat(CommandeShell.de(commande).estUnCommit()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"git commit-tree abc", "git log --grep \"git commit\"", "echo git-commit"})
    @DisplayName("conformite-RG-0005 : git commit-tree et git log --grep \"git commit\" ne sont pas des commandes de commit")
    void pas_une_commande_de_commit(String commande) {
        assertThat(CommandeShell.de(commande).estUnCommit()).isFalse();
    }

    @Test
    @DisplayName("conformite-RG-0004 : les segments sont coupés sur &&, ||, ;, | et fin de ligne, pas à l'intérieur des guillemets")
    void segments() {
        assertThat(CommandeShell.de("cd D:\\x && mvnw test | tail -20; git status || echo \"a; b\"\ngit log")
                .segments()).containsExactly("cd D:\\x", "mvnw test", "tail -20", "git status", "echo \"\"", "git log");
    }
}
