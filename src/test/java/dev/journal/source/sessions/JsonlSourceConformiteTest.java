package dev.journal.source.sessions;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.journal.application.conformite.port.LectureConformite;
import dev.journal.application.recadrages.port.LectureJournaux;
import dev.journal.domaine.conformite.DetailAppel;
import dev.journal.domaine.conformite.JournalConformite;
import dev.journal.domaine.recadrages.Echange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Fichiers JSONL synthétiques, jamais copiés de vraies sessions (D-0009). */
class JsonlSourceConformiteTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ID = "3f2b8c1e-0000-4000-8000-000000000001";
    private static final String CWD = "D:\\dev\\claude\\dev-journal";

    @TempDir
    Path dossierSessions;

    @Test
    @DisplayName("conformite-RG-0016 : un fichier est lu une seule fois et donne à la fois le journal et le détail des appels")
    void journal_et_detail() throws IOException {
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "commite"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "git commit -m \"feat: x\"", "feat/conformite"),
                resultat("2026-12-10T09:01:02Z", "toolu_1", false, "ok"));

        JournalConformite journal = lire().journaux().getFirst();

        assertThat(journal.journal().echanges()).filteredOn(Echange.AppelOutil.class::isInstance)
                .extracting(echange -> ((Echange.AppelOutil) echange).id()).containsExactly("toolu_1");
        assertThat(journal.detail("toolu_1").branche()).hasValue("feat/conformite");
    }

    @Test
    @DisplayName("conformite-RG-0009 : la branche est celle de l'entrée de l'appel, pas celle d'une entrée suivante")
    void branche_de_l_entree_de_l_appel() throws IOException {
        ObjectNode resultatSurMaster = (ObjectNode) JSON.readTree(
                resultat("2026-12-10T09:01:02Z", "toolu_1", false, "ok"));
        resultatSurMaster.put("gitBranch", "master");
        ecrireSession(promptHumain("2026-12-10T09:00:00Z", "commite"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "git commit -m \"feat: x\"", "feat/conformite"),
                resultatSurMaster.toString(),
                appelBash("2026-12-10T09:02:00Z", "toolu_2", "git status", "master"));

        assertThat(lire().journaux().getFirst().detail("toolu_1").branche()).hasValue("feat/conformite");
    }

    @Test
    @DisplayName("conformite-RG-0016 : le journal lu est identique à celui de JsonlSourceJournaux ; lignes ignorées et fichiers illisibles comptés de même")
    void comme_recadrages() throws IOException {
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "commite"), "{pas du json",
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test", "main"),
                resultat("2026-12-10T09:01:02Z", "toolu_1", true, "Exit code 1"));
        Path autre = Files.createDirectories(dossierSessions.resolve("D--dev-emploie"));
        Files.write(autre.resolve("3f2b8c1e-0000-4000-8000-000000000009.jsonl"), new byte[] {(byte) 0xC3, 0x28});

        LectureConformite lecture = lire();
        LectureJournaux attendue = new JsonlSourceJournaux(dossierSessions).journaux();

        assertThat(lecture.journaux()).extracting(JournalConformite::journal).isEqualTo(attendue.journaux());
        assertThat(lecture.journaux().getFirst().journal().lignesIgnorees()).isEqualTo(1);
        assertThat(lecture.fichiersIllisibles()).isEqualTo(attendue.fichiersIllisibles());
    }

    @Test
    @DisplayName("conformite-RG-0004 : hiddenRunFailure, backgroundTaskId et input.run_in_background sont relevés pour leur appel")
    void echec_cache_et_arriere_plan() throws IOException {
        ObjectNode enFond = (ObjectNode) JSON.readTree(appelBash("2026-12-10T09:02:00Z", "toolu_2", "mvnw test", "main"));
        ((ObjectNode) enFond.at("/message/content/0/input")).put("run_in_background", true);
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "teste"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test", "main"),
                avecResultatOutil(resultat("2026-12-10T09:01:02Z", "toolu_1", false, "ok"), "hiddenRunFailure", "tests"),
                enFond.toString(),
                appelBash("2026-12-10T09:03:00Z", "toolu_3", "mvnw verify", "main"),
                avecResultatOutil(resultat("2026-12-10T09:03:01Z", "toolu_3", false, "lancé"), "backgroundTaskId", "b1"));

        JournalConformite journal = lire().journaux().getFirst();

        assertThat(journal.detail("toolu_1").echecCache()).isTrue();
        assertThat(journal.detail("toolu_1").arrierePlan()).isFalse();
        assertThat(journal.detail("toolu_2").arrierePlan()).isTrue();
        assertThat(journal.detail("toolu_2").echecCache()).isFalse();
        assertThat(journal.detail("toolu_3").arrierePlan()).isTrue();
    }

    @Test
    @DisplayName("conformite-RG-0004 : une notification est rattachée à l'appel de son tool-use-id, son statut gardé ; la dernière l'emporte")
    void notification_de_fin_de_tache() throws IOException {
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "teste"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test", "main"),
                notification("toolu_1", "completed"), notification("toolu_1", "failed"),
                appelBash("2026-12-10T09:02:00Z", "toolu_2", "mvnw test", "main"),
                notification("toolu_2", "completed"));

        JournalConformite journal = lire().journaux().getFirst();

        assertThat(journal.detail("toolu_1").finDeTache()).hasValue("failed");
        assertThat(journal.detail("toolu_2").finDeTache()).hasValue("completed");
    }

    @Test
    @DisplayName("conformite-RG-0016 : toolUseResult en texte sans effet ; notification sans tool-use-id ou sans statut ignorée ; sans gitBranch, branche inconnue")
    void formes_imprevues() throws IOException {
        ObjectNode resultatTexte = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:01:02Z", "toolu_1", true, "x"));
        resultatTexte.put("toolUseResult", "Error: hiddenRunFailure backgroundTaskId");
        ObjectNode sansBranche = (ObjectNode) JSON.readTree(appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test", "x"));
        sansBranche.remove("gitBranch");
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "teste"), sansBranche.toString(),
                resultatTexte.toString(),
                notificationBrute("<task-notification><status>failed</status></task-notification>"),
                notificationBrute("<task-notification><tool-use-id>toolu_1</tool-use-id></task-notification>"));

        assertThat(lire().journaux().getFirst().detail("toolu_1")).isEqualTo(DetailAppel.AUCUN);
    }

    @Test
    @DisplayName("conformite-RG-0011 et RG-0016 : bashEditDiff.files[].filePath donne les fichiers modifiés ; sans files lisible, aucun (ajouté en route : cas nominal)")
    void fichiers_modifies() throws IOException {
        ObjectNode avecFichiers = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:01:02Z", "toolu_1", false, "ok"));
        ArrayNode fichiers = avecFichiers.putObject("toolUseResult").putObject("bashEditDiff").putArray("files");
        fichiers.addObject().put("filePath", "D:\\dev\\claude\\dev-journal\\src\\Semaine.java");
        fichiers.addObject().put("filePath", "D:\\dev\\claude\\dev-journal\\README.md");
        ObjectNode sansFichiers = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:02:02Z", "toolu_2", false, "ok"));
        sansFichiers.putObject("toolUseResult").putObject("bashEditDiff").put("files", "illisible");
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "modifie"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "sed -i s/a/b/ src/Semaine.java README.md", "main"),
                avecFichiers.toString(),
                appelBash("2026-12-10T09:02:00Z", "toolu_2", "sed -i s/a/b/ x", "main"), sansFichiers.toString());

        JournalConformite journal = lire().journaux().getFirst();

        assertThat(journal.detail("toolu_1").fichiersModifies()).containsExactly(
                Path.of("D:\\dev\\claude\\dev-journal\\src\\Semaine.java"), Path.of("D:\\dev\\claude\\dev-journal\\README.md"));
        assertThat(journal.detail("toolu_2").fichiersModifies()).isEmpty();
    }

    @Test
    @DisplayName("conformite-TECH-04 : un chemin relatif de bashEditDiff est résolu sur le cwd de l'entrée du résultat")
    void fichier_modifie_relatif() throws IOException {
        ObjectNode resultat = (ObjectNode) JSON.readTree(resultat("2026-12-10T09:01:02Z", "toolu_1", false, "ok"));
        resultat.putObject("toolUseResult").putObject("bashEditDiff").putArray("files").addObject()
                .put("filePath", "src\\Semaine.java");
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "modifie"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "sed -i s/a/b/ src/Semaine.java", "main"),
                resultat.toString());

        assertThat(lire().journaux().getFirst().detail("toolu_1").fichiersModifies())
                .containsExactly(Path.of(CWD).resolve("src\\Semaine.java"));
    }

    private static String notificationBrute(String contenu) {
        return JSON.createObjectNode().put("type", "queue-operation").put("operation", "enqueue")
                .put("timestamp", "2026-12-10T09:03:01Z").put("content", contenu).toString();
    }

    @Test
    @DisplayName("conformite-RG-0004 : un résultat <tool_use_error> marque l'appel arrêté avant exécution ; une autre erreur non (ajouté en route)")
    void arret_avant_execution() throws IOException {
        ecrireSession(entree("attachment"), promptHumain("2026-12-10T09:00:00Z", "teste"),
                appelBash("2026-12-10T09:01:00Z", "toolu_1", "mvnw test", "main"),
                resultat("2026-12-10T09:01:01Z", "toolu_1", true, "<tool_use_error>Invalid</tool_use_error>"),
                appelBash("2026-12-10T09:02:00Z", "toolu_2", "mvnw test", "main"),
                resultat("2026-12-10T09:04:00Z", "toolu_2", true, "Command timed out after 2m"));

        JournalConformite journal = lire().journaux().getFirst();

        assertThat(journal.detail("toolu_1").arretAvantExecution()).isTrue();
        assertThat(journal.detail("toolu_2").arretAvantExecution()).isFalse();
    }

    /** Notification de fin de tâche, forme observée (docs/session-format.md). */
    private static String notification(String idAppel, String statut) {
        return JSON.createObjectNode().put("type", "queue-operation").put("operation", "enqueue")
                .put("timestamp", "2026-12-10T09:03:01Z").put("content", "<task-notification>\n<task-id>b1</task-id>\n"
                        + "<tool-use-id>" + idAppel + "</tool-use-id>\n<status>" + statut + "</status>\n"
                        + "</task-notification>").toString();
    }

    private static String avecResultatOutil(String entree, String champ, String valeur) throws IOException {
        ObjectNode json = (ObjectNode) JSON.readTree(entree);
        json.putObject("toolUseResult").put("stdout", "").put(champ, valeur);
        return json.toString();
    }

    private LectureConformite lire() {
        return new JsonlSourceConformite(dossierSessions).lire();
    }

    private Path ecrireSession(String... lignes) throws IOException {
        Path dossier = Files.createDirectories(dossierSessions.resolve("D--dev-claude-dev-journal"));
        return Files.write(dossier.resolve(ID + ".jsonl"), Arrays.asList(lignes), StandardCharsets.UTF_8);
    }

    private static String promptHumain(String horodatage, String texte) {
        ObjectNode entree = JSON.createObjectNode().put("type", "user").put("cwd", CWD).put("timestamp", horodatage);
        entree.putObject("origin").put("kind", "human");
        entree.putObject("message").put("role", "user").put("content", texte);
        return entree.toString();
    }

    private static String appelBash(String horodatage, String id, String commande, String branche) {
        ObjectNode entree = assistant(horodatage).put("gitBranch", branche);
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

    private static ObjectNode assistant(String horodatage) {
        ObjectNode entree = JSON.createObjectNode().put("type", "assistant").put("cwd", CWD).put("timestamp", horodatage);
        entree.putObject("message").put("role", "assistant").put("model", "claude-opus-5-5").putArray("content");
        return entree;
    }

    private static String entree(String type) {
        return JSON.createObjectNode().put("type", type).put("cwd", CWD).toString();
    }
}
