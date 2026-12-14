package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class C2CommitSurRougeTest {

    private static final Instant DIX_HEURES = Instant.parse("2026-12-08T09:00:00Z");
    private static final Resultat ECHEC = new Resultat.EchecCommande(1, Optional.of("BUILD FAILURE"));
    private static final Resultat REUSSI = new Resultat.Reussi();

    private final List<Action> actions = new ArrayList<>();

    /** Une commande de la session, une minute après la précédente, à la ligne suivante du fichier. */
    private void commande(String commande, Resultat resultat) {
        int rang = actions.size() + 1;
        Instant moment = DIX_HEURES.plusSeconds(60L * rang);
        actions.add(new Action("S1", new Echange.AppelOutil(moment, Optional.empty(),
                new Position(Path.of("s.jsonl"), 2 * rang), "toolu_" + rang, "Bash", commande),
                Optional.of(resultat), Optional.of(moment.plusSeconds(1)), DetailAppel.AUCUN));
    }

    private List<Verdict> verdicts() {
        return C2CommitSurRouge.PAR_DEFAUT.occasions(actions).stream().map(Occasion::verdict).toList();
    }

    @Test
    @DisplayName("conformite-TECH-03 : une commande « mvnw test && git commit » réussie délimite la fenêtre du commit suivant")
    void commit_enchaine_a_un_lancement_delimite_la_fenetre() {
        commande("mvnw test", ECHEC);
        commande("mvnw test && git commit -m \"feat: x\"", REUSSI);
        commande("git commit -m \"feat: y\"", REUSSI);

        C2CommitSurRouge.Analyse analyse = C2CommitSurRouge.PAR_DEFAUT.analyser(actions);

        // Le dernier commit n'a aucun lancement depuis la commande de commit réussie précédente (RG-0007).
        assertThat(analyse.commitsSansLancement()).contains(actions.getLast().date());
    }

    @Test
    @DisplayName("conformite-TECH-03, option (a) : une commande « mvnw test && git commit » réussie est un lancement puis un commit : une occasion jugée sur son propre lancement")
    void commit_enchaine_juge_sur_son_lancement() {
        commande("mvnw test", ECHEC);
        commande("mvnw test && git commit -m \"feat: x\"", REUSSI);

        C2CommitSurRouge.Analyse analyse = C2CommitSurRouge.PAR_DEFAUT.analyser(actions);

        assertThat(analyse.occasions()).extracting(Occasion::verdict).containsExactly(Verdict.RESPECT);
        assertThat(analyse.commitsSansLancement()).isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0007 : dernier lancement en échec avant le commit : écart")
    void dernier_lancement_en_echec() {
        commande("mvnw test", ECHEC);
        commande("git commit -m \"feat: x\"", REUSSI);

        assertThat(verdicts()).containsExactly(Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0007 : l'écart garde le dernier lancement, sa commande et son issue ; il cite la commande de commit")
    void ecart_garde_le_dernier_lancement() {
        commande("mvnw test", REUSSI);
        commande("mvnw verify", ECHEC);
        commande("git commit -m \"feat: x\"", REUSSI);

        assertThat(C2CommitSurRouge.PAR_DEFAUT.occasions(actions)).singleElement().satisfies(occasion -> {
            Ecart ecart = occasion.ecart().orElseThrow();
            assertThat(ecart.commande()).contains("git commit -m \"feat: x\"");
            assertThat(ecart.position()).contains(new Position(Path.of("s.jsonl"), 6));
            assertThat(ecart.lancements()).containsExactly(
                    new Ecart.LancementCite("mvnw verify", Issue.EN_ECHEC, new Position(Path.of("s.jsonl"), 4)));
        });
    }

    @Test
    @DisplayName("conformite-RG-0007 : dernier lancement réussi : respect, même après un lancement en échec")
    void dernier_lancement_reussi() {
        commande("mvnw test", ECHEC);
        commande("mvnw test", REUSSI);
        commande("git commit -m \"feat: x\"", REUSSI);

        assertThat(verdicts()).containsExactly(Verdict.RESPECT);
    }

    @Test
    @DisplayName("conformite-RG-0007 : dernier lancement d'issue inconnue : indéterminée, même après un lancement réussi")
    void dernier_lancement_inconnu() {
        commande("mvnw test", REUSSI);
        commande("mvnw test", new Resultat.Interrompu());
        commande("git commit -m \"feat: x\"", REUSSI);

        assertThat(verdicts()).containsExactly(Verdict.INDETERMINEE);
    }

    @Test
    @DisplayName("conformite-RG-0007 : aucun lancement depuis le commit précédent : pas d'occasion, compté dans « commits sans lancement »")
    void commit_sans_lancement() {
        commande("mvnw test", REUSSI);
        commande("git commit -m \"feat: x\"", REUSSI);
        commande("git commit -m \"feat: y\"", REUSSI);

        C2CommitSurRouge.Analyse analyse = C2CommitSurRouge.PAR_DEFAUT.analyser(actions);

        assertThat(analyse.occasions()).hasSize(1);
        assertThat(analyse.commitsSansLancement()).containsExactly(actions.getLast().date());
    }

    @Test
    @DisplayName("conformite-RG-0007 : un lancement refusé n'est pas un lancement, le précédent reste le dernier (ajouté en route)")
    void lancement_refuse() {
        commande("mvnw test", ECHEC);
        commande("mvnw test", new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"), Optional.empty(),
                Optional.empty()));
        commande("git commit -m \"feat: x\"", REUSSI);

        assertThat(verdicts()).containsExactly(Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0007 : un lancement avant le commit précédent ne compte pas pour le commit suivant")
    void lancement_avant_le_commit_precedent() {
        commande("mvnw test", ECHEC);
        commande("git commit -m \"feat: x\"", REUSSI);
        commande("git commit -m \"feat: y\"", REUSSI);

        assertThat(verdicts()).containsExactly(Verdict.ECART);
    }

    @Test
    @DisplayName("conformite-RG-0007 : un commit refusé ou en échec ne délimite pas la fenêtre du suivant")
    void commit_non_reussi() {
        commande("mvnw test", ECHEC);
        commande("git commit -m \"feat: x\"", new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("h"),
                Optional.empty(), Optional.empty()));
        commande("git commit -m \"feat: x\"", ECHEC);
        commande("git commit -m \"feat: x\"", REUSSI);

        assertThat(C2CommitSurRouge.PAR_DEFAUT.occasions(actions)).singleElement().satisfies(occasion -> {
            assertThat(occasion.date()).isEqualTo(actions.getLast().date());
            assertThat(occasion.verdict()).isEqualTo(Verdict.ECART);
        });
    }
}
