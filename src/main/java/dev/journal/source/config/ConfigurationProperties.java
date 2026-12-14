package dev.journal.source.config;

import dev.journal.domaine.ReglageReset;
import dev.journal.domaine.conformite.Bilan;
import dev.journal.domaine.conformite.Controle;
import dev.journal.domaine.recadrages.InstructionsRepetees;
import dev.journal.domaine.recadrages.LimitesExtrait;
import dev.journal.domaine.recadrages.Marqueurs;
import dev.journal.domaine.recadrages.Normalisation;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Collectors;

/** Paramètres lus dans {@code config.properties} du dossier central (D-0005). */
public final class ConfigurationProperties {

    private static final String CLE_JOUR = "semaine.reset.jour";
    private static final String CLE_HEURE = "semaine.reset.heure";
    private static final String CLE_CONSERVATION = "rapports.conservation.mois";
    private static final String CLE_MARQUEURS = "recadrages.marqueurs";
    private static final String CLE_MOTS_VIDES = "recadrages.mots-vides";
    private static final String CLE_REPETITION = "recadrages.repetition.";
    private static final Period CONSERVATION_PAR_DEFAUT = Period.ofMonths(3);
    private static final DateTimeFormatter JOUR = new DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("EEEE")
            .toFormatter(Locale.FRENCH);

    private final Path fichier;
    private final List<String> avertissements = new ArrayList<>();

    public ConfigurationProperties(Path fichier) {
        this.fichier = fichier;
    }

    public ReglageReset reglageReset() {
        Properties proprietes = proprietes();
        String jour = proprietes.getProperty(CLE_JOUR);
        String heure = proprietes.getProperty(CLE_HEURE);
        return new ReglageReset(
                jour == null ? ReglageReset.PAR_DEFAUT.jour() : jour(jour.strip()),
                heure == null ? ReglageReset.PAR_DEFAUT.heure() : heure(heure.strip()));
    }

    /** RG-0011 : durée de conservation des rapports. */
    public Period conservation() {
        String mois = proprietes().getProperty(CLE_CONSERVATION);
        return mois == null ? CONSERVATION_PAR_DEFAUT : conservation(mois.strip());
    }

    /** Nombre entier de mois, au moins 1 ; sinon la valeur par défaut et un avertissement (Q8). */
    private Period conservation(String valeur) {
        try {
            int mois = Integer.parseInt(valeur);
            if (mois >= 1) {
                return Period.ofMonths(mois);
            }
        } catch (NumberFormatException e) {
            // Avertissement ci-dessous, comme pour une valeur nulle ou négative.
        }
        avertissements.add(avertissement(CLE_CONSERVATION, valeur, CONSERVATION_PAR_DEFAUT.getMonths() + " mois"));
        return CONSERVATION_PAR_DEFAUT;
    }

    /** recadrages-RG-0002 : marqueurs de recadrage ; une liste en configuration remplace la liste par défaut. */
    public List<String> marqueurs() {
        String valeur = proprietes().getProperty(CLE_MARQUEURS);
        if (valeur == null) {
            return Marqueurs.PAR_DEFAUT;
        }
        List<String> marqueurs =
                Arrays.stream(valeur.split(",")).map(String::strip).filter(marqueur -> !marqueur.isEmpty()).toList();
        if (marqueurs.isEmpty()) {
            avertissements.add(avertissement(CLE_MARQUEURS, valeur, "(liste par défaut)"));
            return Marqueurs.PAR_DEFAUT;
        }
        return marqueurs;
    }

    /** recadrages-RG-0006 : mots vides, normalisés ; une liste en configuration remplace la liste par défaut. */
    public Set<String> motsVides() {
        String valeur = proprietes().getProperty(CLE_MOTS_VIDES);
        if (valeur == null) {
            return InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT;
        }
        Set<String> motsVides = Arrays.stream(valeur.split(","))
                .flatMap(mot -> Normalisation.mots(mot).stream()).collect(Collectors.toUnmodifiableSet());
        if (motsVides.isEmpty()) {
            avertissements.add(avertissement(CLE_MOTS_VIDES, valeur, "(liste par défaut)"));
            return InstructionsRepetees.MOTS_VIDES_PAR_DEFAUT;
        }
        return motsVides;
    }

