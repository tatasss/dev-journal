package dev.journal.domaine;

/** recadrages-RG-0008 (D-0025) : un commit avec son hash complet et son message complet. */
public record CommitDetaille(Commit commit, String hash, String message) {
}
