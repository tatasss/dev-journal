package dev.journal.adaptateur.config;

import dev.journal.domaine.ReglageReset;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Properties;

/** Paramètres lus dans {@code config.properties} du dossier central (D-0005). */
public final class ConfigurationProperties {

    private static final DateTimeFormatter JOUR = new DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("EEEE")
            .toFormatter(Locale.FRENCH);

    private final Path fichier;

    public ConfigurationProperties(Path fichier) {
        this.fichier = fichier;
    }

    public ReglageReset reglageReset() {
        if (!Files.exists(fichier)) {
            return ReglageReset.PAR_DEFAUT;
        }
        Properties proprietes = lire();
        String jour = proprietes.getProperty("semaine.reset.jour");
        String heure = proprietes.getProperty("semaine.reset.heure");
        return new ReglageReset(
                jour == null ? ReglageReset.PAR_DEFAUT.jour() : jour(jour.strip()),
                heure == null ? ReglageReset.PAR_DEFAUT.heure() : heure(heure.strip()));
    }

    private static DayOfWeek jour(String valeur) {
        try {
            return DayOfWeek.from(JOUR.parse(valeur));
        } catch (DateTimeParseException e) {
            return ReglageReset.PAR_DEFAUT.jour();
        }
    }

    private static LocalTime heure(String valeur) {
        try {
            return LocalTime.parse(valeur);
        } catch (DateTimeParseException e) {
            return ReglageReset.PAR_DEFAUT.heure();
        }
    }

    private Properties lire() {
        Properties proprietes = new Properties();
        try (Reader lecteur = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            proprietes.load(lecteur);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture de la configuration impossible : " + fichier, e);
        }
        return proprietes;
    }
}
