package dev.journal.adaptateur.sortie.sessions;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.domaine.Session;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private List<Session> sessions() {
        return new JsonlSourceSessions(dossierSessions).sessions();
    }

    private void ecrireSession(String dossierProjet, String id, String... lignes) throws IOException {
        Path dossier = Files.createDirectories(dossierSessions.resolve(dossierProjet));
        Files.write(dossier.resolve(id + ".jsonl"), Arrays.asList(lignes), StandardCharsets.UTF_8);
    }

    private static String entree(String type, String cwd) {
        ObjectNode entree = JSON.createObjectNode().put("type", type);
        if (cwd != null) {
            entree.put("cwd", cwd);
        }
        return entree.toString();
    }
}
