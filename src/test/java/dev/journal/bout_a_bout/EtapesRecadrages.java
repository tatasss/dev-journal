package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Étapes des scénarios recadrages. Prépare des sessions synthétiques, lance la vraie CLI, vérifie le relevé
 * (D-0011). L'état du scénario est partagé avec les étapes de rapportHebdo par {@link Monde} (D-0024).
 */
public class EtapesRecadrages {

    private static final ObjectMapper JSON = new ObjectMapper();
    /** Moments tels que le relevé les écrit (docs/tech/recadrages.md, « Format du relevé »). */
    private static final DateTimeFormatter MOMENT_DU_RELEVE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    /** Moments tels que les scénarios les écrivent, dans les tableaux. */
    private static final DateTimeFormatter MOMENT_FRANCAIS =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm", Locale.FRENCH);
    private static final DateTimeFormatter JOUR_FRANCAIS = DateTimeFormatter.ofPattern("EEEE d MMMM uuuu", Locale.FRENCH);
    private static final String PROMPT = "  > **Prompt :** ";

    private final Monde monde;
    /** Étapes de session et de titre de rapportHebdo, réutilisées telles quelles. */
    private final EtapesRapportHebdo rapportHebdo;
    /** Moment de la dernière entrée écrite par session : une action sans heure suit l'étape qui la précède. */
    private final Map<String, LocalDateTime> derniersMoments = new HashMap<>();
    /** Dernier appel d'outil par session, auquel répondent les étapes « cette commande », « l'outil ». */
    private final Map<String, String> derniersAppels = new HashMap<>();
    private int appels;
    /** Session de la dernière action de Claude. */
    private String derniereSession;
    /** Hash complet du dernier commit, que désigne « ce commit ». */
    private String dernierCommit;
    /** Prompt long écrit par le scénario, que l'extrait doit tronquer. */
    private String promptLong;
    /** Occurrence ou motif trouvé par la dernière étape « le relevé liste… » (« ce recadrage », « ce motif »). */
    private List<String> courante = List.of();
    /** Relevé produit par la dernière commande, que vérifient les étapes « le relevé… ». */
    private Path releve;

    public EtapesRecadrages(Monde monde, EtapesRapportHebdo rapportHebdo) {
        this.monde = monde;
        this.rapportHebdo = rapportHebdo;
    }

    @Étantdonné("la session {string} contient le prompt humain « {} » le {moment}")
    public void contient_le_prompt_humain(String nom, String texte, LocalDateTime quand) throws IOException {
        monde.ajouter(nom, monde.promptHumain(nom, quand, texte));
        derniersMoments.put(nom, quand);
    }

