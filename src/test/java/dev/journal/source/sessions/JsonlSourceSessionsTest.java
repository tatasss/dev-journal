package dev.journal.source.sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.domaine.AppelModele;
import dev.journal.domaine.PromptHumain;
import dev.journal.domaine.Session;
import dev.journal.domaine.Tokens;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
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

        assertThat(source.sessions().sessions()).isEmpty();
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

    @Test
    @DisplayName("RG-0004 : un message entre agents n'est pas un prompt humain")
    void message_entre_agents() throws IOException {
        String peer = texte(origine(user("2026-12-03T09:00:06.000Z"), "peer", "peer")).toString();

        assertThat(promptsDe(peer)).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : une notification de tâche n'est pas un prompt humain")
    void notification_de_tache() throws IOException {
        String notification = texte(origine(user("2026-12-03T09:00:07.000Z"), "task-notification", "task_notification"))
                .toString();

        assertThat(promptsDe(notification)).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : une relance automatique n'est pas un prompt humain")
    void relance_automatique() throws IOException {
        String relance = texte(user("2026-12-03T09:00:08.000Z")).put("turnOrigin", "auto_continuation").toString();

        assertThat(promptsDe(relance)).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : un message synthétique n'est pas un prompt humain")
    void message_synthetique() throws IOException {
        String synthetique = texte(user("2026-12-03T09:00:09.000Z")).put("turnOrigin", "host_synthetic").toString();

        assertThat(promptsDe(synthetique)).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : une interruption ou une sortie de commande locale, sans origine, n'est pas un prompt humain")
    void interruption_et_sortie_locale() throws IOException {
        ObjectNode interruption = user("2026-12-03T09:00:10.000Z");
        interruption.putObject("message").put("role", "user").put("content", "[Request interrupted by user]");
        ObjectNode sortie = user("2026-12-03T09:00:11.000Z");
        sortie.putObject("message").put("role", "user")
                .put("content", "<local-command-stdout>synthétique</local-command-stdout>");

        assertThat(promptsDe(interruption.toString(), sortie.toString())).isEmpty();
    }

    @Test
    @DisplayName("RG-0004 : un prompt humain accompagné d'une image compte comme un prompt humain")
    void prompt_avec_image() throws IOException {
        ObjectNode avecImage = origine(user("2026-12-03T09:00:12.000Z"), "human", "human");
        ArrayNode contenu = avecImage.putObject("message").put("role", "user").putArray("content");
        contenu.addObject().put("type", "image").putObject("source").put("type", "base64").put("data", "AAAA");
        contenu.addObject().put("type", "text").put("text", "message synthétique");

        assertThat(promptsDe(avecImage.toString()))
                .containsExactly(new PromptHumain(Instant.parse("2026-12-03T09:00:12Z")));
    }

    @Test
    @DisplayName("RG-0004 : tous les prompts humains d'une session sont lus, dans l'ordre du fichier")
    void tous_les_prompts_dans_l_ordre() throws IOException {
        List<String> lignes = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            lignes.add(promptHumain("2026-12-03T1" + i + ":00:00.000Z"));
            for (int j = 0; j < 13 + i; j++) {
                ObjectNode resultat = user("2026-12-03T1" + i + ":00:" + (10 + j) + ".000Z");
                resultat.putObject("message").putArray("content").addObject().put("type", "tool_result");
                lignes.add(resultat.toString());
            }
        }

        assertThat(promptsDe(lignes.toArray(String[]::new))).containsExactly(
                new PromptHumain(Instant.parse("2026-12-03T10:00:00Z")),
                new PromptHumain(Instant.parse("2026-12-03T11:00:00Z")),
                new PromptHumain(Instant.parse("2026-12-03T12:00:00Z")));
    }

    @Test
    @DisplayName("RG-0004 (Q9) : une suggestion de prompt acceptée par l'utilisateur est un prompt humain")
    void suggestion_acceptee() throws IOException {
        String suggestion = texte(origine(user("2026-12-03T09:00:13.000Z"), "human", "human"))
                .put("promptSource", "suggestion_accepted").toString();

        assertThat(promptsDe(suggestion)).containsExactly(new PromptHumain(Instant.parse("2026-12-03T09:00:13Z")));
    }

    @Test
    @DisplayName("RG-0004 (Q10) : une commande /… ou !… tapée par l'utilisateur n'est pas un prompt humain")
    void commandes_claude_code_et_shell() throws IOException {
        ObjectNode commande = user("2026-12-03T09:00:14.000Z");
        commande.putObject("message").put("role", "user")
                .put("content", "<command-name>/clear</command-name>");
        ObjectNode shell = user("2026-12-03T09:00:15.000Z");
        shell.putObject("message").put("role", "user").put("content", "<bash-input>git status</bash-input>");

        assertThat(promptsDe(commande.toString(), shell.toString())).isEmpty();
    }

    @Test
    @DisplayName("RG-0003 : un transcript de sous-agent n'est pas lu comme une session, même avec un prompt d'origine humaine")
    void transcript_de_sous_agent() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID, entree("attachment", CWD), promptHumain("2026-12-03T09:00:00.000Z"));
        ecrireSession("D--dev-claude-dev-journal/" + ID + "/subagents", "agent-a1",
                entree("attachment", CWD), promptHumain("2026-12-03T09:05:00.000Z"));

        assertThat(sessions()).extracting(Session::id).containsExactly(ID);
    }

    @Test
    @DisplayName("RG-0005 : les quatre totaux d'un appel au modèle sont lus dans son usage")
    void quatre_totaux_d_un_appel() throws IOException {
        assertThat(appelsDe(assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200)))
                .extracting(AppelModele::horodatage, AppelModele::tokens)
                .containsExactly(tuple(Instant.parse("2026-12-03T09:01:00Z"), new Tokens(3, 500, 20_000, 1_200)));
    }

    @Test
    @DisplayName("RG-0005 : les morceaux qui portent le même requestId forment un seul appel au modèle")
    void morceaux_d_un_meme_appel() throws IOException {
        List<AppelModele> appels = appelsDe(
                assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200),
                assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200),
                assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200),
                assistant("2026-12-03T09:02:00.000Z", "req_2", "claude-opus-5-5", 1, 40, 21_000, 300));

        assertThat(appels).extracting(AppelModele::tokens)
                .containsExactly(new Tokens(3, 500, 20_000, 1_200), new Tokens(1, 40, 21_000, 300));
    }

    @Test
    @DisplayName("RG-0005 : un appel enregistré en plusieurs morceaux est horodaté par son premier morceau")
    void horodatage_du_premier_morceau() throws IOException {
        List<AppelModele> appels = appelsDe(
                assistant("2026-12-06T09:59:58.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200),
                assistant("2026-12-06T10:00:03.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200));

        assertThat(appels).extracting(AppelModele::horodatage).containsExactly(Instant.parse("2026-12-06T09:59:58Z"));
    }

    @Test
    @DisplayName("RG-0005 : un message d'erreur généré localement (modèle <synthetic>) n'est pas un appel au modèle")
    void message_d_erreur_local() throws IOException {
        assertThat(appelsDe(assistant("2026-12-03T09:01:00.000Z", "req_1", "<synthetic>", 0, 12, 0, 0))).isEmpty();
    }

    @Test
    @DisplayName("RG-0005 : un total absent de l'usage compte pour zéro")
    void total_absent() throws IOException {
        ObjectNode morceau = (ObjectNode) JSON.readTree(
                assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 20_000, 1_200));
        ((ObjectNode) morceau.path("message").path("usage"))
                .remove(List.of("cache_read_input_tokens", "cache_creation_input_tokens"));

        assertThat(appelsDe(morceau.toString())).extracting(AppelModele::tokens).containsExactly(new Tokens(3, 500, 0, 0));
    }

    @Test
    @DisplayName("RG-0005 : chaque entrée sans requestId compte comme un appel au modèle distinct")
    void sans_request_id() throws IOException {
        List<AppelModele> appels = appelsDe(
                assistant("2026-12-03T09:01:00.000Z", null, "claude-opus-5-5", 3, 500, 20_000, 1_200),
                assistant("2026-12-03T09:02:00.000Z", null, "claude-opus-5-5", 1, 40, 21_000, 300));

        assertThat(appels).extracting(AppelModele::tokens)
                .containsExactly(new Tokens(3, 500, 20_000, 1_200), new Tokens(1, 40, 21_000, 300));
    }

    @Test
    @DisplayName("RG-0006 : le coût retenu est celui du dernier état de coût du fichier")
    void dernier_etat_de_cout() throws IOException {
        assertThat(coutDe(etatDeCout("0.40"), promptHumain("2026-12-03T09:00:00.000Z"), etatDeCout("1.63"),
                etatDeCout("1.10"))).contains(new BigDecimal("1.10"));
    }

    @Test
    @DisplayName("RG-0006 : une session sans état de coût n'a aucun coût enregistré")
    void sans_etat_de_cout() throws IOException {
        assertThat(coutDe(promptHumain("2026-12-03T09:00:00.000Z"))).isEmpty();
    }

    @Test
    @DisplayName("RG-0006 : le montant est lu sans perte de précision")
    void montant_exact() throws IOException {
        assertThat(coutDe(etatDeCout("1.005"))).contains(new BigDecimal("1.005"));
    }

    @Test
    @DisplayName("RG-0007 : parmi plusieurs titres donnés par l'utilisateur, le dernier du fichier est retenu")
    void dernier_titre_donne() throws IOException {
        assertThat(sessionDe(titre("custom-title", "customTitle", "Premier titre"), promptHumain("2026-12-03T09:00:00.000Z"),
                titre("custom-title", "customTitle", "Format des sessions")).titreDonne())
                .contains("Format des sessions");
    }

    @Test
    @DisplayName("RG-0007 : parmi plusieurs titres générés, le dernier du fichier est retenu")
    void dernier_titre_genere() throws IOException {
        assertThat(sessionDe(titre("ai-title", "aiTitle", "Premier titre généré"), promptHumain("2026-12-03T09:00:00.000Z"),
                titre("ai-title", "aiTitle", "Analyse des sessions")).titreGenere())
                .contains("Analyse des sessions");
    }

    @Test
    @DisplayName("RG-0007 : un titre vide ou fait seulement d'espaces est ignoré, comme s'il n'avait pas été enregistré")
    void titre_vide_ignore() throws IOException {
        Session session = sessionDe(
                titre("custom-title", "customTitle", "Format des sessions"), titre("custom-title", "customTitle", ""),
                titre("ai-title", "aiTitle", "   "));

        assertThat(session.titreDonne()).contains("Format des sessions");
        assertThat(session.titreGenere()).isEmpty();
    }

    @Test
    @DisplayName("RG-0009 : une ligne qui n'est pas du JSON valide est ignorée et comptée, le reste de la session est lu")
    void ligne_json_invalide() throws IOException {
        Session session = sessionDe(promptHumain("2026-12-03T09:00:00.000Z"), "{\"type\":\"user\",", "pas du JSON",
                promptHumain("2026-12-03T10:00:00.000Z"));

        assertThat(session.prompts()).hasSize(2);
        assertThat(session.lignesIgnorees()).isEqualTo(2);
    }

    @Test
    @DisplayName("RG-0009 : la dernière ligne coupée d'une session en cours d'écriture est ignorée et comptée")
    void derniere_ligne_coupee() throws IOException {
        Path dossier = Files.createDirectories(dossierSessions.resolve("D--dev-claude-dev-journal"));
        String complete = entree("attachment", CWD) + "\n" + promptHumain("2026-12-03T09:00:00.000Z") + "\n";
        String coupee = promptHumain("2026-12-03T10:00:00.000Z").substring(0, 40);
        Files.writeString(dossier.resolve(ID + ".jsonl"), complete + coupee, StandardCharsets.UTF_8);

        Session session = sessions().getFirst();

        assertThat(session.prompts()).hasSize(1);
        assertThat(session.lignesIgnorees()).isEqualTo(1);
    }

    @Test
    @DisplayName("RG-0009 : un type d'entrée inconnu et des champs inconnus sont ignorés sans être comptés")
    void type_et_champs_inconnus() throws IOException {
        ObjectNode promptEnrichi = (ObjectNode) JSON.readTree(promptHumain("2026-12-03T09:00:00.000Z"));
        promptEnrichi.put("champJamaisVu", 42).putObject("objetJamaisVu").put("x", "y");
        String typeInconnu = JSON.createObjectNode().put("type", "type-jamais-vu").put("sessionId", ID).toString();

        Session session = sessionDe(typeInconnu, promptEnrichi.toString());

        assertThat(session.prompts()).hasSize(1);
        assertThat(session.lignesIgnorees()).isZero();
    }

    @Test
    @DisplayName("RG-0009 : une ligne vide n'est ni lue ni comptée")
    void ligne_vide() throws IOException {
        Session session = sessionDe("", promptHumain("2026-12-03T09:00:00.000Z"), "   ");

        assertThat(session.prompts()).hasSize(1);
        assertThat(session.lignesIgnorees()).isZero();
    }

    @Test
    @DisplayName("RG-0009 : une entrée dont l'horodatage est illisible est ignorée et comptée, sans erreur")
    void horodatage_illisible() throws IOException {
        Session session = sessionDe(promptHumain("hier vers midi"), promptHumain("2026-12-03T09:00:00.000Z"),
                assistant("03/12/2026 09:01", "req_1", "claude-opus-5-5", 3, 500, 0, 0));

        assertThat(session.prompts()).hasSize(1);
        assertThat(session.appels()).isEmpty();
        assertThat(session.lignesIgnorees()).isEqualTo(2);
    }

    @Test
    @DisplayName("RG-0009 : une entrée dont le répertoire n'est pas un chemin valide est ignorée et comptée, sans erreur")
    void repertoire_invalide() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID, entree("attachment", "D:\\dev\u0000invalide"),
                entree("attachment", CWD));

        Session session = sessions().getFirst();

        assertThat(session.repertoireLancement()).contains(Path.of(CWD));
        assertThat(session.lignesIgnorees()).isEqualTo(1);
    }

    @Test
    @DisplayName("RG-0009 : une ligne JSON qui n'est pas un objet est ignorée et comptée")
    void ligne_json_pas_un_objet() throws IOException {
        Session session = sessionDe("[1, 2]", "42", "\"texte\"", "null", promptHumain("2026-12-03T09:00:00.000Z"));

        assertThat(session.prompts()).hasSize(1);
        assertThat(session.lignesIgnorees()).isEqualTo(4);
    }

    @Test
    @DisplayName("RG-0009 : des octets qui ne sont pas de l'UTF-8 valide sont remplacés, la ligne est lue")
    void octets_utf8_invalides() throws IOException {
        Path dossier = Files.createDirectories(dossierSessions.resolve("D--dev-claude-dev-journal"));
        ByteArrayOutputStream contenu = new ByteArrayOutputStream();
        contenu.write((entree("attachment", CWD) + "\n" + promptHumain("2026-12-03T09:00:00.000Z") + "\n")
                .getBytes(StandardCharsets.UTF_8));
        contenu.write("{\"type\":\"custom-title\",\"customTitle\":\"Titre ".getBytes(StandardCharsets.UTF_8));
        contenu.write(0xFF);
        contenu.write("\",\"sessionId\":\"x\"}\n".getBytes(StandardCharsets.UTF_8));
        Files.write(dossier.resolve(ID + ".jsonl"), contenu.toByteArray());

        Session session = sessions().getFirst();

        assertThat(session.prompts()).hasSize(1);
        assertThat(session.titreDonne()).contains("Titre �");
        assertThat(session.lignesIgnorees()).isZero();
    }

    private Session sessionDe(String... lignes) throws IOException {
        String[] session = new String[lignes.length + 1];
        session[0] = entree("attachment", CWD);
        System.arraycopy(lignes, 0, session, 1, lignes.length);
        ecrireSession("D--dev-claude-dev-journal", ID, session);
        return sessions().getFirst();
    }

    /** Titre de session, sans horodatage, tel que Claude Code l'enregistre (docs/session-format.md). */
    private static String titre(String type, String champ, String valeur) {
        return JSON.createObjectNode().put("type", type).put(champ, valeur).put("sessionId", ID).toString();
    }

    private Optional<BigDecimal> coutDe(String... lignes) throws IOException {
        String[] session = new String[lignes.length + 1];
        session[0] = entree("attachment", CWD);
        System.arraycopy(lignes, 0, session, 1, lignes.length);
        ecrireSession("D--dev-claude-dev-journal", ID, session);
        return sessions().getFirst().dernierCout();
    }

    /** État de coût cumulé, sans horodatage, tel que Claude Code l'enregistre (docs/session-format.md). */
    private static String etatDeCout(String totalCostUSD) {
        // Écrit tel quel : le JSON réel porte un nombre décimal, pas une chaîne.
        return "{\"type\":\"cost-state\",\"sessionId\":\"" + ID + "\",\"totalCostUSD\":" + totalCostUSD
                + ",\"hasUnknownModelCost\":false}";
    }

    private List<AppelModele> appelsDe(String... lignes) throws IOException {
        String[] session = new String[lignes.length + 1];
        session[0] = entree("attachment", CWD);
        System.arraycopy(lignes, 0, session, 1, lignes.length);
        ecrireSession("D--dev-claude-dev-journal", ID, session);
        return sessions().getFirst().appels();
    }

    /** Un morceau d'appel au modèle, tel que Claude Code l'enregistre (docs/session-format.md). */
    private static String assistant(String horodatage, String requestId, String modele,
                                    long entree, long sortie, long lusCache, long ecritsCache) {
        ObjectNode morceau = JSON.createObjectNode().put("type", "assistant").put("cwd", CWD).put("timestamp", horodatage);
        if (requestId != null) {
            morceau.put("requestId", requestId);
        }
        ObjectNode message = morceau.putObject("message").put("role", "assistant").put("model", modele);
        message.putArray("content").addObject().put("type", "text").put("text", "réponse synthétique");
        message.putObject("usage")
                .put("input_tokens", entree)
                .put("output_tokens", sortie)
                .put("cache_read_input_tokens", lusCache)
                .put("cache_creation_input_tokens", ecritsCache);
        return morceau.toString();
    }

    @Test
    @DisplayName("RG-0009 (rapportHebdo-TECH-05) : une session verrouillée par un autre programme n'empêche pas de lire les autres")
    void session_verrouillee() throws IOException {
        String autre = "3f2b8c1e-0000-4000-8000-000000000002";
        ecrireSession("D--dev-claude-dev-journal", ID, entree("attachment", CWD));
        ecrireSession("D--dev-claude-dev-journal", autre, entree("attachment", CWD));
        Path verrouillee = dossierSessions.resolve("D--dev-claude-dev-journal").resolve(autre + ".jsonl");

        // Verrou exclusif : sous Windows, il interdit la lecture aux autres programmes.
        try (FileChannel canal = FileChannel.open(verrouillee, StandardOpenOption.READ, StandardOpenOption.WRITE);
                FileLock verrou = canal.lock()) {
            assertThat(verrou.isValid()).isTrue();
            assertThat(sessions()).extracting(Session::id).contains(ID);
        }
    }

    @Test
    @DisplayName("RG-0009 : la lecture compte un fichier de session illisible")
    void compte_un_fichier_illisible() throws IOException {
        String autre = "3f2b8c1e-0000-4000-8000-000000000002";
        ecrireSession("D--dev-claude-dev-journal", ID, entree("attachment", CWD));
        ecrireSession("D--dev-claude-dev-journal", autre, entree("attachment", CWD));
        Path verrouillee = dossierSessions.resolve("D--dev-claude-dev-journal").resolve(autre + ".jsonl");

        try (FileChannel canal = FileChannel.open(verrouillee, StandardOpenOption.READ, StandardOpenOption.WRITE);
                FileLock verrou = canal.lock()) {
            assertThat(verrou.isValid()).isTrue();
            assertThat(new JsonlSourceSessions(dossierSessions).sessions().fichiersIllisibles()).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("RG-0009 : sans fichier illisible, la lecture compte zéro fichier illisible")
    void aucun_fichier_illisible() throws IOException {
        ecrireSession("D--dev-claude-dev-journal", ID, entree("attachment", CWD), "{ligne illisible");

        assertThat(new JsonlSourceSessions(dossierSessions).sessions().fichiersIllisibles()).isZero();
    }

    @Test
    @DisplayName("RG-0013 : un prompt humain porte l'identifiant de son entrée")
    void identifiant_d_un_prompt() throws IOException {
        assertThat(promptsDe(avecUuid(promptHumain("2026-12-03T09:00:00.000Z"), "u-0001")))
                .extracting(PromptHumain::idEntree).containsExactly(Optional.of("u-0001"));
    }

    @Test
    @DisplayName("RG-0013 : un prompt humain sans uuid n'a pas d'identifiant")
    void prompt_sans_identifiant() throws IOException {
        assertThat(promptsDe(promptHumain("2026-12-03T09:00:00.000Z")))
                .extracting(PromptHumain::idEntree).containsExactly(Optional.empty());
    }

    @Test
    @DisplayName("RG-0013 : un appel au modèle est identifié par son requestId")
    void identifiant_d_un_appel() throws IOException {
        assertThat(appelsDe(
                avecUuid(assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 0, 0), "u-0001"),
                avecUuid(assistant("2026-12-03T09:01:00.000Z", "req_1", "claude-opus-5-5", 3, 500, 0, 0), "u-0002")))
                .extracting(AppelModele::idEntree).containsExactly(Optional.of("req_1"));
    }

    @Test
    @DisplayName("RG-0013 : un appel au modèle sans requestId est identifié par l'uuid de son premier morceau")
    void identifiant_d_un_appel_sans_request_id() throws IOException {
        assertThat(appelsDe(
                avecUuid(assistant("2026-12-03T09:01:00.000Z", null, "claude-opus-5-5", 3, 500, 0, 0), "u-0001")))
                .extracting(AppelModele::idEntree).containsExactly(Optional.of("u-0001"));
    }

    @Test
    @DisplayName("RG-0013 (rapportHebdo-TECH-18) : un prompt humain dont l'uuid est vide n'a pas d'identifiant")
    void prompt_a_uuid_vide() throws IOException {
        assertThat(promptsDe(avecUuid(promptHumain("2026-12-03T09:00:00.000Z"), "")))
                .extracting(PromptHumain::idEntree).containsExactly(Optional.empty());
    }

    @Test
    @DisplayName("RG-0013 (rapportHebdo-TECH-18) : un appel au modèle dont le requestId est vide est identifié par l'uuid de son premier morceau")
    void appel_a_request_id_vide() throws IOException {
        assertThat(appelsDe(
                avecUuid(assistant("2026-12-03T09:01:00.000Z", "", "claude-opus-5-5", 3, 500, 0, 0), "u-0001")))
                .extracting(AppelModele::idEntree).containsExactly(Optional.of("u-0001"));
    }

    @Test
    @DisplayName("RG-0013 : une entrée derived-from donne les sessions dont la session est issue, quel que soit via")
    void sessions_d_origine() throws IOException {
        assertThat(sessionDe(issueDe("autre-1", "fork", "autre-2", "launch")).issueDe())
                .containsExactlyInAnyOrder("autre-1", "autre-2");
    }

    @Test
    @DisplayName("RG-0013 : une entrée derived-from qui désigne la session elle-même (compact) n'en fait pas une origine")
    void compact_n_est_pas_une_origine() throws IOException {
        assertThat(sessionDe(issueDe(ID, "compact")).issueDe()).isEmpty();
    }

    @Test
    @DisplayName("RG-0013 : une session sans entrée derived-from n'est issue d'aucune session")
    void session_issue_d_aucune() throws IOException {
        assertThat(sessionDe(promptHumain("2026-12-03T09:00:00.000Z")).issueDe()).isEmpty();
    }

    /** Entrée derived-from, sans horodatage, telle que Claude Code l'enregistre (docs/session-format.md). */
    private static String issueDe(String... idsEtVias) {
        ObjectNode entree = JSON.createObjectNode().put("type", "derived-from").put("sessionId", ID);
        ArrayNode sessions = entree.putArray("sessions");
        for (int i = 0; i < idsEtVias.length; i += 2) {
            sessions.addObject().put("id", idsEtVias[i]).put("via", idsEtVias[i + 1]);
        }
        return entree.toString();
    }

    private static String avecUuid(String entree, String uuid) throws IOException {
        return ((ObjectNode) JSON.readTree(entree)).put("uuid", uuid).toString();
    }

    private List<Session> sessions() {
        return new JsonlSourceSessions(dossierSessions).sessions().sessions();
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
