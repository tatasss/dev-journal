package dev.journal.bout_a_bout;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.cucumber.java.ParameterType;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;
import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Étapes des scénarios rapportHebdo. Prépare, lance la vraie CLI, vérifie (D-0011).
 * Les chemins Windows des scénarios sont transposés sous un dossier temporaire.
 */
public class EtapesRapportHebdo {

    private static final DateTimeFormatter MOMENT =
            DateTimeFormatter.ofPattern("EEEE d MMMM uuuu 'à' HH:mm[:ss]", Locale.FRENCH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.FRENCH);
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("EEEE d MMMM uuuu", Locale.FRENCH);

    private static final ObjectMapper JSON = new ObjectMapper();

    private final Map<String, Path> rapportsParProjet = new HashMap<>();
    private final Map<LocalDate, Path> rapportsParSemaine = new HashMap<>();
    /** Dépôt git créé par le scénario, où les étapes suivantes ajoutent leurs commits. */
    private Path depotGit;
    /** Dernier fichier placé dans le dossier central par le scénario (« ce fichier »). */
    private Path dernierFichierCentral;

    private final Monde monde;

    public EtapesRapportHebdo(Monde monde) {
        this.monde = monde;
    }

    @ParameterType("(?:lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche) \\d{1,2} \\S+ \\d{4} à \\d{2}:\\d{2}(?::\\d{2})?")
    public LocalDateTime moment(String texte) {
        return LocalDateTime.parse(texte, MOMENT);
    }

    @ParameterType("\\d{1,2} \\S+ \\d{4}")
    public LocalDate date(String texte) {
        return LocalDate.parse(texte, DATE);
    }

    @Étantdonné("l'heure locale de la machine est celle de Paris")
    public void heure_locale_de_paris() {
        monde.zone = ZoneId.of("Europe/Paris");
    }

    @Étantdonné("la semaine se termine chaque dimanche à 11:00")
    public void semaine_terminee_le_dimanche_a_11h() throws IOException {
        Files.createDirectories(monde.dossierCentral());
        Files.write(monde.dossierCentral().resolve("config.properties"),
                List.of("semaine.reset.jour=dimanche", "semaine.reset.heure=11:00"), StandardCharsets.UTF_8);
    }

    @Étantdonné("nous sommes le {moment}")
    public void nous_sommes_le(LocalDateTime maintenant) {
        monde.horloge = Clock.fixed(maintenant.atZone(monde.zone).toInstant(), monde.zone);
    }

    @Étantdonné("une session {string} lancée depuis {string}")
    public void une_session_lancee_depuis(String nom, String repertoire) throws IOException {
        Path cwd = Files.createDirectories(monde.transposer(repertoire)); // une session est lancée depuis un dossier existant
        Path dossier = Files.createDirectories(monde.dossierSessions().resolve(Monde.encoder(cwd)));
        Path fichier = dossier.resolve(UUID.nameUUIDFromBytes(nom.getBytes(StandardCharsets.UTF_8)) + ".jsonl");
        monde.fichiersSessions.put(nom, fichier);
        monde.repertoiresLancement.put(nom, repertoire);
        // Forme observée (docs/tech/rapportHebdo.md) : entrées techniques sans cwd, puis un attachment qui le porte.
        monde.ajouter(nom, JSON.createObjectNode().put("type", "queue-operation"));
        monde.ajouter(nom, monde.entreeAvecCwd(nom, "attachment", cwd));
    }

    @Étantdonné("^une session \"([^\"]*)\" (dupliquée|vidée) depuis la session \"([^\"]*)\", dont elle reprend les entrées$")
    public void une_session_issue_de(String nom, String comment, String origine) throws IOException {
        List<String> lignesOrigine = Files.readAllLines(monde.fichiersSessions.get(origine), StandardCharsets.UTF_8);
        une_session_lancee_depuis(nom, monde.repertoiresLancement.get(origine));
        // Forme observée (docs/session-format.md, « Sessions liées et entrées recopiées ») : une entrée derived-from
        // désigne la session d'origine ; les entrées reprises gardent leur uuid et leur timestamp.
        ObjectNode derivee = JSON.createObjectNode().put("type", "derived-from").put("sessionId", monde.idDe(nom));
        derivee.putArray("sessions").addObject().put("id", monde.idDe(origine))
                .put("via", comment.equals("dupliquée") ? "fork" : "clear");
        monde.ajouter(nom, derivee);
        for (String ligne : lignesOrigine) {
            JsonNode entree = JSON.readTree(ligne);
            if (entree.has("uuid") && entree.has("timestamp")) {
                monde.ajouterLigne(nom, ligne);
            }
        }
    }

