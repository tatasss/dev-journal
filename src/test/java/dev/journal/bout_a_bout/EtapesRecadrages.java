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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Étapes des scénarios recadrages. Prépare des sessions synthétiques, lance la vraie CLI, vérifie le relevé
 * (D-0011). L'état du scénario est partagé avec les étapes de rapportHebdo par {@link Monde} (D-0024).
 */
public class EtapesRecadrages {

    private static final ObjectMapper JSON = new ObjectMapper();
    /** Moments tels que le relevé les écrit (docs/tech/recadrages.md, « Format du relevé »). */
    private static final DateTimeFormatter MOMENT_DU_RELEVE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    private final Monde monde;
    /** Moment de la dernière entrée écrite par session : une action sans heure suit l'étape qui la précède. */
    private final Map<String, LocalDateTime> derniersMoments = new HashMap<>();
    /** Relevé produit par la dernière commande, que vérifient les étapes « le relevé… ». */
    private Path releve;

    public EtapesRecadrages(Monde monde) {
        this.monde = monde;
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