    /** recadrages-RG-0006 : seuils des instructions répétées ; chacun illisible donne son défaut et un avertissement. */
    public InstructionsRepetees.Seuils seuilsRepetition() {
        InstructionsRepetees.Seuils defaut = InstructionsRepetees.Seuils.PAR_DEFAUT;
        Properties proprietes = proprietes();
        return new InstructionsRepetees.Seuils(
                entier(proprietes, CLE_REPETITION + "mots-min", defaut.motsMin(), Integer.MAX_VALUE),
                entier(proprietes, CLE_REPETITION + "part-min", defaut.partMin(), 100),
                entier(proprietes, CLE_REPETITION + "mots-max", defaut.motsMax(), Integer.MAX_VALUE),
                entier(proprietes, CLE_REPETITION + "sessions-min", defaut.sessionsMin(), Integer.MAX_VALUE));
    }

    /** recadrages-RG-0010 : limites des extraits ; chacune illisible, nulle ou négative donne son défaut et un avertissement. */
    public LimitesExtrait limitesExtrait() {
        LimitesExtrait defaut = LimitesExtrait.PAR_DEFAUT;
        Properties proprietes = proprietes();
        return new LimitesExtrait(
                entier(proprietes, "recadrages.extrait.caracteres", defaut.caracteres(), Integer.MAX_VALUE),
                entier(proprietes, "recadrages.extrait.outils", defaut.outils(), Integer.MAX_VALUE));
    }

    /** conformite-RG-0002 : les projets où chaque contrôle est activé ({@code conformite.Cn.projets}). */
    public Map<Controle, List<Path>> projetsActives() {
        return cheminsParControle("projets");
    }

    /** conformite-RG-0002 : les projets où chaque contrôle est désactivé ({@code conformite.Cn.exclus}). */
    public Map<Controle, List<Path>> projetsExclus() {
        return cheminsParControle("exclus");
    }

    /** conformite-RG-0010 : les arguments qui ajoutent tout ({@code conformite.c5.arguments}) ; vide sans clé. */
    public Optional<List<String>> argumentsC5() {
        return liste("conformite.c5.arguments");
    }

    /** conformite-RG-0011 : les programmes exemptés de C6 ({@code conformite.c6.programmes-exemptes}) ; vide sans clé. */
    public Optional<List<String>> programmesExemptesC6() {
        return liste("conformite.c6.programmes-exemptes");
    }

    /** conformite-RG-0008 : les types reconnus de C3 ({@code conformite.c3.types}) ; vide sans clé. */
    public Optional<List<String>> typesC3() {
        return liste("conformite.c3.types");
    }

    /** conformite-RG-0008 : les types de C3 qui demandent une ligne Refs ({@code conformite.c3.types-refs}). */
    public Optional<List<String>> typesRefsC3() {
        return liste("conformite.c3.types-refs");
    }

    /** conformite-RG-0009 : les branches principales de C4 ({@code conformite.c4.branches}) ; vide sans clé. */
    public Optional<List<String>> branchesC4() {
        return liste("conformite.c4.branches");
    }

    /** conformite-RG-0011 : les formes actives de C6 ({@code conformite.c6.formes}) ; vide sans clé. */
    public Optional<List<String>> formesC6() {
        return liste("conformite.c6.formes");
    }

    /** conformite-RG-0006 : les types de commit exemptés de C1 ({@code conformite.c1.types-exemptes}). */
    public Optional<List<String>> typesExemptesC1() {
        return liste("conformite.c1.types-exemptes");
    }

    /** conformite-RG-0006 : les extensions des fichiers de code ({@code conformite.c1.extensions}). */
    public Optional<List<String>> extensionsC1() {
        return liste("conformite.c1.extensions");
    }

    /**
     * conformite-RG-0006 : les motifs des fichiers de test ({@code conformite.c1.motifs-test}), séparés par des
     * retours à la ligne ({@code \n}) car une expression peut contenir une virgule ; vide sans clé.
     */
    public Optional<List<String>> motifsTestC1() {
        return motifs("conformite.c1.motifs-test");
    }

    /** conformite-RG-0004 : les motifs de lancement de tests ({@code conformite.tests.motifs}), un par ligne. */
    public Optional<List<String>> motifsTests() {
        return motifs("conformite.tests.motifs");
    }

    /**
     * Des expressions séparées par des retours à la ligne, lignes vides ignorées ; vide sans clé. Une expression
     * invalide rend la clé illisible : vide (liste par défaut) et avertissement (Q8, conformite-TECH-02).
     */
    private Optional<List<String>> motifs(String cle) {
        Optional<List<String>> motifs = Optional.ofNullable(proprietes().getProperty(cle))
                .map(valeur -> valeur.lines().map(String::strip).filter(motif -> !motif.isEmpty()).toList());
        for (String motif : motifs.orElse(List.of())) {
            try {
                Pattern.compile(motif);
            } catch (PatternSyntaxException e) {
                avertissements.add(avertissement(cle, motif, "(liste par défaut)"));
                return Optional.empty();
            }
        }
        return motifs;
    }

