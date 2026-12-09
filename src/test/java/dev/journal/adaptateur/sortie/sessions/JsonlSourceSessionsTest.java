package dev.journal.adaptateur.sortie.sessions;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.Session;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Fichiers JSONL synthétiques, jamais copiés de vraies sessions (D-0009). */
class JsonlSourceSessionsTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ID = "3f2b8c1e-0000-4000-8000-000000000001";
    private static final String CWD = "D:\\dev\\claude\\dev-journal";

    @TempDir
    Path dossierSessions;

    @Test
    @DisplayName("RG-0002 : l'identifiant d'une session est le nom de son fichier")
    void identifiant_de_session() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID, entree("attachment", "D:\\dev\\claude\\dev-journal"));

        assertThat(sessions()).extracting(Session::id).containsExactly(ID);
    }

    @Test
    @DisplayName("RG-0002 : le répertoire de lancement est le premier cwd ; les cwd suivants sont ignorés")
    void premier_cwd() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID,
                entree("attachment", "D:\\dev\\claude\\dev-journal"),
                entree("user", "D:\\dev\\claude\\dev-journal\\src"));

        assertThat(sessions()).extracting(Session::repertoireLancement)
                .containsExactly(Optional.of(Path.of("D:\\dev\\claude\\dev-journal")));
    }

    @Test
    @DisplayName("RG-0002 : les entrées sans cwd qui précèdent ne servent pas à déterminer le répertoire de lancement")
    void entrees_techniques_avant_le_premier_cwd() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID,
                entree("queue-operation", null),
                entree("permission-mode", null),
                entree("attachment", "D:\\dev\\claude\\dev-journal"));

        assertThat(sessions()).extracting(Session::repertoireLancement)
                .containsExactly(Optional.of(Path.of("D:\\dev\\claude\\dev-journal")));
    }

    @Test
    @DisplayName("RG-0002 : sans dossier des sessions, aucune session et aucune erreur")
    void dossier_des_sessions_absent() {
        JsonlSourceSessions source = new JsonlSourceSessions(dossierSessions.resolve("inexistant"));

        assertThat(source.sessions()).isEmpty();
    }

    @Test
    @DisplayName("RG-0002 : une session dont aucune entrée ne porte de cwd est lue sans répertoire de lancement")
    void session_sans_aucun_cwd() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID, entree("queue-operation", null), entree("mode", null));

        assertThat(sessions()).extracting(Session::repertoireLancement).containsExactly(Optional.empty());
    }

    @Test
    @DisplayName("RG-0004 : une entrée user d'origine humaine est un prompt humain, horodaté par son timestamp")
    void prompt_d_origine_humaine() throws IOException {
        assertThat(promptsDe(promptHumain("2026-12-03T09:00:00.000Z")))
                .containsExactly(new PromptHumain(Instant.parse("2026-12-03T09:00:00Z")));
    }

    @Test
    @DisplayName("RG-0004 : les entrées d'un autre type que user ne sont jamais des prompts humains")
    void autres_types() throws IOException {
        String assistant = JSON.createObjectNode().put("type", "assistant")
                .put("timestamp", "2026-12-03T09:00:01.000Z").toString();
        String systeme = JSON.createObjectNode().put("type", "system")
                .put("timestamp", "2026-12-03T09:00:02.000Z").toString();

        assertThat(promptsDe(assistant, systeme)).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : un résultat d'outil n'est pas un prompt humain")
    void resultat_d_outil() throws IOException {
        ObjectNode resultat = user("2026-12-03T09:00:03.000Z");
        resultat.putObject("message").put("role", "user").putArray("content")
                .addObject().put("type", "tool_result").put("tool_use_id", "toolu_synthetique").put("content", "ok");

        assertThat(promptsDe(resultat.toString())).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : une entrée user sans origin mais avec turnOrigin human est un prompt humain")
    void prompt_au_format_sans_origin() throws IOException {
        String ancien = texte(user("2026-12-03T09:00:04.000Z")).put("turnOrigin", "human").toString();

        assertThat(promptsDe(ancien)).containsExactly(new PromptHumain(Instant.parse("2026-12-03T09:00:04Z")));
    }

    @Test
    @DisplayName("RG-0004 : une entrée isMeta n'est pas un prompt humain, même d'origine humaine")
    void entree_meta() throws IOException {
        String meta = texte(origine(user("2026-12-03T09:00:05.000Z"), "human", "human")).put("isMeta", true).toString();

        assertThat(promptsDe(meta)).isEmpty();
    }

    private List<Session> sessions() {
        return new JsonlSourceSessions(dossierSessions).sessions();
    }

    private void ecrireSession(String dossierProjet, String id, String... lignes) throws IOException {
        Path dossier = Files.createDirectories(dossierSessions.resolve(dossierProjet));
        Files.write(dossier.resolve(id + ".jsonl"), Arrays.asList(lignes), StandardCharsets.UTF_8);
    }

    private List<PromptHumain> promptsDe(String... lignes) throws IOException {
        String[] session = new String[lignes.length + 1];
        session[0] = entree("attachment", CWD);
        System.arraycopy(lignes, 0, session, 1, lignes.length);
        ecrireSession("D--dev-claude-dev-journal", ID, session);
        return sessions().getFirst().prompts();
    }

    /** Entrée {@code user} sans origine ni contenu : à compléter selon le cas. */
    private static ObjectNode user(String horodatage) {
        return JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage);
    }

    private static ObjectNode texte(ObjectNode entree) {
        entree.putObject("message").put("role", "user").put("content", "message synthétique");
        return entree;
    }

    private static ObjectNode origine(ObjectNode entree, String kind, String turnOrigin) {
        entree.putObject("origin").put("kind", kind);
        entree.put("turnOrigin", turnOrigin);
        return entree;
    }

    private static String promptHumain(String horodatage) {
        return texte(origine(user(horodatage), "human", "human")).put("promptSource", "sdk").toString();
    }

    private static String entree(String type, String cwd) {
        ObjectNode entree = JSON.createObjectNode().put("type", type);
        if (cwd != null) {
            entree.put("cwd", cwd);
        }
        return entree.toString();
    }
}
