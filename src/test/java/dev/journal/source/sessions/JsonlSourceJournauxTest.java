package dev.journal.source.sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.application.recadrages.port.LectureJournaux;
import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.JournalSession;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Fichiers JSONL synthétiques, jamais copiés de vraies sessions (D-0009). */
class JsonlSourceJournauxTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ID = "3f2b8c1e-0000-4000-8000-000000000001";
    private static final String AUTRE = "3f2b8c1e-0000-4000-8000-000000000002";
    private static final String CWD = "D:\\dev\\claude\\dev-journal";

    @TempDir
    Path dossierSessions;

    @Test
    @DisplayName("recadrages-RG-0003 : un prompt humain est lu avec son texte, son horodatage, son uuid et sa position")
    void prompt_humain() throws IOException {
        Path fichier = ecrireSession(entree("attachment"), avecUuid(promptHumain("2026-12-10T09:00:00Z", "non, pas ça"), "u-1"));

        JournalSession journal = journaux().getFirst();

        assertThat(journal.id()).isEqualTo(ID);
        assertThat(journal.repertoireLancement()).hasValue(Path.of(CWD));
        assertThat(journal.echanges()).containsExactly(new Echange.Prompt(Instant.parse("2026-12-10T09:00:00Z"),
                Optional.of("u-1"), new Position(fichier, 2), "non, pas ça"));
    }

    @Test
    @Disabled("recadrages-FONC-04 : en attente de la décision de l'utilisateur")
    @DisplayName("recadrages-RG-0002 : un résumé de compaction n'est pas un prompt humain (rapportHebdo-RG-0004, ajouté en revue fonctionnelle, recadrages-FONC-04)")
    void resume_de_compaction() throws IOException {
        ObjectNode resume = JSON.createObjectNode().put("type", "user").put("cwd", CWD)
                .put("timestamp", "2026-12-10T09:05:00Z").put("isCompactSummary", true)
                .put("isVisibleInTranscriptOnly", true).put("turnOrigin", "human");
        resume.putObject("message").put("role", "user")
                .put("content", "This session is being continued from a previous conversation. Summary: non, pas ça.");
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "continue"), resume.toString());

        assertThat(journaux().getFirst().prompts()).extracting(Echange.Prompt::texte).containsExactly("continue");
    }

    @Test
    @Disabled("recadrages-FONC-04 : en attente de la décision de l'utilisateur")
    @DisplayName("recadrages-RG-0002 : la sortie d'une commande shell tapée par l'utilisateur (!…) n'est pas un prompt humain (rapportHebdo-RG-0004, ajouté en revue fonctionnelle, recadrages-FONC-04)")
    void sortie_de_commande_shell() throws IOException {
        ObjectNode sortie = JSON.createObjectNode().put("type", "user").put("cwd", CWD)
                .put("timestamp", "2026-12-10T09:05:00Z").put("turnOrigin", "human");
        sortie.putObject("message").put("role", "user")
                .put("content", "<bash-stdout>erreur de compilation</bash-stdout><bash-stderr></bash-stderr>");
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "continue"), sortie.toString());

        assertThat(journaux().getFirst().prompts()).extracting(Echange.Prompt::texte).containsExactly("continue");
    }

    @Test
    @Disabled("recadrages-FONC-04 : en attente de la décision de l'utilisateur")
    @DisplayName("recadrages-RG-0002 : une commande de Claude Code (/…) d'origine humaine n'est pas un prompt humain (rapportHebdo-RG-0004, ajouté en revue fonctionnelle, recadrages-FONC-04)")
    void commande_claude_code() throws IOException {
        ObjectNode commande = (ObjectNode) JSON.readTree(promptHumain("2026-12-10T09:05:00Z",
                "<command-message>revue</command-message>\n<command-name>/revue</command-name>\n"
                        + "<command-args>non, relis tout</command-args>"));
        commande.put("turnOrigin", "human");
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "continue"), commande.toString());

        assertThat(journaux().getFirst().prompts()).extracting(Echange.Prompt::texte).containsExactly("continue");
    }

    @Test
    @DisplayName("recadrages-RG-0012 : une ligne qui n'est pas du JSON, ou du JSON qui n'est pas un objet, est ignorée et comptée, et la lecture continue")
    void lignes_ignorees() throws IOException {
        ecrireSession(entree("attachment"), "{ pas du json", "[1, 2]", "",
                promptHumain("2026-12-10T09:00:00Z", "continue"));

        JournalSession journal = journaux().getFirst();

        assertThat(journal.lignesIgnorees()).isEqualTo(2);
        assertThat(journal.prompts()).hasSize(1);
        assertThat(journal.prompts().getFirst().position().ligne()).isEqualTo(5);
    }

    @Test
    @DisplayName("recadrages-RG-0012 : un type d'entrée inconnu est lu sans être compté, un champ inconnu est sans effet")
    void type_et_champ_inconnus() throws IOException {
        ObjectNode avecChampInconnu = (ObjectNode) JSON.readTree(promptHumain("2026-12-10T09:00:00Z", "continue"));
        avecChampInconnu.put("champInconnu", 42);
        ecrireSession(entree("type-inconnu"), avecChampInconnu.toString());

        JournalSession journal = journaux().getFirst();

        assertThat(journal.lignesIgnorees()).isZero();
        assertThat(journal.prompts()).extracting(Echange.Prompt::texte).containsExactly("continue");
    }

    @Test
    @DisplayName("recadrages-RG-0012 : une entrée dont l'horodatage est illisible est ignorée et comptée")
    void horodatage_illisible() throws IOException {
        ecrireSession(entree("attachment"), promptHumain("pas une date", "ignoré"),
                promptHumain("2026-12-10T09:00:00Z", "lu"));

        JournalSession journal = journaux().getFirst();

        assertThat(journal.lignesIgnorees()).isEqualTo(1);
        assertThat(journal.prompts()).extracting(Echange.Prompt::texte).containsExactly("lu");
    }

    @Test
    @DisplayName("recadrages-RG-0012 : un fichier verrouillé est sauté et compté, les autres sont lus")
    void fichier_verrouille() throws IOException {
        ecrireSession(entree("attachment"));
        Path verrouille = Files.write(dossierSessions.resolve("D--dev-claude-dev-journal").resolve(AUTRE + ".jsonl"),
                List.of(entree("attachment")), StandardCharsets.UTF_8);

        // Verrou exclusif : sous Windows, il interdit la lecture aux autres programmes.
        try (FileChannel canal = FileChannel.open(verrouille, StandardOpenOption.READ, StandardOpenOption.WRITE);
                FileLock verrou = canal.lock()) {
            assertThat(verrou.isValid()).isTrue();
            LectureJournaux lecture = new JsonlSourceJournaux(dossierSessions).journaux();
            assertThat(lecture.journaux()).extracting(JournalSession::id).containsExactly(ID);
            assertThat(lecture.fichiersIllisibles()).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("recadrages-RG-0012 : JsonlSourceSessions et JsonlSourceJournaux comptent les mêmes lignes ignorées")
    void memes_lignes_ignorees_que_rapport_hebdo() throws IOException {
        ecrireSession(entree("attachment"), "{ pas du json", "\"texte\"", promptHumain("pas une date", "ignoré"),
                "", promptHumain("2026-12-10T09:00:00Z", "lu"));

        int parLeRapport = new JsonlSourceSessions(dossierSessions).sessions().sessions().getFirst().lignesIgnorees();

        assertThat(journaux().getFirst().lignesIgnorees()).isEqualTo(parLeRapport).isEqualTo(3);
    }

    @Test
    @DisplayName("recadrages-RG-0007 : une entrée derived-from donne les sessions dont le journal est issu, sauf lui-même")
    void issu_de() throws IOException {
        ObjectNode issueDe = JSON.createObjectNode().put("type", "derived-from").put("sessionId", ID);
        issueDe.putArray("sessions").addObject().put("id", AUTRE).put("via", "resume");
        ((com.fasterxml.jackson.databind.node.ArrayNode) issueDe.get("sessions")).addObject().put("id", ID)
                .put("via", "compact");
        ecrireSession(entree("attachment"), issueDe.toString());

        assertThat(journaux().getFirst().issueDe()).containsExactly(AUTRE);
    }

    @Test
    @DisplayName("recadrages-RG-0010 : le titre affiché du journal suit rapportHebdo-RG-0007 : dernier titre donné, sinon dernier généré, sinon identifiant court")
    void titre_affiche() throws IOException {
        ecrireSession(
                JSON.createObjectNode().put("type", "ai-title").put("aiTitle", "Titre généré").toString(),
                JSON.createObjectNode().put("type", "custom-title").put("customTitle", "Premier titre").toString(),
                JSON.createObjectNode().put("type", "custom-title").put("customTitle", "Titre\ndonné").toString(),
                JSON.createObjectNode().put("type", "custom-title").put("customTitle", "  ").toString(),
                promptHumain("2026-12-10T09:00:00Z", "non, pas ça"));

        assertThat(journaux().getFirst().titreAffiche()).isEqualTo("Titre donné");
    }

    @Test
    @DisplayName("recadrages-RG-0003 : un bloc text d'une entrée assistant est une réponse, un bloc tool_use un appel d'outil avec son nom et sa cible")
    void reponse_et_appel_d_outil() throws IOException {
        ObjectNode assistant = assistant("2026-12-10T09:01:00Z");
        ArrayNode contenu = (ArrayNode) assistant.get("message").get("content");
        contenu.addObject().put("type", "text").put("text", "Je lance les tests.");
        contenu.addObject().put("type", "tool_use").put("id", "toolu_1").put("name", "Bash")
                .putObject("input").put("command", "mvnw test").put("description", "Lance les tests");
        Path fichier = ecrireSession(entree("attachment"), avecUuid(assistant.toString(), "a-1"));

        assertThat(journaux().getFirst().echanges()).containsExactly(
                new Echange.Reponse(Instant.parse("2026-12-10T09:01:00Z"), Optional.of("a-1"), new Position(fichier, 2),
                        "Je lance les tests."),
                new Echange.AppelOutil(Instant.parse("2026-12-10T09:01:00Z"), Optional.of("a-1"),
                        new Position(fichier, 2), "toolu_1", "Bash", "mvnw test"));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : un texte [Request interrupted by user] dans une entrée user est une interruption")
    void interruption() throws IOException {
        Path fichier = ecrireSession(entree("attachment"),
                avecUuid(userTexte("2026-12-10T09:02:00Z", "[Request interrupted by user]"), "i-1"));

        assertThat(journaux().getFirst().echanges()).containsExactly(new Echange.Interruption(
                Instant.parse("2026-12-10T09:02:00Z"), Optional.of("i-1"), new Position(fichier, 2)));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : une commande dont une notification de tâche killed porte le même tool-use-id a un résultat « interrompu », même avec un Exit code")
    void commande_arretee() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                resultat("2026-12-10T09:03:00Z", "toolu_1", true, "Exit code 137\n[INFO] Building"),
                notification("toolu_1", "killed"));

        assertThat(resultats()).containsExactly(new Echange.ResultatOutil(Instant.parse("2026-12-10T09:03:00Z"),
                Optional.empty(), resultats().getFirst().position(), "toolu_1", new Resultat.Interrompu()));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : une notification de tâche completed ne change pas le résultat de la commande")
    void commande_terminee() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                resultat("2026-12-10T09:03:00Z", "toolu_1", false, "BUILD SUCCESS"), notification("toolu_1", "completed"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat).containsExactly(new Resultat.Reussi());
    }

    @Test
    @DisplayName("recadrages-RG-0003 : [Tool call interrupted: the session ended…] n'est pas une interruption")
    void fin_de_session_pas_une_interruption() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                resultat("2026-12-10T09:03:00Z", "toolu_1", true,
                        "[Tool call interrupted: the session ended before the tool finished]"));

        assertThat(journaux().getFirst().echanges()).noneMatch(Echange.Interruption.class::isInstance);
    }

    @Test
    @DisplayName("recadrages-RG-0003 : [Request interrupted by user for tool use] qui suit un refus par l'utilisateur n'est pas une interruption")
    void marqueur_de_refus_pas_une_interruption() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "rm -rf docs"),
                refus("2026-12-10T09:01:30Z", "toolu_1"),
                userTexte("2026-12-10T09:01:30Z", "[Request interrupted by user for tool use]"));

        assertThat(journaux().getFirst().echanges()).noneMatch(Echange.Interruption.class::isInstance);
    }

    @Test
    @DisplayName("recadrages-RG-0003 : [Request interrupted by user for tool use] sans refus juste avant rend « interrompu » le dernier appel d'outil sans résultat")
    void marqueur_sans_refus_interrompt_l_appel() throws IOException {
        Path fichier = ecrireSession(entree("attachment"), appelBash("2026-12-10T09:00:00Z", "toolu_0", "git status"),
                resultat("2026-12-10T09:00:10Z", "toolu_0", false, "clean"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                userTexte("2026-12-10T09:02:00Z", "[Request interrupted by user for tool use]"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::idAppel, Echange.ResultatOutil::resultat)
                .containsExactly(tuple("toolu_0", new Resultat.Reussi()), tuple("toolu_1", new Resultat.Interrompu()));
        assertThat(journaux().getFirst().echanges()).filteredOn(Echange.Interruption.class::isInstance)
                .extracting(Echange::position).containsExactly(new Position(fichier, 5));
    }

    @Test
    @DisplayName("recadrages-RG-0004 : permissionDecision reject avec reasonType hook donne un refus d'origine « hook »")
    void refus_par_hook() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "git push --force"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "PreToolUse:Bash hook error: "
                        + "[node \"D:/x/.claude/hooks/bloquer-git.js\"]: push forcé interdit"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat).singleElement()
                .isInstanceOfSatisfying(Resultat.Refus.class,
                        refus -> assertThat(refus.origine()).isEqualTo(Resultat.Origine.HOOK));
    }

    @Test
    @DisplayName("recadrages-RG-0004 : le nom du hook est le nom du fichier du dernier argument entre crochets, sans chemin ni extension")
    void nom_du_hook() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "git reset --hard"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "PreToolUse:Bash hook error: "
                        + "[node \"D:/x/.claude/hooks/bloquer-git.js\"]: reset interdit"));

        assertThat(refus().hook()).contains("bloquer-git");
    }

    @Test
    @DisplayName("recadrages-RG-0012 : un hook qui refuse avec un message vide a une raison absente, affichée « inconnue » (ajouté en route)")
    void hook_sans_raison() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "git status"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "PreToolUse:Bash hook error: "
                        + "[node \"D:/x/.claude/hooks/bloquer-git.js\"]: "));

        assertThat(refus().hook()).contains("bloquer-git");
        assertThat(refus().message()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0012 : un refus par hook sans commande entre crochets a le hook « inconnu » et le message entier (recadrages-TECH-01)")
    void hook_sans_commande_entre_crochets() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "git push"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "PreToolUse:Bash hook error: push interdit ici"));

        assertThat(refus().hook()).isEmpty();
        assertThat(refus().message()).contains("PreToolUse:Bash hook error: push interdit ici");
    }

    @Test
    @DisplayName("recadrages-RG-0004 : un chemin de hook avec des barres obliques inverses donne le même nom")
    void nom_du_hook_chemin_windows() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "git reset --hard"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "PreToolUse:Bash hook error: "
                        + "[node \"D:\\x\\.claude\\hooks\\bloquer-git.js\"]: reset interdit"));

        assertThat(refus().hook()).contains("bloquer-git");
    }

    @Test
    @DisplayName("recadrages-RG-0004 : le message du hook est ce qui suit « ]: »")
    void message_du_hook() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "git reset --hard"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "PreToolUse:Bash hook error: "
                        + "[node \"D:/x/.claude/hooks/bloquer-git.js\"]: reset interdit"));

        assertThat(refus().message()).contains("reset interdit");
    }

    @Test
    @DisplayName("recadrages-RG-0004 : reasonType classifier donne un refus d'origine « classifieur » avec la catégorie entre crochets après Reason:")
    void refus_par_classifieur() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "curl http://exemple.test"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "classifier", "Permission for this action has been denied "
                        + "by the Claude Code auto mode classifier. Reason: [Exfiltration] envoi vers un hôte inconnu"));

        assertThat(refus()).extracting(Resultat.Refus::origine, Resultat.Refus::categorie)
                .containsExactly(Resultat.Origine.CLASSIFIEUR, Optional.of("Exfiltration"));
    }

    @Test
    @DisplayName("recadrages-RG-0004 : reasonType safetyCheck donne un refus d'origine « vérification de sécurité »")
    void refus_par_verification_de_securite() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "rm -rf /"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "safetyCheck",
                        "Permission denied by a built-in Claude Code safety check."));

        assertThat(refus().origine()).isEqualTo(Resultat.Origine.VERIFICATION_SECURITE);
    }

    @Test
    @DisplayName("recadrages-RG-0004 : toolDenialKind user-rejected sans permissionDecision donne un refus d'origine « utilisateur »")
    void refus_par_l_utilisateur() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "rm -rf docs"),
                refus("2026-12-10T09:01:30Z", "toolu_1"));

        assertThat(refus().origine()).isEqualTo(Resultat.Origine.UTILISATEUR);
    }

    @Test
    @DisplayName("recadrages-RG-0004 : un accord (decision accept, quelle que soit la source) n'est pas un refus")
    void accord_pas_un_refus() throws IOException {
        ObjectNode accord = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:01:30Z", "toolu_1", false, "fait"));
        accord.putObject("permissionDecision").put("decision", "accept").put("source", "user_temporary")
                .put("grantScope", "once");
        ObjectNode parRegle = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:02:30Z", "toolu_2", false, "fait"));
        parRegle.putObject("permissionDecision").put("decision", "accept").put("source", "hook")
                .put("reasonType", "hook");
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test"), accord.toString(),
                appelBash("2026-12-10T09:02:00Z", "toolu_2", "mvnw verify"), parRegle.toString());

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.Reussi(), new Resultat.Reussi());
    }

    @Test
    @DisplayName("recadrages-RG-0004 : un refus n'est ni une erreur d'outil ni une commande en échec, même avec is_error et un message Exit code")
    void refus_avec_exit_code() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw deploy"),
                rejet("2026-12-10T09:01:01Z", "toolu_1", "hook", "Exit code 2\nPreToolUse:Bash hook error: "
                        + "[node \"D:/x/.claude/hooks/bloquer-deploy.js\"]: déploiement interdit"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat).singleElement()
                .isInstanceOf(Resultat.Refus.class);
    }

    @Test
    @DisplayName("recadrages-RG-0005 : un résultat is_error qui n'est ni un refus, ni un Exit code, ni une interruption est une erreur d'outil")
    void erreur_d_outil() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                resultat("2026-12-10T09:01:01Z", "toolu_1", true, "File does not exist."));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.Erreur("File does not exist."));
    }

    @Test
    @DisplayName("recadrages-RG-0005 : les balises <tool_use_error> sont retirées du message")
    void balises_retirees() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                resultat("2026-12-10T09:01:01Z", "toolu_1", true,
                        "<tool_use_error>String to replace not found in file.</tool_use_error>"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.Erreur("String to replace not found in file."));
    }

    @Test
    @DisplayName("recadrages-RG-0005 : un résultat sans is_error n'est pas une erreur, même si son texte ressemble à un message d'erreur")
    void sans_is_error() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"),
                resultat("2026-12-10T09:01:01Z", "toolu_1", false, "<tool_use_error>File does not exist.</tool_use_error>"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat).containsExactly(new Resultat.Reussi());
    }

    @Test
    @DisplayName("recadrages-RG-0005 : un résultat dont le contenu est une liste de blocs texte est lu comme leur texte joint")
    void contenu_en_blocs() throws IOException {
        ObjectNode entree = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:01:01Z", "toolu_1", true, ""));
        ArrayNode blocs = ((ObjectNode) entree.get("message").get("content").get(0)).putArray("content");
        blocs.addObject().put("type", "text").put("text", "Première partie.");
        blocs.addObject().put("type", "text").put("text", "Seconde partie.");
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw verify"), entree.toString());

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.Erreur("Première partie.\nSeconde partie."));
    }

    @Test
    @DisplayName("recadrages-RG-0005 : la cible est, dans l'ordre, command, file_path, notebook_path, path, pattern, url, query")
    void ordre_des_cibles() throws IOException {
        ObjectNode assistant = assistant("2026-12-10T09:01:00Z");
        ArrayNode contenu = (ArrayNode) assistant.get("message").get("content");
        contenu.addObject().put("type", "tool_use").put("id", "t1").put("name", "Edit").putObject("input")
                .put("old_string", "a").put("file_path", "src/A.java");
        contenu.addObject().put("type", "tool_use").put("id", "t2").put("name", "Grep").putObject("input")
                .put("pattern", "TODO").put("path", "src");
        contenu.addObject().put("type", "tool_use").put("id", "t3").put("name", "WebSearch").putObject("input")
                .put("query", "jackson").put("url", "https://exemple.test");
        contenu.addObject().put("type", "tool_use").put("id", "t4").put("name", "NotebookEdit").putObject("input")
                .put("notebook_path", "n.ipynb").put("path", "autre");
        contenu.addObject().put("type", "tool_use").put("id", "t5").put("name", "Glob").putObject("input")
                .put("pattern", "**/*.java").put("query", "x");
        ecrireSession(entree("attachment"), assistant.toString());

        assertThat(journaux().getFirst().echanges()).map(echange -> ((Echange.AppelOutil) echange).cible())
                .containsExactly(Optional.of("src/A.java"), Optional.of("src"), Optional.of("https://exemple.test"),
                        Optional.of("n.ipynb"), Optional.of("**/*.java"));
    }

    @Test
    @DisplayName("recadrages-RG-0005 : un appel sans aucun de ces paramètres a la cible « inconnue »")
    void cible_inconnue() throws IOException {
        ObjectNode assistant = assistant("2026-12-10T09:01:00Z");
        ((ArrayNode) assistant.get("message").get("content")).addObject().put("type", "tool_use").put("id", "t1")
                .put("name", "TodoWrite").putObject("input").putArray("todos");
        ecrireSession(entree("attachment"), assistant.toString());

        assertThat(journaux().getFirst().echanges()).map(echange -> ((Echange.AppelOutil) echange).cible())
                .containsExactly(Optional.empty());
    }

    @Test
    @DisplayName("recadrages-RG-0014 : Exit code 1 suivi de la sortie donne une commande en échec de code 1")
    void commande_en_echec() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test"),
                resultat("2026-12-10T09:01:30Z", "toolu_1", true, "Exit code 1\n[ERROR] Tests run: 3, Failures: 1"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat).singleElement()
                .isInstanceOfSatisfying(Resultat.EchecCommande.class, echec -> assertThat(echec.code()).isEqualTo(1));
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un code de sortie Windows au-delà d'un int (3221225477) donne une commande en échec, sans faire échouer la lecture (recadrages-TECH-02)")
    void code_de_sortie_windows() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "outil.exe"),
                resultat("2026-12-10T09:01:30Z", "toolu_1", true, "Exit code 3221225477\nAccès refusé"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat).singleElement()
                .isInstanceOfSatisfying(Resultat.EchecCommande.class, echec -> {
                    assertThat(String.valueOf(echec.code())).isEqualTo("3221225477");
                    assertThat(echec.premiereLigne()).contains("Accès refusé");
                });
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un code de sortie négatif (-1073741819) donne une commande en échec (recadrages-TECH-13)")
    void code_de_sortie_negatif() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "outil.exe"),
                resultat("2026-12-10T09:01:30Z", "toolu_1", true, "Exit code -1073741819\nAccès refusé"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.EchecCommande(-1_073_741_819L, Optional.of("Accès refusé")));
    }

    @Test
    @DisplayName("recadrages-RG-0014 : la première ligne de sortie est la première ligne non vide après la ligne Exit code")
    void premiere_ligne_de_sortie() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test"),
                resultat("2026-12-10T09:01:30Z", "toolu_1", true, "Exit code 1\n\n   \n[ERROR] Tests run: 3\nsuite"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.EchecCommande(1, Optional.of("[ERROR] Tests run: 3")));
    }

    @Test
    @DisplayName("recadrages-RG-0014 : une sortie dont les lignes se terminent par \\r\\n donne une première ligne sans \\r")
    void sortie_windows() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test"),
                resultat("2026-12-10T09:01:30Z", "toolu_1", true, "Exit code 1\r\n\r\nBUILD FAILURE\r\nsuite\r\n"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.EchecCommande(1, Optional.of("BUILD FAILURE")));
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un résultat Exit code 0 en erreur n'est pas une commande en échec (traité comme erreur d'outil)")
    void exit_code_zero() throws IOException {
        ecrireSession(entree("attachment"), appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test"),
                resultat("2026-12-10T09:01:30Z", "toolu_1", true, "Exit code 0\nrien"));

        assertThat(resultats()).extracting(Echange.ResultatOutil::resultat)
                .containsExactly(new Resultat.Erreur("Exit code 0\nrien"));
    }

    private Resultat.Refus refus() {
        return (Resultat.Refus) resultats().getFirst().resultat();
    }

    private List<Echange.ResultatOutil> resultats() {
        return journaux().getFirst().echanges().stream()
                .filter(Echange.ResultatOutil.class::isInstance).map(Echange.ResultatOutil.class::cast).toList();
    }

    private List<JournalSession> journaux() {
        return new JsonlSourceJournaux(dossierSessions).journaux().journaux();
    }

    private Path ecrireSession(String... lignes) throws IOException {
        Path dossier = Files.createDirectories(dossierSessions.resolve("D--dev-claude-dev-journal"));
        return Files.write(dossier.resolve(ID + ".jsonl"), Arrays.asList(lignes), StandardCharsets.UTF_8);
    }

    private static String avecUuid(String entree, String uuid) throws IOException {
        return ((ObjectNode) JSON.readTree(entree)).put("uuid", uuid).toString();
    }

    private static String promptHumain(String horodatage, String texte) {
        ObjectNode entree = JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage);
        entree.putObject("origin").put("kind", "human");
        entree.putObject("message").put("role", "user").put("content", texte);
        return entree.toString();
    }

    /** Entrée user sans origine humaine, dont le contenu est un bloc de texte (forme des marqueurs d'interruption). */
    private static String userTexte(String horodatage, String texte) {
        ObjectNode entree = JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage);
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "text")
                .put("text", texte);
        return entree.toString();
    }

    private static String appelBash(String horodatage, String id, String commande) {
        ObjectNode entree = assistant(horodatage);
        ((ArrayNode) entree.get("message").get("content")).addObject().put("type", "tool_use").put("id", id)
                .put("name", "Bash").putObject("input").put("command", commande);
        return entree.toString();
    }

    private static String resultat(String horodatage, String idAppel, boolean erreur, String texte) {
        ObjectNode entree = JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage);
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "tool_result")
                .put("tool_use_id", idAppel).put("is_error", erreur).put("content", texte);
        return entree.toString();
    }

    /** Refus d'une permission par l'utilisateur, forme observée (docs/session-format.md). */
    private static String refus(String horodatage, String idAppel) {
        ObjectNode entree = JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage)
                .put("toolDenialKind", "user-rejected").put("toolUseResult", "User rejected tool use");
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "tool_result")
                .put("tool_use_id", idAppel).put("is_error", true)
                .put("content", "The user doesn't want to proceed with this tool use. The tool use was rejected.");
        return entree.toString();
    }

    /** Refus par permissionDecision, forme observée (docs/session-format.md). */
    private static String rejet(String horodatage, String idAppel, String reasonType, String message) {
        ObjectNode entree = JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage)
                .put("toolDenialKind", "permission-rule");
        entree.putObject("permissionDecision").put("decision", "reject").put("source", "hook")
                .put("reasonType", reasonType);
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "tool_result")
                .put("tool_use_id", idAppel).put("is_error", true).put("content", message);
        return entree.toString();
    }

    /** Notification de fin de tâche, forme observée (docs/session-format.md). */
    private static String notification(String idAppel, String statut) {
        return JSON.createObjectNode().put("type", "queue-operation").put("operation", "enqueue")
                .put("timestamp", "2026-12-10T09:03:01Z").put("content", "<task-notification>\n<task-id>b1</task-id>\n"
                        + "<tool-use-id>" + idAppel + "</tool-use-id>\n<status>" + statut + "</status>\n"
                        + "</task-notification>").toString();
    }

    private static ObjectNode assistant(String horodatage) {
        ObjectNode entree = JSON.createObjectNode().put("type", "assistant").put("cwd", CWD).put("timestamp", horodatage);
        entree.putObject("message").put("role", "assistant").put("model", "claude-opus-5-5").putArray("content");
        return entree;
    }

    private static String entree(String type) {
        return JSON.createObjectNode().put("type", type).put("cwd", CWD).toString();
    }
}
