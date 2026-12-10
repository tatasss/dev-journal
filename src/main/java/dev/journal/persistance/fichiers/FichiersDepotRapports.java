package dev.journal.persistance.fichiers;

import dev.journal.application.port.DepotRapports;
import dev.journal.domaine.Projet;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Rapports rangés dans le dossier central, un sous-dossier par projet (RG-0010). Le registre
 * {@code projets.properties} (chemin du projet → nom de sous-dossier) garde chaque nom stable.
 */
public final class FichiersDepotRapports implements DepotRapports {

    private static final String REGISTRE = "projets.properties";
    /** RG-0011 : seuls les fichiers {@code AAAA-MM-JJ.md} sont des rapports. */
    private static final Pattern RAPPORT = Pattern.compile("\\d{4}-\\d{2}-\\d{2}\\.md");

    private final Path dossierCentral;

    public FichiersDepotRapports(Path dossierCentral) {
        this.dossierCentral = dossierCentral;
    }

    @Override
    public Path ecrire(Projet projet, LocalDate dateFin, String contenu) {
        Path fichier = dossierCentral.resolve(REGISTRE);
        try {
            Path dossierProjet = dossierCentral.resolve(nom(projet));
            fichier = dossierProjet.resolve(dateFin + ".md");
            Files.createDirectories(dossierProjet);
            ecrireAtomiquement(fichier, contenu);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture du rapport impossible : " + fichier, e);
        }
        return fichier;
    }

    @Override
    public List<LocalDate> lister(Projet projet) {
        Path dossierProjet = dossierCentral;
        try {
            dossierProjet = dossierCentral.resolve(nom(projet));
            if (!Files.isDirectory(dossierProjet)) {
                return List.of();
            }
            try (Stream<Path> fichiers = Files.list(dossierProjet)) {
                return fichiers.map(fichier -> fichier.getFileName().toString())
                        .filter(nom -> RAPPORT.matcher(nom).matches())
                        .flatMap(nom -> date(nom.substring(0, nom.length() - ".md".length())).stream())
                        .sorted()
                        .toList();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des rapports impossible : " + dossierProjet, e);
        }
    }

    /** Date d'un nom {@code AAAA-MM-JJ}, s'il en forme une vraie. */
    private static Optional<LocalDate> date(String nom) {
        try {
            return Optional.of(LocalDate.parse(nom));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean supprimer(Projet projet, LocalDate dateFin) {
        Path fichier = dossierCentral;
        try {
            fichier = dossierCentral.resolve(nom(projet)).resolve(dateFin + ".md");
            try {
                Files.deleteIfExists(fichier);
            } catch (FileSystemException e) {
                // RG-0011 : fichier ouvert ou verrouillé par un autre programme, laissé en place.
                return false;
            }
            return true;
        } catch (IOException e) {
            throw new UncheckedIOException("Suppression du rapport impossible : " + fichier, e);
        }
    }

    /** RG-0010 : le nom déjà attribué, sinon le nom du répertoire, préfixé par son parent s'il est pris. */
    private String nom(Projet projet) throws IOException {
        Properties registre = lireRegistre();
        String cle = projet.chemin().toString();
        // Chemins comparés comme le système de fichiers les compare : sans casse sous Windows (rapportHebdo-TECH-02).
        Optional<String> existant = registre.stringPropertyNames().stream()
                .filter(chemin -> Path.of(chemin).equals(projet.chemin()))
                .findFirst()
                .map(registre::getProperty);
        if (existant.isPresent()) {
            return existant.get();
        }
        Path chemin = projet.chemin();
        // RG-0010 : un projet à la racine d'un lecteur porte la lettre du lecteur, comme un parent racine.
        String nom = nomDuRepertoire(chemin);
        for (Path parent = chemin.getParent(); pris(registre, nom) && parent != null;
                parent = parent.getParent()) {
            nom = nomDuRepertoire(parent) + "-" + nom;
        }
        // RG-0010 : tous les préfixes sont pris, plus petit suffixe libre en dernier recours (rapportHebdo-TECH-14).
        String prefixe = nom;
        for (int suffixe = 2; registre.containsValue(nom); suffixe++) {
            nom = prefixe + "-" + suffixe;
        }
        registre.setProperty(cle, nom);
        ecrireRegistre(registre);
        return nom;
    }

    /** RG-0010 : un nom attribué à un projet, ou réservé à dev-journal (commence par {@code _}, recadrages Q11). */
    private static boolean pris(Properties registre, String nom) {
        return registre.containsValue(nom) || nom.startsWith("_");
    }

    /** Nom du répertoire ; pour la racine ({@code E:\}), la lettre du lecteur en minuscule (RG-0010). */
    private static String nomDuRepertoire(Path repertoire) {
        if (repertoire.getFileName() != null) {
            return repertoire.getFileName().toString();
        }
        return repertoire.toString().replaceAll("[^\\p{Alnum}]", "").toLowerCase(Locale.ROOT);
    }

    private Properties lireRegistre() throws IOException {
        Properties registre = new Properties();
        Path fichier = dossierCentral.resolve(REGISTRE);
        if (Files.exists(fichier)) {
            try (Reader lecteur = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
                registre.load(lecteur);
            }
        }
        return registre;
    }

    private void ecrireRegistre(Properties registre) throws IOException {
        Files.createDirectories(dossierCentral);
        StringWriter redacteur = new StringWriter();
        registre.store(redacteur, "Nom du sous-dossier de chaque projet (RG-0010) : ne pas modifier un nom attribué");
        ecrireAtomiquement(dossierCentral.resolve(REGISTRE), redacteur.toString());
    }

    /**
     * rapportHebdo-TECH-07 : écrit dans un fichier temporaire du même dossier, puis le met en place d'un coup.
     * Une écriture interrompue ne laisse jamais de fichier tronqué, que RG-0012 ne referait pas.
     */
    private static void ecrireAtomiquement(Path fichier, String contenu) throws IOException {
        Path temporaire = Files.createTempFile(fichier.getParent(), fichier.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporaire, contenu, StandardCharsets.UTF_8);
            Files.move(temporaire, fichier, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporaire);
        }
    }
}
