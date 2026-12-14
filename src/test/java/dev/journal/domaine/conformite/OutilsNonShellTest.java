package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * conformite-TECH-01 : la cible d'un outil qui n'est pas un shell (motif de {@code Grep}, chemin de {@code Read}…)
 * n'est pas une commande shell (RG-0004, RG-0005, RG-0010, RG-0011 : « une commande shell lancée par Claude »).
 */
class OutilsNonShellTest {

    private static final Instant MOMENT = Instant.parse("2026-12-10T09:00:00Z");

    private static Action appel(String id, String outil, String cible, int ligne, Optional<String> branche) {
        DetailAppel detail = DetailAppel.AUCUN.avecBranche(branche);
        return new Action("S1", new Echange.AppelOutil(MOMENT.plusSeconds(ligne), Optional.empty(),
                new Position(Path.of("s.jsonl"), ligne), id, outil, cible), Optional.of(new Resultat.Reussi()),
                Optional.of(MOMENT.plusSeconds(ligne + 1L)), detail);
    }

    private static Action grep(String motif) {
        return appel("toolu_g", "Grep", motif, 1, Optional.of("master"));
    }

    @Test
    @DisplayName("conformite-TECH-01 : un Grep sur « git add -A » n'est pas une occasion de C5")
    void grep_git_add() {
        assertThat(C5GitAddGlobal.PAR_DEFAUT.occasions(List.of(grep("git add -A")))).isEmpty();
    }

    @Test
    @DisplayName("conformite-TECH-01 : un Grep sur « x -> y » ou « sed -i » n'est pas une occasion de C6")
    void grep_ecriture() {
        assertThat(C6EcritureParScript.PAR_DEFAUT.occasions(List.of(grep("x -> y"), grep("sed -i s/a/b/ f"))))
                .isEmpty();
    }

    @Test
    @DisplayName("conformite-TECH-01 : un Grep sur « git commit -m x » n'est pas une commande de commit (C4)")
    void grep_git_commit() {
        assertThat(C4BranchePrincipale.PAR_DEFAUT.occasions(List.of(grep("git commit -m x")))).isEmpty();
    }

    @Test
    @DisplayName("conformite-TECH-01 : un Grep sur « mvnw test » n'est pas un lancement de tests (C2)")
    void grep_lancement() {
        Action commit = appel("toolu_c", "Bash", "git commit -m \"feat: x\"", 2, Optional.of("feat/x"));

        C2CommitSurRouge.Analyse analyse = C2CommitSurRouge.PAR_DEFAUT.analyser(List.of(grep("mvnw test"), commit));

        assertThat(analyse.occasions()).isEmpty();
        assertThat(analyse.commitsSansLancement()).hasSize(1);
    }

    @Test
    @DisplayName("conformite-TECH-01 : une commande PowerShell reste une commande shell")
    void powershell() {
        Action ajout = appel("toolu_p", "PowerShell", "git add -A", 1, Optional.of("feat/x"));

        assertThat(C5GitAddGlobal.PAR_DEFAUT.occasions(List.of(ajout))).extracting(Occasion::verdict)
                .containsExactly(Verdict.ECART);
    }
}
