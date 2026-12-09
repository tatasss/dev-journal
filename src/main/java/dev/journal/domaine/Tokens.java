package dev.journal.domaine;

/** Tokens consommés : en entrée, en sortie, lus depuis le cache, écrits dans le cache (RG-0005). */
public record Tokens(long entree, long sortie, long lusCache, long ecritsCache) {

    public static final Tokens AUCUN = new Tokens(0, 0, 0, 0);

    public Tokens plus(Tokens autres) {
        return new Tokens(entree + autres.entree, sortie + autres.sortie,
                lusCache + autres.lusCache, ecritsCache + autres.ecritsCache);
    }
}
