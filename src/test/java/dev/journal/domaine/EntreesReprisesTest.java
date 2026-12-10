package dev.journal.domaine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EntreesReprisesTest {

    private static final Optional<Path> CWD = Optional.of(Path.of("projets", "dev-journal"));

    @Test
    @DisplayName("RG-0013 : une entrée présente dans une seule session y reste")
    void entree_d_une_seule_session() {
        Session a = session("A", Set.of(), List.of(prompt("u-1", "2026-12-03T09:00:00Z")), List.of());

        assertThat(EntreesReprises.attribuer(List.of(a))).containsExactly(a);
    }

    @Test
    @DisplayName("RG-0013 : un prompt présent dans une session et dans une session issue d'elle ne reste que dans la première")
    void prompt_repris() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        Session a = session("A", Set.of(), List.of(repris), List.of());
        Session b = session("B", Set.of("A"), List.of(repris), List.of());

        assertThat(EntreesReprises.attribuer(List.of(a, b)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("A", 1), tuple("B", 0));
    }

    @Test
    @DisplayName("RG-0013 : un appel présent dans une session et dans une session issue d'elle ne reste que dans la première")
    void appel_repris() {
        AppelModele repris = appel("req_1", "2026-12-03T09:01:00Z", 500);
        Session a = session("A", Set.of(), List.of(), List.of(repris));
        Session b = session("B", Set.of("A"), List.of(), List.of(repris));

        assertThat(EntreesReprises.attribuer(List.of(a, b)))
                .extracting(Session::id, session -> session.appels().size())
                .containsExactly(tuple("A", 1), tuple("B", 0));
    }

    @Test
    @DisplayName("RG-0013 : les entrées propres à la session issue y restent")
    void entrees_propres_a_la_session_issue() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        PromptHumain propre = prompt("u-2", "2026-12-03T14:00:00Z");
        AppelModele appelPropre = appel("req_2", "2026-12-03T14:01:00Z", 40);
        Session a = session("A", Set.of(), List.of(repris), List.of());
        Session b = session("B", Set.of("A"), List.of(repris, propre), List.of(appelPropre));

        Session apres = EntreesReprises.attribuer(List.of(a, b)).get(1);

        assertThat(apres.prompts()).containsExactly(propre);
        assertThat(apres.appels()).containsExactly(appelPropre);
    }

    @Test
    @DisplayName("RG-0013 : dans une chaîne A → B → C, une entrée présente dans les trois ne reste que dans A")
    void chaine() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        Session a = session("A", Set.of(), List.of(repris), List.of());
        Session b = session("B", Set.of("A"), List.of(repris), List.of());
        Session c = session("C", Set.of("B"), List.of(repris), List.of());

        assertThat(EntreesReprises.attribuer(List.of(a, b, c)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("A", 1), tuple("B", 0), tuple("C", 0));
    }

    @Test
    @DisplayName("RG-0013 : dans une chaîne A → B → C dont A n'est plus disponible, l'entrée ne reste que dans B")
    void chaine_sans_origine() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        Session b = session("B", Set.of("A"), List.of(repris), List.of());
        Session c = session("C", Set.of("B"), List.of(repris), List.of());

        assertThat(EntreesReprises.attribuer(List.of(b, c)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("B", 1), tuple("C", 0));
    }

    @Test
    @DisplayName("RG-0013 : sans lien entre les sessions, l'entrée reste dans celle dont l'entrée la plus ancienne est la plus ancienne")
    void sans_lien_la_plus_ancienne() {
        PromptHumain partage = prompt("u-1", "2026-12-03T09:00:00Z");
        Session recente = session("X", Set.of(), List.of(partage), List.of());
        Session ancienne = session("Y", Set.of(),
                List.of(prompt("u-0", "2026-12-03T08:00:00Z"), partage), List.of());

        assertThat(EntreesReprises.attribuer(List.of(recente, ancienne)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("X", 0), tuple("Y", 2));
    }

    @Test
    @DisplayName("RG-0013 : sans lien et à égalité d'ancienneté, l'entrée reste dans la session dont l'identifiant est le plus petit")
    void sans_lien_a_egalite() {
        PromptHumain partage = prompt("u-1", "2026-12-03T09:00:00Z");
        Session z = session("Z", Set.of(), List.of(partage), List.of());
        Session m = session("M", Set.of(), List.of(partage), List.of());

        assertThat(EntreesReprises.attribuer(List.of(z, m)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("Z", 0), tuple("M", 1));
    }

    @Test
    @DisplayName("RG-0013 : une entrée sans identifiant n'est jamais retirée, même si une entrée identique existe ailleurs")
    void entree_sans_identifiant() {
        PromptHumain sansId = new PromptHumain(Instant.parse("2026-12-03T09:00:00Z"));
        Session a = session("A", Set.of(), List.of(sansId), List.of());
        Session b = session("B", Set.of("A"), List.of(sansId), List.of());

        assertThat(EntreesReprises.attribuer(List.of(a, b)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("A", 1), tuple("B", 1));
    }

    @Test
    @DisplayName("RG-0013 : le résultat ne dépend pas de l'ordre des sessions en entrée")
    void independant_de_l_ordre() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        PromptHumain partage = prompt("u-2", "2026-12-03T10:00:00Z");
        Session a = session("A", Set.of(), List.of(repris), List.of());
        Session b = session("B", Set.of("A"), List.of(repris, partage), List.of());
        Session c = session("C", Set.of(), List.of(partage), List.of());

        assertThat(EntreesReprises.attribuer(List.of(c, b, a)))
                .containsExactlyInAnyOrderElementsOf(EntreesReprises.attribuer(List.of(a, b, c)));
    }

    @Test
    @DisplayName("RG-0013 (rapportHebdo-TECH-16) : le lien l'emporte sur l'ancienneté et sur l'identifiant de session")
    void le_lien_l_emporte() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        Session origine = session("Z", Set.of(), List.of(repris), List.of());
        Session issue = session("A", Set.of("Z"), List.of(repris), List.of());

        assertThat(EntreesReprises.attribuer(List.of(origine, issue)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("Z", 1), tuple("A", 0));
    }

    @Test
    @DisplayName("RG-0013 (rapportHebdo-TECH-16) : avec des liens circulaires, l'entrée ne reste que dans une session")
    void liens_circulaires() {
        PromptHumain repris = prompt("u-1", "2026-12-03T09:00:00Z");
        Session a = session("A", Set.of("B"), List.of(repris), List.of());
        Session b = session("B", Set.of("A"), List.of(repris), List.of());

        assertThat(EntreesReprises.attribuer(List.of(a, b)))
                .extracting(Session::id, session -> session.prompts().size())
                .containsExactly(tuple("A", 1), tuple("B", 0));
    }

    private static Session session(String id, Set<String> issueDe, List<PromptHumain> prompts, List<AppelModele> appels) {
        return new Session(id, CWD, prompts, appels, Optional.empty(), Optional.empty(), Optional.empty(), 0, issueDe);
    }

    private static PromptHumain prompt(String id, String horodatage) {
        return new PromptHumain(Instant.parse(horodatage), Optional.of(id));
    }

    private static AppelModele appel(String id, String horodatage, long sortie) {
        return new AppelModele(Instant.parse(horodatage), new Tokens(0, sortie, 0, 0), Optional.of(id));
    }
}
