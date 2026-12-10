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