    @Étantdonné("la session {string} n'est plus disponible")
    public void session_plus_disponible(String nom) throws IOException {
        // Purgée par Claude Code : son fichier n'existe plus.
        Files.delete(monde.fichiersSessions.get(nom));
    }

    @Étantdonné("la session {string} travaille ensuite dans {string}")
    public void la_session_travaille_ensuite_dans(String nom, String repertoire) throws IOException {
        monde.ajouter(nom, monde.entreeAvecCwd(nom, "attachment", monde.transposer(repertoire)));
    }

    @Étantdonné("la session {string} contient une entrée d'un type jamais vu")
    public void contient_une_entree_d_un_type_jamais_vu(String nom) throws IOException {
        ObjectNode inconnue = JSON.createObjectNode().put("type", "type-jamais-vu").put("champJamaisVu", 42);
        inconnue.putObject("objetJamaisVu").put("x", "y");
        monde.ajouter(nom, inconnue);
    }

    @Étantdonné("la session {string} contient {int} lignes illisibles")
    public void contient_des_lignes_illisibles(String nom, int nombre) throws IOException {
        for (int i = 1; i <= nombre; i++) {
            monde.ajouterLigne(nom, "{\"type\":\"user\",\"message\":{\"role\":\"user\",\"content\":\"coupée " + i);
        }
    }

    @Étantdonné("la session {string} contient un prompt humain le {moment}")
    public void contient_un_prompt_humain(String nom, LocalDateTime quand) throws IOException {
        monde.ajouter(nom, monde.promptHumain(nom, quand));
    }

    @Étantdonné("^la session \"([^\"]*)\" contient (\\d+) prompts? humains? le (\\S+ \\d{1,2} \\S+ \\d{4}) "
            + "entre (\\d{2}:\\d{2}) et (\\d{2}:\\d{2})$")
    public void contient_des_prompts_humains_entre(String nom, int nombre, String jour, String debut, String fin)
            throws IOException {
        for (LocalDateTime quand : repartis(nombre, jour, debut, fin)) {
            monde.ajouter(nom, monde.promptHumain(nom, quand));
        }
    }

    @Étantdonné("^la session \"([^\"]*)\" contient (\\d+) résultats d'outils le (\\S+ \\d{1,2} \\S+ \\d{4}) "
            + "entre (\\d{2}:\\d{2}) et (\\d{2}:\\d{2})$")
    public void contient_des_resultats_d_outils_entre(String nom, int nombre, String jour, String debut, String fin)
            throws IOException {
        for (LocalDateTime quand : repartis(nombre, jour, debut, fin)) {
            ObjectNode resultat = monde.entreeUser(nom, quand);
            resultat.putObject("message").put("role", "user").putArray("content")
                    .addObject().put("type", "tool_result").put("tool_use_id", "toolu_synthetique").put("content", "ok");
            monde.ajouter(nom, resultat);
        }
    }

    @Étantdonné("^la session \"([^\"]*)\" contient un appel au modèle le (.+ à \\d{2}:\\d{2}) "
            + "avec (\\d{1,3}(?: \\d{3})*) tokens en sortie$")
    public void contient_un_appel_au_modele(String nom, String quand, String sortie) throws IOException {
        contient_un_appel_en_morceaux(nom, quand, 1, sortie);
    }

