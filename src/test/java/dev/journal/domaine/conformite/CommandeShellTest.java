package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.DisplayName;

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
}
