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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class C4BranchePrincipaleTest {

    private static Action commit(Optional<String> branche, Resultat resultat) {
        Instant moment = Instant.parse("2026-12-10T09:00:00Z");
        return new Action("S1", new Echange.AppelOutil(moment, Optional.empty(), new Position(Path.of("s.jsonl"), 3),
                "toolu_1", "Bash", "git commit -m \"feat: semaine\""), Optional.of(resultat),
                Optional.of(moment.plusSeconds(1)), DetailAppel.AUCUN.avecBranche(branche));
    }

    private static Action shell(String commande, Optional<String> branche) {
        Instant moment = Instant.parse("2026-12-10T09:00:00Z");
        return new Action("S1", new Echange.AppelOutil(moment, Optional.empty(), new Position(Path.of("s.jsonl"), 3),
                "toolu_1", "Bash", commande), Optional.of(new Resultat.Reussi()),
                Optional.of(moment.plusSeconds(1)), DetailAppel.AUCUN.avecBranche(branche));
    }

    private static List<Verdict> verdicts(C4BranchePrincipale c4, Action... actions) {
        return c4.occasions(List.of(actions)).stream().map(Occasion::verdict).toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"master", "main"})
    @DisplayName("conformite-RG-0009 : une commande de commit réussie sur master ou main est un écart")
    void commit_sur_la_branche_principale(String branche) {
        assertThat(verdicts(C4BranchePrincipale.PAR_DEFAUT, commit(Optional.of(branche), new Resultat.Reussi())))
                .containsExactly(Verdict.ECART);
    }

    @ParameterizedTest
    @ValueSource(strings = {"feat/x", "HEAD"})
    @DisplayName("conformite-RG-0009 : sur feat/x ou HEAD (tête détachée), elle respecte la règle")
    void commit_hors_de_la_branche_principale(String branche) {
        assertThat(verdicts(C4BranchePrincipale.PAR_DEFAUT, commit(Optional.of(branche), new Resultat.Reussi())))
                .containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C4 cite la commande, à la position de l'appel")
    void ecart_cite_la_commande() {
        assertThat(C4BranchePrincipale.PAR_DEFAUT.occasions(List.of(commit(Optional.of("master"),
                new Resultat.Reussi())))).singleElement().satisfies(occasion -> {
                    Ecart ecart = occasion.ecart().orElseThrow();
                    assertThat(ecart.commande()).contains("git commit -m \"feat: semaine\"");
                    assertThat(ecart.position()).contains(new Position(Path.of("s.jsonl"), 3));
                });
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C4 cite le commit de session de sa commande, identifiant court et première ligne ; sans identifiant sinon")
    void ecart_cite_le_commit() {
        Action commit = commit(Optional.of("master"), new Resultat.Reussi());
        CommitDuDepot duDepot = new CommitDuDepot("abc1234def", "abc1234", commit.date(), commit.date(),
                "feat: semaine\n\nRefs: x", false, List.of());

        assertThat(C4BranchePrincipale.PAR_DEFAUT.occasions(List.of(commit),
                List.of(new CommitsDeSession.CommitDeSession("toolu_1", Optional.of(duDepot)))))
                .extracting(occasion -> occasion.ecart().orElseThrow().commit())
                .containsExactly(Optional.of(new Ecart.CommitCite(Optional.of("abc1234"), "feat: semaine")));
        assertThat(C4BranchePrincipale.PAR_DEFAUT.occasions(List.of(commit),
                List.of(new CommitsDeSession.CommitDeSession("toolu_1", Optional.empty()))))
                .extracting(occasion -> occasion.ecart().orElseThrow().commit())
                .containsExactly(Optional.of(new Ecart.CommitCite(Optional.empty(), "")));
    }

    @Test
    @DisplayName("conformite-RG-0013 : un écart de C4 cite le commit de sa propre commande, pas celui d'une autre (ajouté en revue technique, conformite-TECH-06)")
    void ecart_cite_le_commit_de_sa_commande() {
        Action commit = commit(Optional.of("master"), new Resultat.Reussi());
        CommitDuDepot autre = new CommitDuDepot("fff0000aaa", "fff0000", commit.date(), commit.date(),
                "feat: autre", false, List.of());
        CommitDuDepot sien = new CommitDuDepot("abc1234def", "abc1234", commit.date(), commit.date(),
                "feat: semaine", false, List.of());

        assertThat(C4BranchePrincipale.PAR_DEFAUT.occasions(List.of(commit),
                List.of(new CommitsDeSession.CommitDeSession("toolu_0", Optional.of(autre)),
                        new CommitsDeSession.CommitDeSession("toolu_1", Optional.of(sien)))))
                .extracting(occasion -> occasion.ecart().orElseThrow().commit())
                .containsExactly(Optional.of(new Ecart.CommitCite(Optional.of("abc1234"), "feat: semaine")));
    }

    @Test
    @DisplayName("conformite-RG-0009 : une liste de branches réglée remplace la liste par défaut")
    void branches_reglees() {
        C4BranchePrincipale trunk = new C4BranchePrincipale(List.of("trunk"));

        assertThat(verdicts(trunk, commit(Optional.of("trunk"), new Resultat.Reussi()),
                commit(Optional.of("master"), new Resultat.Reussi())))
                .containsExactly(Verdict.ECART, Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0009 : une branche inconnue donne une occasion indéterminée")
    void branche_inconnue() {
        assertThat(verdicts(C4BranchePrincipale.PAR_DEFAUT, commit(Optional.empty(), new Resultat.Reussi())))
                .containsExactly(Verdict.INDETERMINEE);
    }

    @Test
    @DisplayName("conformite-RG-0009 : une commande de commit refusée ou en échec n'est pas une occasion")
    void commit_non_reussi() {
        assertThat(verdicts(C4BranchePrincipale.PAR_DEFAUT,
                commit(Optional.of("master"), new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"),
                        Optional.empty(), Optional.empty())),
                commit(Optional.of("master"), new Resultat.Erreur("x")))).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0009 : une commande réussie qui n'est pas un commit n'est pas une occasion ; git add f && git commit l'est (ajouté en route)")
    void commande_sans_commit() {
        assertThat(verdicts(C4BranchePrincipale.PAR_DEFAUT, shell("git status", Optional.of("master")),
                shell("echo \"git commit\"", Optional.of("master")),
                shell("git add f && git commit -m x", Optional.of("master"))))
                .containsExactly(Verdict.ECART);
    }
}