    @Étantdonné("^la session \"([^\"]*)\" contient un appel au modèle le (.+ à \\d{2}:\\d{2}), "
            + "enregistré en (\\d+) morceaux annonçant chacun (\\d{1,3}(?: \\d{3})*) tokens en sortie$")
    public void contient_un_appel_en_morceaux(String nom, String quand, int morceaux, String sortie)
            throws IOException {
        // Forme observée (docs/session-format.md) : un morceau par bloc de contenu, même requestId, même usage.
        String requestId = "req_" + UUID.nameUUIDFromBytes((nom + quand).getBytes(StandardCharsets.UTF_8));
        LocalDateTime moment = moment(quand);
        for (int i = 0; i < morceaux; i++) {
            ObjectNode morceau = JSON.createObjectNode().put("type", "assistant")
                    .put("sessionId", monde.fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", ""))
                    .put("requestId", requestId)
                    .put("timestamp", DateTimeFormatter.ISO_INSTANT.format(moment.atZone(monde.zone).toInstant()));
            ObjectNode message = morceau.putObject("message").put("role", "assistant").put("model", "claude-opus-5-5");
            message.putArray("content").addObject().put("type", "text").put("text", "réponse synthétique");
            message.putObject("usage").put("input_tokens", 0).put("output_tokens", Long.parseLong(sortie.replace(" ", "")))
                    .put("cache_read_input_tokens", 0).put("cache_creation_input_tokens", 0);
            monde.ajouter(nom, morceau);
        }
    }

    @Étantdonné("^la session \"([^\"]*)\" enregistre successivement les coûts (.+)$")
    public void enregistre_successivement_les_couts(String nom, String couts) throws IOException {
        Matcher montant = Pattern.compile("(\\d+,\\d{2}) \\$").matcher(couts);
        while (montant.find()) {
            monde.ajouter(nom, etatDeCout(nom, montant.group(1)));
        }
    }

    @Étantdonné("les sessions suivantes lancées depuis {string}, chacune avec un prompt humain le {moment} :")
    public void les_sessions_suivantes(String repertoire, LocalDateTime quand, List<Map<String, String>> lignes)
            throws IOException {
        for (Map<String, String> ligne : lignes) {
            String nom = ligne.get("session");
            une_session_lancee_depuis(nom, repertoire);
            contient_un_prompt_humain(nom, quand);
            String cout = ligne.get("coût enregistré");
            if (!cout.equals("aucun")) {
                enregistre_successivement_les_couts(nom, cout);
            }
        }
    }

    @Étantdonné("^la session \"([^\"]*)\" reçoit (?:ensuite )?le titre (généré|donné par l'utilisateur) « (.+) »$")
    public void recoit_le_titre(String nom, String origine, String titre) throws IOException {
        // Forme observée (docs/session-format.md) : ai-title / custom-title, sans horodatage.
        boolean genere = origine.equals("généré");
        String id = monde.fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
        monde.ajouter(nom, JSON.createObjectNode().put("type", genere ? "ai-title" : "custom-title")
                .put(genere ? "aiTitle" : "customTitle", titre).put("sessionId", id));
    }

    @Étantdonné("la session {string} reçoit le titre donné par l'utilisateur :")
    public void recoit_le_titre_sur_plusieurs_lignes(String nom, String titre) throws IOException {
        recoit_le_titre(nom, "donné par l'utilisateur", titre);
    }

    @Étantdonné("la session {string} contient les prompts humains suivants :")
    public void contient_les_prompts_humains_suivants(String nom, List<Map<String, String>> lignes) throws IOException {
        for (Map<String, String> ligne : lignes) {
            LocalDateTime quand = LocalDateTime.parse(ligne.get("quand").strip(), MOMENT);
            int nombre = Integer.parseInt(ligne.get("nombre").strip());
            for (int i = 0; i < nombre; i++) {
                monde.ajouter(nom, monde.promptHumain(nom, quand.plusSeconds(i)));
            }
        }
    }

    @Étantdonné("la session {string} ne contient aucun prompt humain")
    public void ne_contient_aucun_prompt_humain(String nom) {
        assertThat(monde.fichiersSessions).as("session " + nom + " déclarée").containsKey(nom);
    }

    @Étantdonné("{string} est la racine d'un dépôt git")
    public void racine_d_un_depot_git(String repertoire) throws IOException, InterruptedException {
        Path depot = Files.createDirectories(monde.transposer(repertoire));
        assertThat(git(depot, "init", "--quiet")).as("git init").isZero();
        depotGit = depot;
    }

    @Étantdonné("{string} est un worktree de ce dépôt")
    public void worktree_de_ce_depot(String repertoire) throws IOException, InterruptedException {
        // git worktree add demande un premier commit, antérieur à la semaine ; le dossier du worktree ne doit pas exister.
        commiterGit(LocalDateTime.of(2026, 11, 2, 10, 0), "commit", "--quiet", "--allow-empty", "-m", "Premier commit");
        Path worktree = monde.transposer(repertoire);
        assertThat(git(depotGit, "worktree", "add", "--quiet", "-b", "essai", worktree.toString()))
                .as("git worktree add").isZero();
    }

    @Étantdonné("{string} n'est pas un dépôt git")
    public void n_est_pas_un_depot_git(String repertoire) throws IOException, InterruptedException {
        dans_aucun_depot_git(repertoire);
    }

    @Étantdonné("^le dépôt contient le commit « (.+) » du (.+ à \\d{2}:\\d{2}), présent sur les branches "
            + "\"([^\"]*)\" et \"([^\"]*)\"$")
    public void commit_sur_deux_branches(String message, String quand, String branche, String autre)
            throws IOException, InterruptedException {
        commiterGit(moment(quand), "checkout", "--quiet", "-b", branche);
        commiterGit(moment(quand), "commit", "--quiet", "--allow-empty", "-m", message);
        commiterGit(moment(quand), "branch", autre);
    }

    @Étantdonné("la branche active est {string}, qui ne contient pas ce commit")
    public void branche_active_sans_ce_commit(String branche) throws IOException, InterruptedException {
        // Branche sans ancêtre commun, avec son propre commit, antérieur à la semaine.
        LocalDateTime avant = LocalDateTime.of(2026, 11, 2, 10, 0);
        commiterGit(avant, "checkout", "--quiet", "--orphan", branche);
        commiterGit(avant, "commit", "--quiet", "--allow-empty", "-m", "Début de " + branche);
    }

    @Étantdonné("^le dépôt contient le commit de merge « (.+) » du (.+ à \\d{2}:\\d{2})$")
    public void commit_de_merge(String message, String quand) throws IOException, InterruptedException {
        LocalDateTime avant = LocalDateTime.of(2026, 11, 2, 10, 0);
        commiterGit(avant, "checkout", "--quiet", "-b", "main");
        commiterGit(avant, "commit", "--quiet", "--allow-empty", "-m", "Premier commit");
        commiterGit(avant, "checkout", "--quiet", "-b", "docs/ojalgo-presolve-corrige");
        commiterGit(avant, "commit", "--quiet", "--allow-empty", "-m", "Corrige la doc");
        commiterGit(avant, "checkout", "--quiet", "main");
        commiterGit(moment(quand), "merge", "--quiet", "--no-ff", "-m", message, "docs/ojalgo-presolve-corrige");
    }

    @Étantdonné("{string} n'est dans aucun dépôt git")
    public void dans_aucun_depot_git(String repertoire) throws IOException, InterruptedException {
        Path dossier = Files.createDirectories(monde.transposer(repertoire));
        assertThat(git(dossier, "rev-parse", "--show-toplevel")).as("git rev-parse dans " + dossier).isNotZero();
    }

    @Étantdonné("la session {string} a un sous-agent {string} actif le {moment}")
    public void un_sous_agent_actif(String nom, String sousAgent, LocalDateTime quand) throws IOException {
        Path session = monde.fichiersSessions.get(nom);
        String id = session.getFileName().toString().replace(".jsonl", "");
        // Forme observée (docs/session-format.md) : <sessionId>/subagents/agent-*.jsonl, à côté de la session.
        Path dossier = Files.createDirectories(session.resolveSibling(id).resolve("subagents"));
        Path fichier = dossier.resolve("agent-" + UUID.nameUUIDFromBytes(sousAgent.getBytes(StandardCharsets.UTF_8))
                + ".jsonl");
        monde.fichiersSessions.put(sousAgent, fichier);
        // Pire cas : le sous-agent porte un cwd du projet et une entrée d'origine humaine dans la semaine.
        monde.ajouter(sousAgent, monde.entreeAvecCwd(sousAgent, "attachment", monde.transposer("D:\\dev\\claude\\dev-journal")));
        monde.ajouter(sousAgent, monde.promptHumain(sousAgent, quand));
    }

    @Quand("je lance le rapport du projet {string} sans préciser de semaine")
    public void je_lance_le_rapport_sans_semaine(String projet) {
        monde.lancer("rapport", "--projet", monde.transposer(projet).toString());
        rapportsParProjet.put(projet, monde.fichierAffiche());
    }

    @Quand("je lance le rapport du projet {string} pour la semaine se terminant le {date}")
    public void je_lance_le_rapport_pour_la_semaine(String projet, LocalDate dateFin) {
        monde.lancer("rapport", "--projet", monde.transposer(projet).toString(), "--semaine", dateFin.toString());
        rapportsParProjet.put(projet, monde.fichierAffiche());
        rapportsParSemaine.put(dateFin, monde.fichierAffiche());
    }

    @Étantdonné("^le fichier \"([^\"]*)\" existe déjà dans le dossier central avec le contenu « (.+) »$")
    public void fichier_existant(String relatif, String contenu) throws IOException {
        Path fichier = monde.rapportCentral(relatif);
        Files.createDirectories(fichier.getParent());
        Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        dernierFichierCentral = fichier;
    }

    @Étantdonné("ce fichier est ouvert par un autre programme qui en interdit la suppression")
    public void fichier_ouvert_ailleurs() throws IOException {
        assertThat(dernierFichierCentral).as("fichier du dossier central désigné par « ce fichier »").isNotNull();
        // FileInputStream ouvre sans partage de suppression sous Windows, comme un éditeur qui garde le fichier.
        monde.ouvertsAilleurs.add(new FileInputStream(dernierFichierCentral.toFile()));
    }

    @Étantdonné("le fichier de la session {string} est verrouillé par un autre programme")
    public void session_verrouillee(String nom) throws IOException {
        FileChannel canal = FileChannel.open(monde.fichiersSessions.get(nom), StandardOpenOption.READ, StandardOpenOption.WRITE);
        monde.ouvertsAilleurs.add(canal);
        // Verrou exclusif : sous Windows, il interdit la lecture aux autres programmes ; fermer le canal le relâche.
        assertThat(canal.lock().isValid()).isTrue();
    }

    @Étantdonné("le fichier {string} existe déjà dans le dossier central")
    public void fichier_existant(String relatif) throws IOException {
        fichier_existant(relatif, "ancien rapport");
    }

    @Étantdonné("aucun rapport du projet {string} n'existe dans le dossier central")
    public void aucun_rapport_du_projet(String projet) throws IOException {
        Path dossier = monde.dossierCentral().resolve("rapports").resolve(monde.transposer(projet).getFileName().toString());
        if (Files.isDirectory(dossier)) {
            try (Stream<Path> fichiers = Files.list(dossier)) {
                assertThat(fichiers.map(Path::getFileName).map(Path::toString)).noneMatch(nom -> nom.endsWith(".md"));
            }
        }
    }

    @Quand("le lancement programmé s'exécute le {moment}")
    public void le_lancement_programme_s_execute(LocalDateTime quand) {
        monde.horloge = Clock.fixed(quand.atZone(monde.zone).toInstant(), monde.zone);
        monde.lancer("programme");
    }

    @Étantdonné("la durée de conservation est de {int} mois")
    public void duree_de_conservation(int mois) throws IOException {
        Files.createDirectories(monde.dossierCentral());
        Files.write(monde.dossierCentral().resolve("config.properties"), List.of("rapports.conservation.mois=" + mois),
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    @Étantdonné("le projet {string} a déjà ses rapports dans le sous-dossier {string}")
    public void projet_avec_rapports(String projet, String sousDossier) throws IOException {
        Files.createDirectories(monde.transposer(projet));
        // Un vrai rapport, pour que le nom soit attribué par l'application elle-même.
        je_lance_le_rapport_pour_la_semaine(projet, LocalDate.of(2026, 11, 29));
        assertThat(rapportsParProjet.get(projet).getParent().getFileName()).hasToString(sousDossier);
    }

    @Étantdonné("le rapport du projet {string} ne peut pas être écrit")
    public void rapport_impossible_a_ecrire(String projet) throws IOException {
        // Un fichier occupe la place du sous-dossier du projet : vraie erreur d'écriture, sans bouchon.
        Path place = monde.dossierCentral().resolve("rapports").resolve(monde.transposer(projet).getFileName().toString());
        Files.createDirectories(place.getParent());
        Files.writeString(place, "occupé", StandardCharsets.UTF_8);
    }

    @Alors("le journal du dossier central signale l'échec du rapport du projet {string} pour la semaine se terminant le {date}")
    public void journal_signale_l_echec(String projet, LocalDate dateFin) throws IOException {
        // Format (docs/tech/rapportHebdo.md) : « <date et heure> · <projet> · semaine se terminant le <date> · <cause> ».
        Path journal = monde.dossierCentral().resolve("journal.txt");
        assertThat(journal).as("journal du dossier central").isRegularFile();
        assertThat(Files.readAllLines(journal, StandardCharsets.UTF_8))
                .anyMatch(ligne -> ligne.contains(" · " + monde.transposer(projet) + " · semaine se terminant le " + dateFin + " · "));
    }

    @Alors("le fichier {string} existe dans le dossier central")
    public void fichier_dans_le_dossier_central(String relatif) {
        monde.fichierAttendu = monde.rapportCentral(relatif);
        assertThat(monde.fichierAttendu).isRegularFile();
    }

    @Alors("le fichier {string} n'existe plus dans le dossier central")
    public void fichier_supprime(String relatif) {
        assertThat(monde.rapportCentral(relatif)).doesNotExist();
    }

    @Alors("le fichier {string} n'existe pas dans le dossier central")
    public void fichier_absent(String relatif) {
        assertThat(monde.rapportCentral(relatif)).doesNotExist();
    }

    @Alors("^le fichier \"([^\"]*)\" contient toujours « (.+) »$")
    public void fichier_contient_toujours(String relatif, String contenu) throws IOException {
        assertThat(Files.readString(monde.rapportCentral(relatif), StandardCharsets.UTF_8)).isEqualTo(contenu);
    }

    @Alors("le fichier {string} existe toujours dans le dossier central")
    public void fichier_conserve(String relatif) {
        assertThat(monde.rapportCentral(relatif)).isRegularFile();
    }

    @Alors("^l'écran affiche « (.+) »$")
    public void ecran_affiche(String message) {
        assertThat(monde.ecran.lines()).contains(message);
    }

    @Alors("l'écran affiche le chemin de ce fichier")
    public void ecran_affiche_le_chemin() {
        assertThat(monde.fichierAffiche().toAbsolutePath().normalize())
                .isEqualTo(monde.fichierAttendu.toAbsolutePath().normalize());
    }

    @Alors("^le fichier \"([^\"]*)\" ne contient plus « (.+) »$")
    public void fichier_ne_contient_plus(String relatif, String contenu) throws IOException {
        monde.fichierAttendu = monde.rapportCentral(relatif);
        assertThat(Files.readString(monde.fichierAttendu, StandardCharsets.UTF_8)).doesNotContain(contenu);
    }

    @Alors("il liste la session {string}")
    public void il_liste_la_session(String nom) throws IOException {
        assertThat(ligneDeSession(monde.fichierAttendu, nom)).as("session " + nom + " dans " + monde.fichierAttendu).isPresent();
    }

    @Alors("les rapports du projet {string} sont toujours dans le sous-dossier {string}")
    public void rapports_toujours_dans(String projet, String sousDossier) {
        Path rapport = rapportsParProjet.get(projet);
        assertThat(rapport.getParent()).isEqualTo(monde.dossierCentral().resolve("rapports").resolve(sousDossier));
        assertThat(rapport).isRegularFile();
    }

    @Alors("^le rapport couvre du (.+) au (.+)$")
    public void le_rapport_couvre(String debut, String fin) throws IOException {
        assertThat(Files.readString(monde.fichierAffiche(), StandardCharsets.UTF_8))
                .contains("du " + debut + " au " + fin);
    }

    @Alors("le rapport liste la session {string}")
    public void le_rapport_liste_la_session(String nom) throws IOException {
        assertThat(ligneDeSession(monde.fichierAffiche(), nom)).as("session " + nom + " dans le rapport").isPresent();
    }

    @Alors("le rapport ne liste pas la session {string}")
    public void le_rapport_ne_liste_pas_la_session(String nom) throws IOException {
        assertThat(ligneDeSession(monde.fichierAffiche(), nom)).as("session " + nom + " dans le rapport").isEmpty();
    }

    @Alors("le rapport ne liste pas {string} comme une session")
    public void le_rapport_ne_liste_pas_comme_une_session(String nom) throws IOException {
        le_rapport_ne_liste_pas_la_session(nom);
    }

    @Alors("^le rapport liste (\\d+) sessions?$")
    public void le_rapport_liste_n_sessions(int nombre) throws IOException {
        assertThat(lignesDeSessions(monde.fichierAffiche())).hasSize(nombre);
    }

    @Alors("^le rapport liste la session \"([^\"]*)\" avec (\\d+ prompts? humains?)$")
    public void le_rapport_liste_la_session_avec(String nom, String prompts) throws IOException {
        assertThat(promptsDeLaSession(monde.fichierAffiche(), nom)).contains(prompts);
    }

    @Alors("^la session \"([^\"]*)\" compte (\\d{1,3}(?: \\d{3})*) tokens en sortie$")
    public void la_session_compte_des_tokens_en_sortie(String nom, String sortie) throws IOException {
        // Format (docs/tech/rapportHebdo.md) : « — tokens : N en entrée, N en sortie, … ».
        assertThat(ligneDeSession(monde.fichierAffiche(), nom)).as("session " + nom + " dans le rapport")
                .hasValueSatisfying(ligne -> assertThat(ligne).contains(" en entrée, " + sortie + " en sortie, "));
    }

    @Alors("^le total de la semaine est de (\\d{1,3}(?: \\d{3})*) tokens en sortie$")
    public void total_de_la_semaine_en_sortie(String sortie) throws IOException {
        // Format (docs/tech/rapportHebdo.md) : section « Tokens de la semaine », une ligne « - N en sortie ».
        assertThat(lignesDeLaSection(monde.fichierAffiche(), "## Tokens de la semaine")).contains("- " + sortie + " en sortie");
    }

    @Alors("le rapport signale {int} lignes ignorées")
    public void signale_des_lignes_ignorees(int nombre) throws IOException {
        List<String> section = lignesDeLaSection(monde.fichierAffiche(), "## Lecture des sessions");
        assertThat(section).hasSize(1);
        assertThat(section.getFirst()).startsWith(nombre + " lignes ignorées");
    }

    @Alors("^le rapport signale (\\d+) fichiers? de session illisibles?$")
    public void signale_des_fichiers_illisibles(int nombre) throws IOException {
        assertThat(lignesDeLaSection(monde.fichierAffiche(), "## Lecture des sessions"))
                .contains(nombre == 1 ? "1 fichier de session illisible" : nombre + " fichiers de session illisibles");
    }

    @Alors("la section des commits indique « pas de dépôt git »")
    public void section_des_commits_sans_depot() throws IOException {
        assertThat(lignesDeLaSection(monde.fichierAffiche(), "## Commits")).containsExactly("pas de dépôt git");
    }

    @Alors("^la section des commits liste « (.+) » une seule fois$")
    public void section_des_commits_une_seule_fois(String message) throws IOException {
        assertThat(messagesDesCommits(monde.fichierAffiche())).filteredOn(message::equals).hasSize(1);
    }

    @Alors("^la section des commits liste « (.+) », marqué comme merge$")
    public void section_des_commits_merge(String message) throws IOException {
        assertThat(messagesDesCommits(monde.fichierAffiche())).contains(message + " (merge)");
    }

    @Alors("^la session \"([^\"]*)\" est affichée sous le titre « (.+) »$")
    public void affichee_sous_le_titre(String nom, String titre) throws IOException {
        // Format (docs/tech/rapportHebdo.md) : « - <titre> : <détail> ». Le titre remplace l'identifiant court de
        // la session nommée (RG-0007), qui ne doit donc plus ouvrir la ligne (rapportHebdo-TECH-12).
        String idCourt = monde.fichiersSessions.get(nom).getFileName().toString().substring(0, 8);
        assertThat(lignesDeSessions(monde.fichierAffiche())).as("session " + nom + " dans le rapport")
                .singleElement().asString().startsWith(titre + " : ").doesNotStartWith(idCourt);
    }

    @Alors("^le coût affiché pour la session \"([^\"]*)\" est « (.+) »$")
    public void le_cout_affiche_pour_la_session(String nom, String cout) throws IOException {
        // Format (docs/tech/rapportHebdo.md) : la ligne finit par « — coût : <coût> ».
        assertThat(ligneDeSession(monde.fichierAffiche(), nom)).as("session " + nom + " dans le rapport")
                .hasValueSatisfying(ligne -> assertThat(ligne).endsWith(" — coût : " + cout));
    }

    @Alors("^le coût total de la semaine est « (.+) », calculé sur (\\d+ sessions? sur \\d+)$")
    public void le_cout_total_de_la_semaine(String total, String portee) throws IOException {
        List<String> lignes = Files.readAllLines(monde.fichierAffiche(), StandardCharsets.UTF_8);
        int section = lignes.indexOf("## Coût indicatif de la semaine");
        assertThat(section).as("section du coût de la semaine").isNotNegative();
        assertThat(lignes.subList(section + 1, lignes.size())).filteredOn(ligne -> !ligne.isBlank()).first()
                .asString().matches(Pattern.quote(total + ", calculé sur " + portee) + "( \\(.+\\))?");
    }

    @Alors("le rapport du projet {string} liste la session {string}")
    public void le_rapport_du_projet_liste(String projet, String nom) throws IOException {
        assertThat(ligneDeSession(rapportsParProjet.get(projet), nom)).as("session " + nom).isPresent();
    }

    @Alors("le rapport du projet {string} ne liste pas la session {string}")
    public void le_rapport_du_projet_ne_liste_pas(String projet, String nom) throws IOException {
        assertThat(ligneDeSession(rapportsParProjet.get(projet), nom)).as("session " + nom).isEmpty();
    }

    @Alors("le rapport de la semaine se terminant le {date} ne liste pas la session {string}")
    public void le_rapport_de_la_semaine_ne_liste_pas(LocalDate dateFin, String nom) throws IOException {
        assertThat(ligneDeSession(rapportsParSemaine.get(dateFin), nom)).as("session " + nom).isEmpty();
    }

    @Alors("^le rapport de la semaine se terminant le (\\d{1,2} \\S+ \\d{4}) liste la session \"([^\"]*)\" "
            + "avec (\\d+ prompts? humains?)(, signalée « à cheval »)?$")
    public void le_rapport_de_la_semaine_liste(String dateFin, String nom, String prompts, String aCheval)
            throws IOException {
        Path rapport = rapportsParSemaine.get(LocalDate.parse(dateFin, DATE));
        assertThat(promptsDeLaSession(rapport, nom)).contains(prompts + (aCheval == null ? "" : ", à cheval"));
    }

    @Alors("^le rapport de la semaine se terminant le (\\d{1,2} \\S+ \\d{4}) ne signale pas la session \"([^\"]*)\" « à cheval »$")
    public void le_rapport_ne_signale_pas_a_cheval(String dateFin, String nom) throws IOException {
        Path rapport = rapportsParSemaine.get(LocalDate.parse(dateFin, DATE));
        assertThat(promptsDeLaSession(rapport, nom))
                .hasValueSatisfying(detail -> assertThat(detail).doesNotContain("à cheval"));
    }

    /** Lignes de la section « Sessions » : {@code <id court> : <détail>} (docs/tech/rapportHebdo.md). */
    private static List<String> lignesDeSessions(Path rapport) throws IOException {
        assertThat(rapport).as("rapport produit").isNotNull();
        List<String> lignes = Files.readAllLines(rapport, StandardCharsets.UTF_8);
        int section = lignes.indexOf(lignes.stream().filter(ligne -> ligne.startsWith("## Sessions")).findFirst()
                .orElseThrow(() -> new AssertionError("pas de section Sessions dans " + rapport)));
        return lignes.subList(section + 1, lignes.size()).stream()
                .takeWhile(ligne -> !ligne.startsWith("## "))
                .filter(ligne -> ligne.startsWith("- "))
                .map(ligne -> ligne.substring(2))
                .toList();
    }

    /** Détail de la session dans le rapport (après {@code " : "}), si elle y est listée. */
    private Optional<String> ligneDeSession(Path rapport, String nom) throws IOException {
        // Identifiant tel que le rapport l'afficherait : nom du fichier sans extension (agent-… pour un sous-agent).
        String idCourt = monde.fichiersSessions.get(nom).getFileName().toString().substring(0, 8);
        return lignesDeSessions(rapport).stream()
                .filter(ligne -> ligne.startsWith(idCourt + " : "))
                .map(ligne -> ligne.substring((idCourt + " : ").length()))
                .findFirst();
    }

    /** Lignes non vides de la section dont le titre commence par {@code titre}, jusqu'à la suivante. */
    private static List<String> lignesDeLaSection(Path rapport, String titre) throws IOException {
        assertThat(rapport).as("rapport produit").isNotNull();
        List<String> lignes = Files.readAllLines(rapport, StandardCharsets.UTF_8);
        int section = lignes.indexOf(lignes.stream().filter(ligne -> ligne.startsWith(titre)).findFirst()
                .orElseThrow(() -> new AssertionError("pas de section " + titre + " dans " + rapport)));
        return lignes.subList(section + 1, lignes.size()).stream()
                .takeWhile(ligne -> !ligne.startsWith("## "))
                .filter(ligne -> !ligne.isBlank())
                .toList();
    }

    /** Message de chaque commit listé : {@code - <hash> · <date> · <message>[ (merge)]} (docs/tech/rapportHebdo.md). */
    private static List<String> messagesDesCommits(Path rapport) throws IOException {
        return lignesDeLaSection(rapport, "## Commits").stream()
                .filter(ligne -> ligne.startsWith("- "))
                .map(ligne -> ligne.split(" · ", 3)[2])
                .toList();
    }

    /** Lance git dans le dépôt du scénario, avec une identité fixe et les deux dates à {@code quand}. */
    private void commiterGit(LocalDateTime quand, String... arguments) throws IOException, InterruptedException {
        assertThat(depotGit).as("dépôt git du scénario").isNotNull();
        String date = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(quand.atZone(monde.zone));
        List<String> commande = new ArrayList<>(List.of("git", "-C", depotGit.toString(),
                "-c", "user.name=Testeur", "-c", "user.email=testeur@example.invalid", "-c", "commit.gpgsign=false"));
        commande.addAll(List.of(arguments));
        ProcessBuilder constructeur = new ProcessBuilder(commande)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD);
        constructeur.environment().putAll(Map.of("GIT_AUTHOR_DATE", date, "GIT_COMMITTER_DATE", date));
        assertThat(constructeur.start().waitFor()).as("git " + String.join(" ", arguments)).isZero();
    }

    /** Détail de la session sans ses tokens (RG-0005) : {@code N prompts humains[, à cheval]}. */
    private Optional<String> promptsDeLaSession(Path rapport, String nom) throws IOException {
        return ligneDeSession(rapport, nom).map(ligne -> ligne.split(" — tokens : ", 2)[0]);
    }

    /** État de coût cumulé, sans horodatage, au format observé : montant en nombre décimal (docs/session-format.md). */
    private ObjectNode etatDeCout(String nom, String montantFrancais) {
        String id = monde.fichiersSessions.get(nom).getFileName().toString().replace(".jsonl", "");
        return JSON.createObjectNode().put("type", "cost-state").put("sessionId", id)
                .put("totalCostUSD", new BigDecimal(montantFrancais.replace(',', '.')))
                .put("hasUnknownModelCost", false);
    }

    /** {@code nombre} moments répartis strictement à l'intérieur de l'intervalle. */
    private static List<LocalDateTime> repartis(int nombre, String jour, String debut, String fin) {
        LocalDate date = LocalDate.parse(jour, JOUR);
        LocalDateTime depuis = date.atTime(LocalTime.parse(debut));
        long secondes = Duration.between(depuis, date.atTime(LocalTime.parse(fin))).toSeconds();
        List<LocalDateTime> moments = new ArrayList<>();
        for (int i = 1; i <= nombre; i++) {
            moments.add(depuis.plusSeconds(secondes * i / (nombre + 1)));
        }
        return moments;
    }

    private static int git(Path dossier, String... arguments) throws IOException, InterruptedException {
        List<String> commande = new ArrayList<>(List.of("git", "-C", dossier.toString()));
        commande.addAll(List.of(arguments));
        return new ProcessBuilder(commande)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start()
                .waitFor();
    }

}