    /** Une liste séparée par des virgules, éléments vides ignorés ; vide sans clé. */
    private Optional<List<String>> liste(String cle) {
        return Optional.ofNullable(proprietes().getProperty(cle))
                .map(valeur -> Arrays.stream(valeur.split(",")).map(String::strip)
                        .filter(element -> !element.isEmpty()).toList());
    }

    /** conformite-RG-0013 : écarts listés par contrôle ({@code conformite.ecarts.max}, 20 par défaut). */
    public int ecartsMax() {
        return entier(proprietes(), "conformite.ecarts.max", Bilan.ECARTS_MAX_PAR_DEFAUT, Integer.MAX_VALUE);
    }

    /** Les chemins de {@code conformite.Cn.<suffixe>}, séparés par des virgules ; contrôles sans clé absents. */
    private Map<Controle, List<Path>> cheminsParControle(String suffixe) {
        Properties proprietes = proprietes();
        Map<Controle, List<Path>> chemins = new EnumMap<>(Controle.class);
        for (Controle controle : Controle.values()) {
            String cle = "conformite." + controle + "." + suffixe;
            String valeur = proprietes.getProperty(cle);
            if (valeur != null) {
                try {
                    chemins.put(controle, Arrays.stream(valeur.split(",")).map(String::strip)
                            .filter(chemin -> !chemin.isEmpty()).map(Path::of).toList());
                } catch (InvalidPathException e) {
                    // Q8 : clé illisible, valeur par défaut (aucun projet) et avertissement.
                    avertissements.add(avertissement(cle, valeur.strip(), "(aucun projet)"));
                }
            }
        }
        return Map.copyOf(chemins);
    }

    /** Un entier de 1 à {@code max} ; sinon la valeur par défaut et un avertissement (Q8). */
    private int entier(Properties proprietes, String cle, int defaut, int max) {
        String valeur = proprietes.getProperty(cle);
        if (valeur == null) {
            return defaut;
        }
        try {
            int entier = Integer.parseInt(valeur.strip());
            if (entier >= 1 && entier <= max) {
                return entier;
            }
        } catch (NumberFormatException e) {
            // Avertissement ci-dessous, comme pour une valeur hors bornes.
        }
        avertissements.add(avertissement(cle, valeur.strip(), String.valueOf(defaut)));
        return defaut;
    }

    /** Avertissements sur les paramètres illisibles rencontrés lors des lectures (Q8). */
    public List<String> avertissements() {
        return List.copyOf(avertissements);
    }

    private DayOfWeek jour(String valeur) {
        try {
            return DayOfWeek.from(JOUR.parse(valeur));
        } catch (DateTimeParseException e) {
            DayOfWeek parDefaut = ReglageReset.PAR_DEFAUT.jour();
            avertissements.add(avertissement(CLE_JOUR, valeur, JOUR.format(parDefaut)));
            return parDefaut;
        }
    }

    private LocalTime heure(String valeur) {
        try {
            return LocalTime.parse(valeur);
        } catch (DateTimeParseException e) {
            LocalTime parDefaut = ReglageReset.PAR_DEFAUT.heure();
            avertissements.add(avertissement(CLE_HEURE, valeur, parDefaut.toString()));
            return parDefaut;
        }
    }

    private static String avertissement(String cle, String valeur, String retenue) {
        return "Paramètre " + cle + " illisible (« " + valeur + " ») : valeur par défaut " + retenue + " utilisée.";
    }

    /** Les paramètres du fichier ; aucun s'il n'existe pas (chaque paramètre prend alors sa valeur par défaut). */
    private Properties proprietes() {
        return Files.exists(fichier) ? lire() : new Properties();
    }

    private Properties lire() {
        Properties proprietes = new Properties();
        // Fichier édité à la main, parfois enregistré en ANSI : un octet qui n'est pas de l'UTF-8 est remplacé
        // par U+FFFD ; une valeur touchée devient illisible et reçoit sa valeur par défaut (Q8).
        CharsetDecoder utf8Tolerant = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        try (Reader lecteur = new BufferedReader(new InputStreamReader(Files.newInputStream(fichier), utf8Tolerant))) {
            proprietes.load(lecteur);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture de la configuration impossible : " + fichier, e);
        }
        return proprietes;
    }
}
