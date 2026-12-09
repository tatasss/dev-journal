package dev.journal.domaine;

import java.time.Instant;

/** Commit du dépôt d'un projet (RG-0008) : la semaine se juge sur sa date d'auteur. */
public record Commit(String hashCourt, Instant dateAuteur, String sujet, boolean merge) {
}
