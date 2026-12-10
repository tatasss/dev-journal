package dev.journal.application.recadrages.port;

/** Sessions principales disponibles sur la machine, vues comme des suites d'échanges (D-0022). */
public interface SourceJournaux {

    LectureJournaux journaux();
}
