package dev.journal.domaine.conformite;

import static org.assertj.core.api.Assertions.assertThat;

import dev.journal.domaine.recadrages.Echange;
import dev.journal.domaine.recadrages.Position;
import dev.journal.domaine.recadrages.Resultat;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CommitsDeSessionTest {

    private static final Instant DEBUT = Instant.parse("2026-12-08T09:12:00Z");
    private static final Instant FIN = Instant.parse("2026-12-08T09:12:03Z");

    private static CommitsDeSession.CommandeDeCommit commande(String id, Instant debut, Instant fin) {
        return new CommitsDeSession.CommandeDeCommit(id, debut, Optional.of(fin), Optional.of(new Resultat.Reussi()));
    }

    private static CommitDuDepot commit(String hash, Instant dateCommit) {
        return new CommitDuDepot(hash, hash.substring(0, 7), dateCommit.minusSeconds(3600), dateCommit, "feat: x",
                false, List.of());
    }

    private static Action bash(String id, Instant debut, Instant fin, String commande) {
        return new Action("S1", new Echange.AppelOutil(debut, Optional.empty(), new Position(Path.of("s.jsonl"), 2),
                id, "Bash", commande), Optional.of(new Resultat.Reussi()), Optional.of(fin), DetailAppel.AUCUN);
    }

    @Test
    @DisplayName("conformite-RG-0005 (D-0029) : seules les commandes de commit d'une session sont appariées aux commits du dépôt")
    void seules_les_commandes_de_commit() {
        CommitDuDepot commit = commit("abc1234def", DEBUT.plusSeconds(2));

        assertThat(CommitsDeSession.de(List.of(bash("toolu_1", DEBUT, FIN, "mvnw test"),
                bash("toolu_2", DEBUT, FIN, "git commit -m x")), Optional.of(List.of(commit))))
                .containsExactly(new CommitsDeSession.CommitDeSession("toolu_2", Optional.of(commit)));
    }

    @Test
    @DisplayName("conformite-RG-0016 (D-0029) : sans dépôt, les commandes de commit ne donnent aucun commit de session")
    void sans_depot_aucun_commit_de_session() {
        assertThat(CommitsDeSession.de(List.of(bash("toolu_1", DEBUT, FIN, "git commit -m x")), Optional.empty()))
                .isEmpty();
    }

    @Test
    @DisplayName("conformite-RG-0005 : un commit daté entre le début de la commande et son résultat est son commit de session")
    void commit_dans_la_fenetre() {
        CommitDuDepot commit = commit("abc1234def", DEBUT.plusSeconds(2));

        assertThat(CommitsDeSession.apparier(List.of(commande("toolu_1", DEBUT, FIN)), List.of(commit)))
                .containsExactly(new CommitsDeSession.CommitDeSession("toolu_1", Optional.of(commit)));
    }

    @Test
    @DisplayName("conformite-RG-0005 : un commit daté une seconde avant le début ou une seconde après le résultat l'est aussi ; deux secondes, non")
    void tolerance_d_une_seconde() {
        CommitDuDepot avant = commit("aaa1111aaa", DEBUT.minusSeconds(1));
        CommitDuDepot apres = commit("bbb2222bbb", FIN.plusSeconds(1));
        CommitDuDepot tropTot = commit("ccc3333ccc", DEBUT.minusSeconds(2));
        CommitDuDepot tropTard = commit("ddd4444ddd", FIN.plusSeconds(2));

        assertThat(CommitsDeSession.apparier(List.of(commande("toolu_1", DEBUT, FIN)),
                List.of(tropTot, avant, apres, tropTard)))
                .extracting(apparie -> apparie.commit().orElseThrow().hash()).containsExactly("aaa1111aaa", "bbb2222bbb");
    }

    @Test
    @DisplayName("conformite-RG-0005 : deux commits dans la fenêtre donnent deux commits de session de la même commande")
    void deux_commits() {
        assertThat(CommitsDeSession.apparier(List.of(commande("toolu_1", DEBUT, FIN)),
                List.of(commit("aaa1111aaa", DEBUT.plusSeconds(1)), commit("bbb2222bbb", DEBUT.plusSeconds(2)))))
                .extracting(CommitsDeSession.CommitDeSession::idAppel).containsExactly("toolu_1", "toolu_1");
    }

    @Test
    @DisplayName("conformite-RG-0005 : une commande refusée, en échec ou interrompue ne donne aucun commit de session")
    void commande_non_reussie() {
        List<Resultat> resultats = List.of(
                new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("hook"), Optional.empty(), Optional.empty()),
                new Resultat.EchecCommande(1, Optional.empty()), new Resultat.Interrompu());

        for (Resultat resultat : resultats) {
            assertThat(CommitsDeSession.apparier(List.of(new CommitsDeSession.CommandeDeCommit("toolu_1", DEBUT,
                    Optional.of(FIN), Optional.of(resultat))), List.of(commit("aaa1111aaa", DEBUT.plusSeconds(1)))))
                    .as(resultat.toString()).isEmpty();
        }
    }

    @Test
    @DisplayName("conformite-RG-0005 : un commit dans les fenêtres de deux commandes revient à celle dont le résultat est le plus ancien, l'autre restant sans identifiant (Q-T3)")
    void commit_dans_deux_fenetres() {
        CommitDuDepot commit = commit("aaa1111aaa", DEBUT.plusSeconds(2));
        CommitsDeSession.CommandeDeCommit longue = commande("toolu_long", DEBUT, FIN.plusSeconds(30));
        CommitsDeSession.CommandeDeCommit courte = commande("toolu_court", DEBUT.plusSeconds(1), FIN);

        assertThat(CommitsDeSession.apparier(List.of(longue, courte), List.of(commit))).containsExactlyInAnyOrder(
                new CommitsDeSession.CommitDeSession("toolu_court", Optional.of(commit)),
                new CommitsDeSession.CommitDeSession("toolu_long", Optional.empty()));
    }

    @Test
    @DisplayName("conformite-RG-0005 : un commit de merge créé par git commit est un commit de session ; la comparaison se fait sur la date de commit, pas sur la date d'auteur")
    void merge_et_date_de_commit() {
        CommitDuDepot merge = new CommitDuDepot("eee5555eee", "eee5555", DEBUT.minusSeconds(86400),
                DEBUT.plusSeconds(1), "Merge branch 'x'", true, List.of());
        CommitDuDepot auteurDansLaFenetre = new CommitDuDepot("fff6666fff", "fff6666", DEBUT.plusSeconds(1),
                DEBUT.minusSeconds(86400), "feat: rebasé", false, List.of());

        assertThat(CommitsDeSession.apparier(List.of(commande("toolu_1", DEBUT, FIN)),
                List.of(merge, auteurDansLaFenetre)))
                .containsExactly(new CommitsDeSession.CommitDeSession("toolu_1", Optional.of(merge)));
    }

    @Test
    @DisplayName("conformite-RG-0005 : une commande réussie sans commit dans sa fenêtre donne un commit de session sans identifiant")
    void sans_commit_dans_la_fenetre() {
        assertThat(CommitsDeSession.apparier(List.of(commande("toolu_1", DEBUT, FIN)),
                List.of(commit("aaa1111aaa", DEBUT.minusSeconds(60)))))
                .containsExactly(new CommitsDeSession.CommitDeSession("toolu_1", Optional.empty()));
    }
}