    @Étantdonné("dans la session {string}, Claude répond « {} »")
    public void claude_repond(String nom, String texte) throws IOException {
        LocalDateTime quand = suivant(nom);
        ObjectNode reponse = JSON.createObjectNode().put("type", "assistant").put("sessionId", monde.idDe(nom))
                .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(quand.atZone(monde.zone).toInstant()));
        ObjectNode message = reponse.putObject("message").put("role", "assistant").put("model", "claude-opus-5-5");
        message.putArray("content").addObject().put("type", "text").put("text", texte);
        monde.ajouter(nom, reponse);
        derniereSession = nom;
    }

    @Étantdonné("les sessions suivantes, chacune avec un prompt humain le {moment} :")
    public void sessions_suivantes(LocalDateTime quand, DataTable sessions) throws IOException {
        for (Map<String, String> ligne : sessions.asMaps()) {
            String nom = ligne.get("session");
            Path cwd = Files.createDirectories(monde.transposer(ligne.get("lancée depuis")));
            Path dossier = Files.createDirectories(monde.dossierSessions().resolve(Monde.encoder(cwd)));
            monde.fichiersSessions.put(nom, dossier.resolve(
                    UUID.nameUUIDFromBytes(nom.getBytes(StandardCharsets.UTF_8)) + ".jsonl"));
            monde.ajouter(nom, monde.entreeAvecCwd(nom, "attachment", cwd));
            contient_le_prompt_humain(nom, "prompt synthétique", quand);
        }
    }

    @Étantdonné("aucun relevé n'existe dans le dossier central")
    public void aucun_releve() throws IOException {
        Path dossier = monde.rapportCentral("_recadrages");
        if (Files.isDirectory(dossier)) {
            try (Stream<Path> fichiers = Files.list(dossier)) {
                assertThat(fichiers.map(Path::getFileName).map(Path::toString)).noneMatch(nom -> nom.endsWith(".md"));
            }
        }
    }

    @Quand("je lance le relevé des {int} semaines se terminant le {date}")
    public void je_lance_le_releve(int semaines, LocalDate dateFin) {
        lancerReleve("--semaines", String.valueOf(semaines), "--semaine", dateFin.toString());
    }

    @Quand("je lance le relevé avec le nombre de semaines « {} », se terminant le {date}")
    public void je_lance_le_releve_avec(String semaines, LocalDate dateFin) {
        lancerReleve("--semaines", semaines, "--semaine", dateFin.toString());
    }

    @Quand("je lance le relevé sans préciser de semaine")
    public void je_lance_le_releve_sans_semaine() {
        lancerReleve();
    }

    @Alors("^le mode d'emploi du relevé indique (\\d+) sessions? et (\\d+) projets? analysés?$")
    public void mode_d_emploi_sessions_et_projets(int sessions, int projets) throws IOException {
        assertThat(modeDEmploi()).anyMatch(ligne -> ligne.startsWith("Période : ")
                && ligne.endsWith(". " + compte(sessions, "session") + ", " + compte(projets, "projet") + "."));
    }

    @Alors("le relevé couvre du {moment} au {moment}")
    public void le_releve_couvre(LocalDateTime debut, LocalDateTime fin) throws IOException {
        assertThat(modeDEmploi()).anyMatch(ligne -> ligne.startsWith("Période : du " + MOMENT_DU_RELEVE.format(debut)
                + " au " + MOMENT_DU_RELEVE.format(fin) + "."));
    }

    @Alors("le mode d'emploi du relevé indique la période du {moment} au {moment}")
    public void mode_d_emploi_periode(LocalDateTime debut, LocalDateTime fin) throws IOException {
        le_releve_couvre(debut, fin);
    }

    @Alors("un avertissement sur le nombre de semaines est affiché à l'écran")
    public void avertissement_nombre_de_semaines() {
        assertThat(monde.ecran.lines()).anyMatch(ligne -> ligne.startsWith("Nombre de semaines illisible"));
    }

    @Alors("le mode d'emploi du relevé indique que le plus ancien prompt humain trouvé date du {moment}")
    public void plus_ancien_prompt(LocalDateTime quand) throws IOException {
        assertThat(modeDEmploi()).contains("Plus ancien prompt humain trouvé : " + MOMENT_DU_RELEVE.format(quand) + ".");
    }

    @Alors("son chemin est affiché à l'écran")
    public void son_chemin_est_affiche() {
        assertThat(monde.fichierAffiche().toAbsolutePath().normalize())
                .isEqualTo(monde.fichierAttendu.toAbsolutePath().normalize());
    }

    @Alors("le relevé présente les catégories suivantes, chacune avec la mention « aucun » :")
    public void categories_vides(List<String> categories) throws IOException {
        List<String> lignes = lignesDuReleve().stream().filter(ligne -> !ligne.isBlank()).toList();
        for (String categorie : categories.subList(1, categories.size())) {
            int titre = indexDuTitre(lignes, categorie);
            assertThat(titre).as("section « " + categorie + " »").isNotNegative();
            assertThat(lignes.get(titre + 1)).as("contenu de « " + categorie + " »").isEqualTo("aucun");
        }
    }

    @Alors("le relevé commence par le mode d'emploi")
    public void commence_par_le_mode_d_emploi() throws IOException {
        List<String> titres = lignesDuReleve().stream().filter(ligne -> ligne.startsWith("#")).toList();
        assertThat(titres.getFirst()).startsWith("# Relevé des recadrages");
        assertThat(titres.get(1)).isEqualTo("## Mode d'emploi");
    }

    @Alors("^l'écran indique (\\d+) relevés? supprimés?$")
    public void ecran_releves_supprimes(int nombre) {
        assertThat(monde.ecran.lines())
                .contains(nombre == 1 ? "1 ancien relevé supprimé" : nombre + " anciens relevés supprimés");
    }

    // ---- Actions de Claude et de l'utilisateur, aux formes observées (docs/session-format.md) ----

    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « ([^»]+) »$")
    public void claude_lance_la_commande(String nom, String commande) throws IOException {
        appelOutil(nom, "Bash", "command", commande);
    }

    @Étantdonné("^dans la session \"([^\"]*)\", Claude lance la commande « (.+) », qui se termine avec le code de "
            + "sortie (\\d+) et la sortie « (.+) »$")
    public void commande_en_echec(String nom, String commande, int code, String sortie) throws IOException {
        appelOutil(nom, "Bash", "command", commande);
        resultat(nom, true, "Exit code " + code + "\n" + sortie, null);
    }

    @Étantdonné("dans la session {string}, Claude modifie le fichier « {} »")
    public void claude_modifie_le_fichier(String nom, String fichier) throws IOException {
        appelOutil(nom, "Edit", "file_path", fichier);
    }

    @Étantdonné("l'outil répond l'erreur « {} »")
    public void l_outil_repond_l_erreur(String message) throws IOException {
        resultat(derniereSession, true, "<tool_use_error>" + message + "</tool_use_error>", null);
    }

    @Étantdonné("l'utilisateur arrête cette commande")
    public void l_utilisateur_arrete_cette_commande() throws IOException {
        texteUtilisateur(derniereSession, "[Request interrupted by user for tool use]");
    }

    @Étantdonné("l'utilisateur arrête cette commande depuis la liste des tâches de l'application")
    public void l_utilisateur_arrete_cette_commande_depuis_les_taches() throws IOException {
        // Forme observée (docs/session-format.md, session d'essai du 2026-12-10) : Exit code 137, puis une
        // notification de tâche killed portant l'identifiant de l'appel, sans [Request interrupted …].
        resultat(derniereSession, true, "Exit code 137\n[INFO] Building dev-journal", null);
        ObjectNode notification = JSON.createObjectNode().put("type", "queue-operation").put("operation", "enqueue")
                .put("sessionId", monde.idDe(derniereSession))
                .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(
                        suivant(derniereSession).atZone(monde.zone).toInstant()))
                .put("content", "<task-notification>\n<task-id>b1</task-id>\n<tool-use-id>"
                        + derniersAppels.get(derniereSession) + "</tool-use-id>\n<status>killed</status>\n"
                        + "<summary>stopped by the user or by the app connected to this session</summary>\n"
                        + "</task-notification>");
        monde.ajouter(derniereSession, notification);
    }

    @Étantdonné("l'utilisateur interrompt Claude pendant sa réponse")
    public void l_utilisateur_interrompt_la_reponse() throws IOException {
        texteUtilisateur(derniereSession, "[Request interrupted by user]");
    }

    @Étantdonné("le hook « {} » refuse cette commande avec le message « {} »")
    public void le_hook_refuse(String hook, String message) throws IOException {
        refusParHook(derniereSession, hook, message);
    }

    @Étantdonné("le hook « {} » refuse cette commande sans donner de raison")
    public void le_hook_refuse_sans_raison(String hook) throws IOException {
        refusParHook(derniereSession, hook, "");
    }

    @Étantdonné("l'utilisateur accorde ponctuellement cette commande")
    public void accord_ponctuel() throws IOException {
        ObjectNode decision = JSON.createObjectNode().put("decision", "accept").put("source", "user_temporary");
        resultat(derniereSession, false, "BUILD SUCCESS", decision);
    }

    // ---- Sessions ----

    @Étantdonné("une session {string} lancée depuis {string}, intitulée « {} »")
    public void session_intitulee(String nom, String repertoire, String titre) throws IOException {
        rapportHebdo.une_session_lancee_depuis(nom, repertoire);
        rapportHebdo.recoit_le_titre(nom, "donné par l'utilisateur", titre);
    }

    @Étantdonné("une session {string} reprise depuis la session {string}, dont elle recopie les entrées")
    public void session_reprise(String nom, String origine) throws IOException {
        // Même forme qu'une session dupliquée : les entrées recopiées gardent leur uuid (docs/session-format.md).
        rapportHebdo.une_session_issue_de(nom, "dupliquée", origine);
    }

    @Étantdonné("^(\\d+) sessions \"S1\" à \"S\\d+\" lancées depuis \"([^\"]*)\"$")
    public void sessions_numerotees(int nombre, String repertoire) throws IOException {
        for (int i = 1; i <= nombre; i++) {
            rapportHebdo.une_session_lancee_depuis("S" + i, repertoire);
        }
    }

    @Étantdonné("^la session \"([^\"]*)\" contient un prompt humain de (\\d[\\d ]*) caractères commençant par « (.+) » "
            + "le (.+ à \\d{2}:\\d{2})$")
    public void prompt_long(String nom, String longueur, String debut, String quand) throws IOException {
        int caracteres = Integer.parseInt(longueur.replace(" ", ""));
        StringBuilder texte = new StringBuilder(debut);
        while (texte.length() < caracteres) {
            texte.append(" suite");
        }
        promptLong = texte.substring(0, caracteres);
        contient_le_prompt_humain(nom, promptLong, LocalDateTime.parse(quand, MOMENT_FRANCAIS));
    }

    @Étantdonné("les prompts humains suivants, dans des sessions lancées depuis {string} :")
    public void prompts_humains_suivants(String repertoire, DataTable prompts) throws IOException {
        for (Map<String, String> ligne : prompts.asMaps()) {
            sessionAuBesoin(ligne.get("session"), repertoire);
            contient_le_prompt_humain(ligne.get("session"), ligne.get("prompt"),
                    LocalDateTime.parse(ligne.get("date"), MOMENT_FRANCAIS));
        }
    }

    @Étantdonné("les refus suivants par le hook « {} », chacun le {moment} :")
    public void refus_suivants(String hook, LocalDateTime quand, DataTable refus) throws IOException {
        for (Map<String, String> ligne : refus.asMaps()) {
            String nom = ligne.get("session");
            sessionAuBesoin(nom, ligne.get("lancée depuis"));
            contient_le_prompt_humain(nom, "prompt synthétique", quand);
            claude_lance_la_commande(nom, ligne.get("commande"));
            refusParHook(nom, hook, "refusé");
        }
    }

    @Étantdonné("^les erreurs d'outil de modification suivantes, dans des sessions lancées depuis \"([^\"]*)\", "
            + "le (\\S+ \\d{1,2} \\S+ \\d{4}) :$")
    public void erreurs_suivantes(String repertoire, String jour, DataTable erreurs) throws IOException {
        for (Map<String, String> ligne : erreurs.asMaps()) {
            String nom = ligne.get("session");
            promptDuJour(nom, repertoire, jour);
            for (int i = 0; i < Integer.parseInt(ligne.get("fois")); i++) {
                claude_modifie_le_fichier(nom, "src/A" + i + ".java");
                l_outil_repond_l_erreur(ligne.get("message"));
            }
        }
    }

    @Étantdonné("^les commandes en échec suivantes, dans des sessions lancées depuis \"([^\"]*)\", "
            + "le (\\S+ \\d{1,2} \\S+ \\d{4}) :$")
    public void commandes_en_echec_suivantes(String repertoire, String jour, DataTable commandes) throws IOException {
        for (Map<String, String> ligne : commandes.asMaps()) {
            String nom = ligne.get("session");
            promptDuJour(nom, repertoire, jour);
            commande_en_echec(nom, ligne.get("commande"), Integer.parseInt(ligne.get("code de sortie")), "échec");
        }
    }

    @Étantdonné("^les motifs suivants, le (\\S+ \\d{1,2} \\S+ \\d{4}), un motif touchant N sessions apparaissant une "
            + "fois dans chacune des sessions \"S1\" à \"SN\" :$")
    public void motifs_suivants(String jour, DataTable motifs) throws IOException {
        for (Map<String, String> ligne : motifs.asMaps()) {
            String motif = ligne.get("motif");
            for (int i = 1; i <= Integer.parseInt(ligne.get("sessions")); i++) {
                String nom = "S" + i;
                promptDuJour(nom, null, jour);
                switch (ligne.get("catégorie")) {
                    case "erreur d'outil" -> {
                        claude_modifie_le_fichier(nom, "src/A.java");
                        l_outil_repond_l_erreur(motif);
                    }
                    case "commande en échec" -> commande_en_echec(nom, motif + " --version", 1, "échec");
                    case "refus" -> {
                        claude_lance_la_commande(nom, "rm -rf docs");
                        refusParHook(nom, motif.substring("hook ".length()), "refusé");
                    }
                    default -> throw new IllegalArgumentException("catégorie " + ligne.get("catégorie"));
                }
            }
        }
    }

    // ---- Dépôt git ----

    @Étantdonné("le dépôt contient le commit « {} » du {moment}")
    public void commit(String message, LocalDateTime quand) throws IOException, InterruptedException {
        dernierCommit = commiter(quand, message);
    }

    @Étantdonné("le dépôt contient le commit « {} », co-écrit par Claude, du {moment}")
    public void commit_co_ecrit(String message, LocalDateTime quand) throws IOException, InterruptedException {
        dernierCommit = commiter(quand, message, "Co-Authored-By: Claude <noreply@anthropic.com>");
    }

    @Étantdonné("le dépôt contient le revert de ce commit, « {} », du {moment}")
    public void revert(String message, LocalDateTime quand) throws IOException, InterruptedException {
        assertThat(dernierCommit).as("commit annulé").isNotNull();
        commiter(quand, message, "This reverts commit " + dernierCommit + ".");
    }

    // ---- Vérifications du relevé (format : docs/tech/recadrages.md) ----

    @Alors("le relevé liste le recadrage « {} » de la session {string}")
    public void liste_le_recadrage(String texte, String nom) throws IOException {
        courante = occurrence("Recadrages par le texte", nom, ligne -> ligne.equals(PROMPT + texte));
    }

    @Alors("le relevé liste une seule fois le recadrage « {} », de la session {string}")
    public void liste_une_seule_fois(String texte, String nom) throws IOException {
        assertThat(section("Recadrages par le texte")).filteredOn(ligne -> ligne.equals(PROMPT + texte)).hasSize(1);
        liste_le_recadrage(texte, nom);
    }

    @Alors("ce recadrage indique les marqueurs « {} » et « {} »")
    public void indique_les_marqueurs(String premier, String second) {
        assertThat(marqueurs()).containsExactlyInAnyOrder(premier, second);
    }

    @Alors("ce recadrage indique le marqueur « {} »")
    public void indique_le_marqueur(String marqueur) {
        assertThat(marqueurs()).containsExactly(marqueur);
    }

    @Alors("ce recadrage cite la réponse « {} »")
    public void cite_la_reponse(String reponse) {
        assertThat(courante).contains("  > **Dernière réponse :** " + reponse);
    }

    @Alors("ce recadrage cite les outils appelés :")
    public void cite_les_outils(DataTable outils) {
        List<String> attendus = outils.asMaps().stream()
                .map(ligne -> (ligne.get("outil").equals("modification") ? "Edit" : "Bash") + " `" + ligne.get("cible") + "`")
                .toList();
        assertThat(courante).contains("  > **Outils depuis le prompt précédent (" + attendus.size() + ") :** "
                + String.join(" ; ", attendus));
    }

    @Alors("ce recadrage indique le projet {string}, l'identifiant et le titre « {} » de la session {string}, "
            + "le {moment}, le chemin du fichier de la session {string} et le numéro de ligne du prompt")
    public void situation_du_recadrage(String projet, String titre, String nom, LocalDateTime quand, String autre)
            throws IOException {
        String prompt = courante.stream().filter(ligne -> ligne.startsWith(PROMPT)).findFirst().orElseThrow()
                .substring(PROMPT.length());
        Path fichier = monde.fichiersSessions.get(autre);
        List<String> lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        String contenu = "\"content\":" + JSON.writeValueAsString(prompt);
        int numero = 0;
        for (int i = 0; i < lignes.size(); i++) {
            if (lignes.get(i).contains(contenu)) {
                numero = i + 1;
            }
        }
        assertThat(courante.getFirst()).startsWith("- " + MOMENT_DU_RELEVE.format(quand) + " · " + projet + " · "
                + titre + " (`" + monde.idDe(nom) + "`) · `" + fichier + "`, ligne " + numero + " · ");
    }

    @Alors("^l'extrait de ce recadrage contient les (\\d[\\d ]*) premiers caractères du prompt$")
    public void premiers_caracteres(String nombre) throws IOException {
        String debut = promptLong.substring(0, Integer.parseInt(nombre.replace(" ", "")));
        assertThat(section("Recadrages par le texte")).anyMatch(ligne -> ligne.startsWith(PROMPT + debut + " … "));
    }

    @Alors("^il signale que le prompt est tronqué, sur (\\d[\\d ]*) caractères$")
    public void prompt_tronque(String longueur) throws IOException {
        assertThat(section("Recadrages par le texte")).anyMatch(ligne -> ligne.startsWith(PROMPT)
                && ligne.endsWith(" … (tronqué, sur " + longueur + " caractères)"));
    }

    @Alors("l'extrait de ce recadrage montre « {} »")
    public void extrait_du_recadrage(String texte) throws IOException {
        assertThat(section("Recadrages par le texte")).contains(PROMPT + texte);
    }

    @Alors("l'extrait de cette commande en échec montre « {} »")
    public void extrait_de_la_commande(String texte) throws IOException {
        assertThat(section("Commandes en échec")).anyMatch(ligne -> ligne.startsWith("- ")
                && ligne.endsWith(" · « " + texte + " »"));
    }

    @Alors("^le relevé ne liste aucun(?:e)? (recadrage par le texte|erreur d'outil|commande en échec|refus"
            + "|instruction répétée|revert)$")
    public void ne_liste_aucun(String categorie) throws IOException {
        String titre = switch (categorie) {
            case "recadrage par le texte" -> "Recadrages par le texte";
            case "erreur d'outil" -> "Erreurs d'outils";
            case "commande en échec" -> "Commandes en échec";
            case "refus" -> "Refus";
            case "instruction répétée" -> "Instructions répétées";
            default -> "Reverts";
        };
        assertThat(section(titre)).containsExactly("aucun");
    }

    @Alors("le relevé ne liste pas « {} » parmi les recadrages par le texte")
    public void ne_liste_pas_parmi_les_recadrages(String texte) throws IOException {
        assertThat(section("Recadrages par le texte")).noneMatch(ligne -> ligne.contains(texte));
    }

    @Alors("le relevé liste une interruption de la session {string} pendant la commande « {} »")
    public void interruption_pendant_la_commande(String nom, String commande) throws IOException {
        courante = occurrence("Interruptions", nom, ligne -> ligne.endsWith(" · pendant Bash `" + commande + "`"));
    }

    @Alors("le relevé liste une interruption de la session {string} pendant « réponse en cours »")
    public void interruption_pendant_la_reponse(String nom) throws IOException {
        courante = occurrence("Interruptions", nom, ligne -> ligne.endsWith(" · pendant « réponse en cours »"));
    }

    @Alors("le prompt « {} » est rattaché à cette interruption")
    public void prompt_rattache(String texte) {
        assertThat(courante).contains("  > **Prompt rattaché :** " + texte);
    }

    @Alors("aucun prompt n'est rattaché à cette interruption")
    public void aucun_prompt_rattache() {
        assertThat(courante).contains("  > **Prompt rattaché :** aucun");
    }

    @Alors("le relevé liste un refus d'origine « hook » par le hook « {} », sur la commande « {} », "
            + "avec le message « {} »")
    public void refus_par_hook(String hook, String commande, String message) throws IOException {
        assertThat(section("Refus")).anyMatch(ligne -> ligne.startsWith("- ")
                && ligne.endsWith(" · Bash `" + commande + "` · hook " + hook + " · « " + message + " »"));
    }

    @Alors("le relevé liste un refus par le hook « {} », sur la commande « {} », avec la raison « inconnue »")
    public void refus_sans_raison(String hook, String commande) throws IOException {
        assertThat(section("Refus")).anyMatch(ligne -> ligne.startsWith("- ")
                && ligne.endsWith(" · Bash `" + commande + "` · hook " + hook + " · raison « inconnue »"));
    }

    @Alors("le relevé liste une erreur d'outil de modification sur le fichier « {} », avec le message « {} »")
    public void erreur_de_modification(String fichier, String message) throws IOException {
        assertThat(section("Erreurs d'outils")).anyMatch(ligne -> ligne.startsWith("- ")
                && ligne.endsWith(" · Edit `" + fichier + "` · « " + message + " »"));
    }

    @Alors("le relevé liste une instruction répétée sur {int} sessions, avec les prompts :")
    public void instruction_repetee(int sessions, DataTable prompts) throws IOException {
        List<List<String>> blocs = motifs("Instructions répétées").stream()
                .filter(bloc -> bloc.getFirst().contains(", " + compte(sessions, "session") + ", ")).toList();
        assertThat(blocs).as("instruction répétée sur " + sessions + " sessions").hasSize(1);
        List<String> occurrences = blocs.getFirst().stream().filter(ligne -> ligne.startsWith("- ")).toList();
        assertThat(occurrences).hasSize(prompts.asMaps().size());
        for (Map<String, String> ligne : prompts.asMaps()) {
            assertThat(occurrences).anyMatch(occurrence -> occurrence.contains("(`" + monde.idDe(ligne.get("session"))
                    + "`)") && occurrence.endsWith(" · « " + ligne.get("prompt") + " »"));
        }
    }

    @Alors("le prompt de la session {string} ne fait partie d'aucune instruction répétée")
    public void hors_instruction_repetee(String nom) throws IOException {
        assertThat(section("Instructions répétées")).noneMatch(ligne -> ligne.contains("(`" + monde.idDe(nom) + "`)"));
    }

    @Alors("le relevé liste un revert du projet {string}, qui annule le commit « {} »")
    public void revert_du_projet(String projet, String message) throws IOException {
        courante = section("Reverts").stream().filter(ligne -> ligne.startsWith("- ")
                && ligne.contains(" · " + projet + " · ") && ligne.contains(" « " + message + " »")).toList();
        assertThat(courante).as("revert annulant « " + message + " »").hasSize(1);
    }

    @Alors("ce revert est signalé comme annulant un travail co-écrit par Claude")
    public void revert_co_ecrit() {
        assertThat(courante.getFirst()).contains(", co-écrit par Claude");
    }

    @Alors("le relevé liste un seul motif de refus « {} »")
    public void un_seul_motif_de_refus(String motif) throws IOException {
        List<String> titres = motifs("Refus").stream().map(List::getFirst)
                .filter(titre -> titre.startsWith("### " + motif + " — ")).toList();
        assertThat(titres).hasSize(1);
        courante = titres;
    }

    @Alors("^ce motif compte (\\d+) occurrences? et (\\d+) sessions?, sur « plusieurs projets » : "
            + "\"([^\"]*)\" et \"([^\"]*)\"$")
    public void ce_motif_compte(int occurrences, int sessions, String premier, String second) {
        assertThat(courante.getFirst()).contains(" — " + compte(occurrences, "occurrence") + ", "
                + compte(sessions, "session") + ", ").endsWith(", plusieurs projets (" + premier + ", " + second + ")");
    }

    @Alors("le relevé liste un seul motif d'erreur d'outil « {} », avec {int} occurrences")
    public void un_seul_motif_d_erreur(String message, int occurrences) throws IOException {
        List<String> titres = motifs("Erreurs d'outils").stream().map(List::getFirst)
                .filter(titre -> titre.contains(" · " + message + " — ")).toList();
        assertThat(titres).hasSize(1);
        assertThat(titres.getFirst()).contains(" — " + compte(occurrences, "occurrence") + ", ");
    }

    @Alors("parmi les erreurs d'outils, le motif « {} » est listé avant le motif « {} »")
    public void liste_avant(String premier, String second) throws IOException {
        List<String> titres = motifs("Erreurs d'outils").stream().map(List::getFirst).toList();
        int avant = indexDuMotif(titres, premier);
        int apres = indexDuMotif(titres, second);
        assertThat(avant).isNotNegative().isLessThan(apres);
    }

    @Alors("^le relevé liste un (?:seul )?motif de commande en échec « (.+) », avec (\\d+) occurrences? "
            + "et (\\d+) sessions?$")
    public void motif_de_commande(String programme, int occurrences, int sessions) throws IOException {
        List<String> titres = motifs("Commandes en échec").stream().map(List::getFirst)
                .filter(titre -> titre.startsWith("### " + programme + " — ")).toList();
        assertThat(titres).hasSize(1);
        assertThat(titres.getFirst()).contains(" — " + compte(occurrences, "occurrence") + ", "
                + compte(sessions, "session") + ", ");
    }

    @Alors("la commande en échec de la session {string} est rattachée au programme « {} »")
    public void rattachee_au_programme(String nom, String programme) throws IOException {
        assertThat(motifs("Commandes en échec"))
                .filteredOn(bloc -> bloc.getFirst().startsWith("### " + programme + " — "))
                .singleElement().satisfies(bloc -> assertThat(bloc)
                        .anyMatch(ligne -> ligne.contains("(`" + monde.idDe(nom) + "`)")));
    }

    @Alors("la synthèse du relevé donne le tableau suivant :")
    public void tableau_de_synthese(DataTable tableau) throws IOException {
        List<String> lignes = section("Synthèse").stream().map(ligne -> ligne.toLowerCase(Locale.FRENCH)).toList();
        for (Map<String, String> ligne : tableau.asMaps()) {
            assertThat(lignes).contains(("| " + ligne.get("catégorie") + " | " + ligne.get("motifs") + " | "
                    + ligne.get("occurrences") + " | " + ligne.get("sessions") + " | " + ligne.get("projets") + " |")
                    .toLowerCase(Locale.FRENCH));
        }
    }

    @Alors("la synthèse liste, dans cet ordre, les 10 motifs qui touchent le plus de sessions :")
    public void dix_motifs(DataTable motifs) throws IOException {
        List<String> liste = section("Synthèse").stream().filter(ligne -> ligne.matches("\\d+\\. .*")).toList();
        List<Map<String, String>> attendus = motifs.asMaps();
        assertThat(liste).hasSize(attendus.size());
        for (int i = 0; i < attendus.size(); i++) {
            assertThat(liste.get(i)).startsWith((i + 1) + ". ").contains(" · " + attendus.get(i).get("motif") + " — "
                    + compte(Integer.parseInt(attendus.get(i).get("sessions")), "session") + ", ");
        }
    }

    @Alors("le mode d'emploi du relevé signale {int} lignes ignorées")
    public void lignes_ignorees(int nombre) throws IOException {
        assertThat(modeDEmploi()).anyMatch(ligne -> ligne.startsWith("Lecture : " + nombre + " lignes ignorées"));
    }

    @Alors("^le mode d'emploi du relevé indique (\\d+) masquages?$")
    public void masquages(int nombre) throws IOException {
        assertThat(modeDEmploi()).contains("Masquage : " + nombre + (nombre > 1 ? " secrets masqués." : " secret masqué."));
    }

    // ---- Outils des étapes ----

    private void appelOutil(String nom, String outil, String champ, String cible) throws IOException {
        LocalDateTime quand = suivant(nom);
        ObjectNode appel = JSON.createObjectNode().put("type", "assistant").put("sessionId", monde.idDe(nom))
                .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(quand.atZone(monde.zone).toInstant()));
        ObjectNode message = appel.putObject("message").put("role", "assistant").put("model", "claude-opus-5-5");
        String id = "toolu_" + (++appels);
        message.putArray("content").addObject().put("type", "tool_use").put("id", id).put("name", outil)
                .putObject("input").put(champ, cible);
        monde.ajouter(nom, appel);
        derniersAppels.put(nom, id);
        derniereSession = nom;
    }

    private void resultat(String nom, boolean erreur, String texte, ObjectNode decision) throws IOException {
        ObjectNode entree = monde.entreeUser(nom, suivant(nom));
        if (decision != null) {
            entree.set("permissionDecision", decision);
        }
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "tool_result")
                .put("tool_use_id", derniersAppels.get(nom)).put("is_error", erreur).put("content", texte);
        monde.ajouter(nom, entree);
    }

    private void refusParHook(String nom, String hook, String message) throws IOException {
        ObjectNode decision = JSON.createObjectNode().put("decision", "reject").put("source", "hook")
                .put("reasonType", "hook");
        ObjectNode entree = monde.entreeUser(nom, suivant(nom)).put("toolDenialKind", "permission-rule");
        entree.set("permissionDecision", decision);
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "tool_result")
                .put("tool_use_id", derniersAppels.get(nom)).put("is_error", true)
                .put("content", "PreToolUse:Bash hook error: [node \"D:/hooks/" + hook + ".js\"]: " + message);
        monde.ajouter(nom, entree);
    }

    private void texteUtilisateur(String nom, String texte) throws IOException {
        ObjectNode entree = monde.entreeUser(nom, suivant(nom));
        entree.putObject("message").put("role", "user").putArray("content").addObject().put("type", "text")
                .put("text", texte);
        monde.ajouter(nom, entree);
    }

    private void sessionAuBesoin(String nom, String repertoire) throws IOException {
        if (!monde.fichiersSessions.containsKey(nom)) {
            rapportHebdo.une_session_lancee_depuis(nom, repertoire);
        }
    }

    /** Session créée au besoin, avec un prompt humain à 09:00 le jour dit, une seule fois. */
    private void promptDuJour(String nom, String repertoire, String jour) throws IOException {
        if (repertoire != null) {
            sessionAuBesoin(nom, repertoire);
        }
        if (!derniersMoments.containsKey(nom)) {
            contient_le_prompt_humain(nom, "prompt synthétique",
                    LocalDate.parse(jour, JOUR_FRANCAIS).atTime(9, 0));
        }
    }

    /** Commit vide dans le dépôt du scénario, aux deux dates {@code quand} ; rend son hash complet. */
    private String commiter(LocalDateTime quand, String sujet, String... paragraphes)
            throws IOException, InterruptedException {
        Path depot;
        try (Stream<Path> chemins = Files.walk(monde.racine.resolve("disques"))) {
            depot = chemins.filter(chemin -> chemin.getFileName().toString().equals(".git")).findFirst()
                    .orElseThrow().getParent();
        }
        List<String> commande = new ArrayList<>(List.of("git", "-C", depot.toString(),
                "-c", "user.name=Testeur", "-c", "user.email=testeur@example.invalid", "-c", "commit.gpgsign=false",
                "commit", "--quiet", "--allow-empty", "-F", "-"));
        // Message par l'entrée standard : sous Windows, des guillemets dans un argument arrivent mal à git.
        String message = String.join("\n\n", Stream.concat(Stream.of(sujet), Stream.of(paragraphes)).toList());
        String date = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(quand.atZone(monde.zone));
        ProcessBuilder constructeur = new ProcessBuilder(commande).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD);
        constructeur.environment().putAll(Map.of("GIT_AUTHOR_DATE", date, "GIT_COMMITTER_DATE", date));
        Process commit = constructeur.start();
        try (var entree = commit.getOutputStream()) {
            entree.write(message.getBytes(StandardCharsets.UTF_8));
        }
        assertThat(commit.waitFor()).as("git commit " + sujet).isZero();
        Process hash = new ProcessBuilder("git", "-C", depot.toString(), "rev-parse", "HEAD").start();
        String resultat = new String(hash.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        assertThat(hash.waitFor()).as("git rev-parse").isZero();
        return resultat;
    }

    /** Lignes non vides d'une section {@code ## titre}, jusqu'à la suivante. */
    private List<String> section(String titre) throws IOException {
        List<String> lignes = lignesDuReleve();
        int debut = lignes.indexOf("## " + titre);
        assertThat(debut).as("section " + titre).isNotNegative();
        return lignes.subList(debut + 1, lignes.size()).stream().takeWhile(ligne -> !ligne.startsWith("## "))
                .filter(ligne -> !ligne.isBlank()).toList();
    }

    /** Les motifs d'une section : chacun son titre {@code ### …} puis ses lignes. */
    private List<List<String>> motifs(String titre) throws IOException {
        List<List<String>> blocs = new ArrayList<>();
        for (String ligne : section(titre)) {
            if (ligne.startsWith("### ")) {
                blocs.add(new ArrayList<>());
            }
            if (!blocs.isEmpty()) {
                blocs.getLast().add(ligne);
            }
        }
        return blocs;
    }

    /** Une occurrence de la session dans la section : sa ligne et ses citations, dont l'une vérifie le critère. */
    private List<String> occurrence(String titre, String nom, Predicate<String> critere)
            throws IOException {
        List<String> lignes = section(titre);
        for (int i = 0; i < lignes.size(); i++) {
            if (lignes.get(i).startsWith("- ") && lignes.get(i).contains("(`" + monde.idDe(nom) + "`)")) {
                List<String> occurrence = new ArrayList<>(List.of(lignes.get(i)));
                for (int j = i + 1; j < lignes.size() && lignes.get(j).startsWith("  > "); j++) {
                    occurrence.add(lignes.get(j));
                }
                if (occurrence.stream().anyMatch(critere)) {
                    return occurrence;
                }
            }
        }
        throw new AssertionError("aucune occurrence de la session " + nom + " dans « " + titre + " » :\n"
                + String.join("\n", lignes));
    }

    private List<String> marqueurs() {
        String ligne = courante.getFirst();
        return List.of(ligne.substring(ligne.lastIndexOf(" · marqueurs : ") + " · marqueurs : ".length()).split(", "));
    }

    private static int indexDuMotif(List<String> titres, String motif) {
        for (int i = 0; i < titres.size(); i++) {
            if (titres.get(i).contains(" · " + motif + " — ")) {
                return i;
            }
        }
        return -1;
    }

    private void lancerReleve(String... options) {
        String[] arguments = new String[options.length + 1];
        arguments[0] = "recadrages";
        System.arraycopy(options, 0, arguments, 1, options.length);
        monde.lancer(arguments);
        releve = monde.fichierAffiche();
    }

    private LocalDateTime suivant(String nom) {
        LocalDateTime precedent = derniersMoments.get(nom);
        assertThat(precedent).as("étape précédente de la session " + nom).isNotNull();
        LocalDateTime quand = precedent.plusSeconds(1);
        derniersMoments.put(nom, quand);
        return quand;
    }

    private List<String> lignesDuReleve() throws IOException {
        assertThat(releve).as("relevé produit").isNotNull();
        return Files.readAllLines(releve, StandardCharsets.UTF_8);
    }

    /** Lignes de la section « Mode d'emploi », jusqu'à la suivante. */
    private List<String> modeDEmploi() throws IOException {
        List<String> lignes = lignesDuReleve();
        int debut = lignes.indexOf("## Mode d'emploi");
        assertThat(debut).as("section Mode d'emploi").isNotNegative();
        return lignes.subList(debut + 1, lignes.size()).stream().takeWhile(ligne -> !ligne.startsWith("## ")).toList();
    }

    private static int indexDuTitre(List<String> lignes, String categorie) {
        for (int i = 0; i < lignes.size(); i++) {
            if (lignes.get(i).toLowerCase(Locale.FRENCH).equals("## " + categorie.toLowerCase(Locale.FRENCH))) {
                return i;
            }
        }
        return -1;
    }

    private static String compte(int nombre, String nom) {
        return nombre + " " + nom + (nombre > 1 ? "s" : "");
    }
}
