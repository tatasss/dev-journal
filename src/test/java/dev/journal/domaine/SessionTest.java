package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    /** Du dimanche 29 novembre 2026 à 11:00 au dimanche 6 décembre 2026 à 11:00, heure de Paris. */
    private static final Semaine SEMAINE = Semaine.seTerminantLe(LocalDate.of(2026, 12, 6), ReglageReset.PAR_DEFAUT, PARIS);

    @Test
    @DisplayName("RG-0003 : une session qui a un prompt humain dans la semaine en fait partie")
    void prompt_dans_la_semaine() {
        assertThat(sessionAvecPrompts(LocalDateTime.of(2026, 12, 3, 10, 0)).faitPartieDe(SEMAINE)).isTrue();
    }

    @Test
    @DisplayName("RG-0003 : une session dont tous les prompts sont avant ou après la semaine n'en fait pas partie")
    void prompts_hors_de_la_semaine() {
        Session session = sessionAvecPrompts(LocalDateTime.of(2026, 11, 28, 9, 0), LocalDateTime.of(2026, 12, 7, 9, 0));

        assertThat(session.faitPartieDe(SEMAINE)).isFalse();
    }

    @Test
    @DisplayName("RG-0003 : seuls les prompts de la semaine sont comptés pour elle")
    void prompts_limites_a_la_semaine() {
        Session session = sessionAvecPrompts(
                LocalDateTime.of(2026, 12, 6, 10, 0), LocalDateTime.of(2026, 12, 6, 10, 0, 1),
                LocalDateTime.of(2026, 12, 6, 14, 0), LocalDateTime.of(2026, 12, 6, 14, 0, 1),
                LocalDateTime.of(2026, 12, 6, 14, 0, 2));
        Semaine suivante = Semaine.seTerminantLe(LocalDate.of(2026, 12, 13), ReglageReset.PAR_DEFAUT, PARIS);

        assertThat(session.promptsDans(SEMAINE)).hasSize(2);
        assertThat(session.promptsDans(suivante)).hasSize(3);
    }

    @Test
    @DisplayName("RG-0003 (Q11) : une session est à cheval si elle a un prompt avant ou après la semaine, sinon non")
    void a_cheval() {
        LocalDateTime pendant = LocalDateTime.of(2026, 12, 3, 10, 0);

        assertThat(sessionAvecPrompts(LocalDateTime.of(2026, 11, 29, 10, 59), pendant).estACheval(SEMAINE)).isTrue();
        assertThat(sessionAvecPrompts(pendant, LocalDateTime.of(2026, 12, 6, 11, 0)).estACheval(SEMAINE)).isTrue();
        assertThat(sessionAvecPrompts(LocalDateTime.of(2026, 11, 29, 11, 0), pendant).estACheval(SEMAINE)).isFalse();
    }

    @Test
    @DisplayName("RG-0003 : une session sans aucun prompt humain ne fait partie d'aucune semaine")
    void sans_prompt() {
        assertThat(sessionAvecPrompts().faitPartieDe(SEMAINE)).isFalse();
    }

    @Test
    @DisplayName("RG-0001 : un prompt à 11:00 pile compte dans la semaine qui commence, pas dans celle qui finit")
    void prompt_a_11h_pile() {
        assertThat(sessionAvecPrompts(LocalDateTime.of(2026, 11, 29, 11, 0)).faitPartieDe(SEMAINE)).isTrue();
        assertThat(sessionAvecPrompts(LocalDateTime.of(2026, 12, 6, 11, 0)).faitPartieDe(SEMAINE)).isFalse();
    }

    @Test
    @DisplayName("RG-0005 : une session ne compte que les tokens des appels au modèle horodatés dans la semaine")
    void tokens_limites_a_la_semaine() {
        Session session = sessionAvecAppels(
                new AppelModele(instant(LocalDateTime.of(2026, 11, 29, 10, 0)), new Tokens(1, 1, 1, 1)),
                new AppelModele(instant(LocalDateTime.of(2026, 12, 3, 10, 0)), new Tokens(10, 200, 3_000, 40_000)),
                new AppelModele(instant(LocalDateTime.of(2026, 12, 6, 10, 30)), new Tokens(5, 10_000, 0, 7)),
                new AppelModele(instant(LocalDateTime.of(2026, 12, 6, 14, 30)), new Tokens(2, 4_000, 2, 2)));

        assertThat(session.tokensDans(SEMAINE)).isEqualTo(new Tokens(15, 10_200, 3_000, 40_007));
    }

    @Test
    @DisplayName("RG-0001 : un appel au modèle à 11:00 pile compte dans la semaine qui commence, pas dans celle qui finit")
    void appel_a_11h_pile() {
        Tokens tokens = new Tokens(1, 2, 3, 4);
        Session debut = sessionAvecAppels(new AppelModele(instant(LocalDateTime.of(2026, 11, 29, 11, 0)), tokens));
        Session fin = sessionAvecAppels(new AppelModele(instant(LocalDateTime.of(2026, 12, 6, 11, 0)), tokens));

        assertThat(debut.tokensDans(SEMAINE)).isEqualTo(tokens);
        assertThat(fin.tokensDans(SEMAINE)).isEqualTo(Tokens.AUCUN);
    }

    @Test
    @DisplayName("RG-0005 : une session sans appel au modèle compte zéro token")
    void sans_appel() {
        assertThat(sessionAvecAppels().tokensDans(SEMAINE)).isEqualTo(Tokens.AUCUN);
    }

    @Test
    @DisplayName("RG-0006 : le coût d'une session est le dernier coût cumulé qu'elle a enregistré")
    void dernier_cout_enregistre() {
        assertThat(sessionAvecCout(Optional.of(new BigDecimal("1.63")), LocalDateTime.of(2026, 12, 3, 10, 0))
                .coutDans(SEMAINE)).isEqualTo(new Cout.Connu(new BigDecimal("1.63")));
    }

    @Test
    @DisplayName("RG-0006 : une session qui n'a enregistré aucun coût a un coût « non disponible »")
    void sans_cout_enregistre() {
        assertThat(sessionAvecCout(Optional.empty(), LocalDateTime.of(2026, 12, 3, 10, 0)).coutDans(SEMAINE))
                .isEqualTo(new Cout.NonDisponible());
    }

    @Test
    @DisplayName("RG-0006 : une session à cheval a un coût « non répartissable », même avec un coût enregistré")
    void cout_a_cheval() {
        Session aCheval = sessionAvecCout(Optional.of(new BigDecimal("2.10")),
                LocalDateTime.of(2026, 12, 6, 10, 0), LocalDateTime.of(2026, 12, 6, 14, 0));

        assertThat(aCheval.coutDans(SEMAINE)).isEqualTo(new Cout.NonRepartissable());
    }

    @Test
    @DisplayName("RG-0007 : le titre donné par l'utilisateur l'emporte sur le titre généré")
    void titre_donne_prioritaire() {
        assertThat(sessionAvecTitres(Optional.of("Format des sessions"), Optional.of("Analyse des sessions"))
                .titreAffiche()).isEqualTo("Format des sessions");
    }

    @Test
    @DisplayName("RG-0007 : sans titre donné par l'utilisateur, le titre affiché est le titre généré")
    void titre_genere_a_defaut() {
        assertThat(sessionAvecTitres(Optional.empty(), Optional.of("Analyse des sessions")).titreAffiche())
                .isEqualTo("Analyse des sessions");
    }

    @Test
    @DisplayName("RG-0007 : sans aucun titre, le titre affiché est formé des 8 premiers caractères de l'identifiant")
    void identifiant_court_a_defaut() {
        assertThat(sessionAvecTitres(Optional.empty(), Optional.empty()).titreAffiche()).isEqualTo("3f2b8c1e");
    }

    @Test
    @DisplayName("RG-0007 : un saut de ligne du titre donné devient une espace")
    void saut_de_ligne_du_titre_donne() {
        assertThat(sessionAvecTitres(Optional.of("Format\ndes sessions"), Optional.empty()).titreAffiche())
                .isEqualTo("Format des sessions");
    }

    @Test
    @DisplayName("RG-0007 : un saut de ligne Windows du titre généré devient une seule espace")
    void saut_de_ligne_windows_du_titre_genere() {
        assertThat(sessionAvecTitres(Optional.empty(), Optional.of("Analyse\r\ndes sessions")).titreAffiche())
                .isEqualTo("Analyse des sessions");
    }

    @Test
    @DisplayName("RG-0007 : chaque saut de ligne du titre devient une espace, même consécutifs")
    void sauts_de_ligne_consecutifs() {
        assertThat(sessionAvecTitres(Optional.of("Format\n\ndes sessions"), Optional.empty()).titreAffiche())
                .isEqualTo("Format  des sessions");
    }

    private static Session sessionAvecTitres(Optional<String> titreDonne, Optional<String> titreGenere) {
        return new Session("3f2b8c1e-0000-4000-8000-000000000001", Optional.empty(), List.of(), List.of(),
                Optional.empty(), titreDonne, titreGenere);
    }

    private static Session sessionAvecCout(Optional<BigDecimal> dernierCout, LocalDateTime... prompts) {
        return new Session("3f2b8c1e-0000-4000-8000-000000000001", Optional.empty(),
                Arrays.stream(prompts).map(moment -> new PromptHumain(instant(moment))).toList(), List.of(), dernierCout);
    }

    private static Session sessionAvecAppels(AppelModele... appels) {
        return new Session("3f2b8c1e-0000-4000-8000-000000000001", Optional.empty(), List.of(), List.of(appels));
    }

    private static Instant instant(LocalDateTime moment) {
        return moment.atZone(PARIS).toInstant();
    }

    private static Session sessionAvecPrompts(LocalDateTime... moments) {
        return new Session("3f2b8c1e-0000-4000-8000-000000000001", Optional.empty(), Arrays.stream(moments)
                .map(moment -> new PromptHumain(moment.atZone(PARIS).toInstant()))
                .toList());
    }
}
