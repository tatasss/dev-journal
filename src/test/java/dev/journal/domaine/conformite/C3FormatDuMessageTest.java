package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class C3FormatDuMessageTest {

    private static final Instant AUTEUR = Instant.parse("2026-12-08T09:15:00Z");
    private static final String CLAUDE = "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>";

    private static CommitDuDepot commit(String message) {
        return new CommitDuDepot("abc1234def", "abc1234", AUTEUR, AUTEUR.plusSeconds(60), message, false, List.of());
    }

    private static List<Verdict> verdicts(String... messages) {
        return C3FormatDuMessage.PAR_DEFAUT.occasions(List.of(messages).stream().map(C3FormatDuMessageTest::commit)
                .toList()).stream().map(Occasion::verdict).toList();
    }

    @Test
    @DisplayName("conformite-RG-0008 : feat: x avec Refs: rapportHebdo-RG-0001 respecte la règle")
    void feat_avec_refs() {
        assertThat(verdicts("feat: x\n\nRefs: rapportHebdo-RG-0001\n\n" + CLAUDE)).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0008 : un commit sans ligne Co-Authored-By … Claude n'est pas une occasion ; casse ignorée sur la mention")
    void sans_mention_de_claude() {
        assertThat(verdicts("docs: x", "docs: y\n\nCo-Authored-By: Alice <a@example.invalid>",
                "docs: z\n\nco-authored-by: claude <noreply@anthropic.com>")).containsExactly(Verdict.RESPECT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ajoute x", "feature: x", "feat(x): y", "feat:x", "feat: "})
    @DisplayName("conformite-RG-0008 : Ajoute x, feature: x, feat(x): y, feat:x, feat: (résumé vide) sont des écarts « type absent ou inconnu »")
    void type_absent_ou_inconnu(String premiereLigne) {
        assertThat(C3FormatDuMessage.PAR_DEFAUT.occasions(List.of(commit(premiereLigne
                + "\n\nRefs: rapportHebdo-RG-0001\n\n" + CLAUDE)))).singleElement()
                .satisfies(occasion -> assertThat(occasion.ecart().orElseThrow().forme())
                        .isEqualTo("type absent ou inconnu"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"fix: x\n\n", "fix: x\n\nRefs:\n\n", "fix: x\n\nRefs: \n\n"})
    @DisplayName("conformite-RG-0008 : fix: x sans ligne Refs: est un écart « Refs absent » ; Refs: sans identifiant aussi")
    void refs_absent(String debut) {
        assertThat(C3FormatDuMessage.PAR_DEFAUT.occasions(List.of(commit(debut + CLAUDE)))).singleElement()
                .satisfies(occasion -> assertThat(occasion.ecart().orElseThrow().forme()).isEqualTo("Refs absent"));
    }

    @Test
    @DisplayName("conformite-RG-0008 : un commit de merge n'est pas une occasion")
    void merge() {
        CommitDuDepot merge = new CommitDuDepot("abc1234def", "abc1234", AUTEUR, AUTEUR, "Merge branch 'x'\n\n"
                + CLAUDE, true, List.of());

        assertThat(C3FormatDuMessage.PAR_DEFAUT.occasions(List.of(merge))).isEmpty();
    }
}
