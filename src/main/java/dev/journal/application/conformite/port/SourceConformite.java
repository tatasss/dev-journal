package dev.journal.application.conformite.port;

/** Sessions principales disponibles sur la machine, lues pour le bilan de conformité (D-0028). */
public interface SourceConformite {

    LectureConformite lire();
}
