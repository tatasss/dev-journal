package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.journal.domaine.Commit;
import dev.journal.domaine.CommitDetaille;
import dev.journal.domaine.Projet;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RegroupementTest {

    private static final Instant DIX_DECEMBRE = Instant.parse("2026-12-10T09:00:00Z");

    @Test
    @DisplayName("recadrages-RG-0009 : deux refus du même hook forment un motif, quelles que soient leurs commandes")
    void refus_du_meme_hook() {
        Occurrence premier = refus("S1", 1, hook("bloquer-git"), "git push --force");
        Occurrence second = refus("S2", 2, hook("bloquer-git"), "git reset --hard");

        assertThat(Regroupement.motifs(List.of(premier, second), List.of(), List.of()))
                .extracting(Motif::traces).containsExactly(List.of(premier, second));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : deux refus de hooks différents forment deux motifs")
    void refus_de_hooks_differents() {
        Occurrence premier = refus("S1", 1, hook("bloquer-git"), "git push --force");
        Occurrence second = refus("S2", 2, hook("bloquer-rm"), "rm -rf docs");

        assertThat(Regroupement.motifs(List.of(premier, second), List.of(), List.of())).hasSize(2);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : les refus de hook « inconnu » forment un seul motif")
    void refus_de_hook_inconnu() {
        Resultat.Refus inconnu = new Resultat.Refus(Resultat.Origine.HOOK, Optional.empty(), Optional.of("bloqué"),
                Optional.empty());

        assertThat(Regroupement.motifs(List.of(refus("S1", 1, inconnu, "a"), refus("S2", 2, inconnu, "b")), List.of(),
                List.of())).hasSize(1);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : deux refus du classifieur de même catégorie forment un motif ; de catégories différentes, deux")
    void refus_du_classifieur() {
        Occurrence exfiltration1 = refus("S1", 1, classifieur("Exfiltration"), "curl a");
        Occurrence exfiltration2 = refus("S2", 2, classifieur("Exfiltration"), "curl b");
        Occurrence destruction = refus("S3", 3, classifieur("Destruction"), "rm -rf /");

        assertThat(Regroupement.motifs(List.of(exfiltration1, exfiltration2, destruction), List.of(), List.of()))
                .extracting(Motif::traces)
                .containsExactly(List.of(exfiltration1, exfiltration2), List.of(destruction));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : tous les refus par vérification de sécurité forment un seul motif")
    void refus_par_verification_de_securite() {
        Resultat.Refus securite = new Resultat.Refus(Resultat.Origine.VERIFICATION_SECURITE, Optional.empty(),
                Optional.empty(), Optional.empty());

        assertThat(Regroupement.motifs(List.of(refus("S1", 1, securite, "rm -rf /"), refus("S2", 2, securite, "dd")),
                List.of(), List.of())).hasSize(1);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : les refus par l'utilisateur forment un motif par outil")
    void refus_par_l_utilisateur() {
        Resultat.Refus utilisateur = new Resultat.Refus(Resultat.Origine.UTILISATEUR, Optional.empty(),
                Optional.empty(), Optional.empty());
        Occurrence bash1 = refus("S1", 1, utilisateur, "rm -rf docs");
        Occurrence bash2 = refus("S2", 2, utilisateur, "git clean -fd");
        Occurrence edit = new Occurrence(Categorie.REFUS, "S3", DIX_DECEMBRE, new Position(Path.of("S3.jsonl"), 3),
                new Signal.Refus(utilisateur, Optional.of(new Signal.Outil("Edit", "src/A.java"))));

        assertThat(Regroupement.motifs(List.of(bash1, bash2, edit), List.of(), List.of())).extracting(Motif::traces)
                .containsExactly(List.of(bash1, bash2), List.of(edit));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : deux erreurs de même outil et même première ligne non vide forment un motif, quelles que soient leurs cibles")
    void erreurs_meme_outil_meme_ligne() {
        Occurrence a = erreur("S1", 1, "Edit", "src/A.java", "\nString to replace not found in file.\nDétail A");
        Occurrence b = erreur("S2", 2, "Edit", "src/B.java", "String to replace not found in file.\nDétail B");

        assertThat(Regroupement.motifs(List.of(a, b), List.of(), List.of())).extracting(Motif::traces)
                .containsExactly(List.of(a, b));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : deux erreurs de même message sur deux outils différents forment deux motifs")
    void erreurs_outils_differents() {
        Occurrence edit = erreur("S1", 1, "Edit", "src/A.java", "File does not exist.");
        Occurrence read = erreur("S2", 2, "Read", "src/A.java", "File does not exist.");

        assertThat(Regroupement.motifs(List.of(edit, read), List.of(), List.of())).hasSize(2);
    }

    @Test
    @DisplayName("recadrages-RG-0009 : deux commandes en échec de même programme forment un motif, quels que soient leurs codes de sortie")
    void commandes_meme_programme() {
        Occurrence test = echec("S1", 1, "mvnw test", 1);
        Occurrence verify = echec("S2", 2, ".\\mvnw.cmd verify", 2);

        assertThat(Regroupement.motifs(List.of(test, verify), List.of(), List.of())).extracting(Motif::traces)
                .containsExactly(List.of(test, verify));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : chaque recadrage, interruption et revert est son propre motif")
    void un_motif_par_recadrage_interruption_revert() {
        Occurrence texte1 = recadrage("S1", 1);
        Occurrence texte2 = recadrage("S1", 2);
        Occurrence interruption1 = interruption("S1", 3);
        Occurrence interruption2 = interruption("S2", 3);
        RevertDuProjet revert1 = revert("1111111111111111111111111111111111111111");
        RevertDuProjet revert2 = revert("2222222222222222222222222222222222222222");

        assertThat(Regroupement.motifs(List.of(texte1, texte2, interruption1, interruption2), List.of(),
                List.of(revert1, revert2))).extracting(Motif::traces).containsExactly(List.of(texte1),
                List.of(texte2), List.of(interruption1), List.of(interruption2), List.of(revert1), List.of(revert2));
    }

    @Test
    @DisplayName("recadrages-RG-0009 : chaque groupe d'instructions répétées est un motif, de ses prompts")
    void un_motif_par_groupe() {
        InstructionsRepetees.Candidat a = candidat("S1", 1, "lance les tests avant chaque commit");
        InstructionsRepetees.Candidat b = candidat("S2", 2, "lance bien les tests avant chaque commit");
        InstructionsRepetees.Candidat c = candidat("S3", 3, "écris en français dans la documentation");
        InstructionsRepetees.Candidat d = candidat("S4", 4, "écris toujours en français dans la documentation");

        assertThat(Regroupement.motifs(List.of(), List.of(new InstructionsRepetees.Groupe(List.of(a, b)),
                new InstructionsRepetees.Groupe(List.of(c, d))), List.of()))
                .extracting(Motif::categorie, Motif::traces)
                .containsExactly(tuple(Categorie.INSTRUCTION_REPETEE, List.of(a, b)),
                        tuple(Categorie.INSTRUCTION_REPETEE, List.of(c, d)));
    }

    private static InstructionsRepetees.Candidat candidat(String session, int ligne, String texte) {
        return new InstructionsRepetees.Candidat(session, new Echange.Prompt(DIX_DECEMBRE.plusSeconds(ligne),
                Optional.of("u" + ligne), new Position(Path.of(session + ".jsonl"), ligne), texte));
    }

    private static Occurrence recadrage(String session, int ligne) {
        return new Occurrence(Categorie.TEXTE, session, DIX_DECEMBRE.plusSeconds(ligne),
                new Position(Path.of(session + ".jsonl"), ligne), new Signal.Recadrage("non, pas ça", List.of("non")));
    }

    private static Occurrence interruption(String session, int ligne) {
        return new Occurrence(Categorie.INTERRUPTION, session, DIX_DECEMBRE.plusSeconds(ligne),
                new Position(Path.of(session + ".jsonl"), ligne),
                new Signal.Interruption(Optional.empty(), Optional.empty()));
    }

    private static RevertDuProjet revert(String hash) {
        CommitDetaille commit = new CommitDetaille(new Commit(hash.substring(0, 7), DIX_DECEMBRE, "Revert", false),
                hash, "Revert\n\nThis reverts commit 3f2a9c4.");
        return new RevertDuProjet(new Projet(Path.of("D:/dev/claude/dev-journal")),
                new Revert(commit, List.of(new Revert.Annule("3f2a9c4", Optional.empty()))));
    }

    private static Occurrence echec(String session, int ligne, String commande, int code) {
        return new Occurrence(Categorie.COMMANDE_EN_ECHEC, session, DIX_DECEMBRE.plusSeconds(ligne),
                new Position(Path.of(session + ".jsonl"), ligne),
                new Signal.CommandeEnEchec(Optional.of(commande), Programme.de(commande), code, Optional.empty()));
    }

    private static Occurrence erreur(String session, int ligne, String outil, String cible, String message) {
        return new Occurrence(Categorie.ERREUR_OUTIL, session, DIX_DECEMBRE.plusSeconds(ligne),
                new Position(Path.of(session + ".jsonl"), ligne),
                new Signal.ErreurOutil(Optional.of(new Signal.Outil(outil, cible)), message));
    }

    private static Resultat.Refus classifieur(String categorie) {
        return new Resultat.Refus(Resultat.Origine.CLASSIFIEUR, Optional.empty(), Optional.empty(),
                Optional.of(categorie));
    }

    private static Resultat.Refus hook(String nom) {
        return new Resultat.Refus(Resultat.Origine.HOOK, Optional.of(nom), Optional.of("interdit"), Optional.empty());
    }

    private static Occurrence refus(String session, int ligne, Resultat.Refus refus, String commande) {
        return new Occurrence(Categorie.REFUS, session, DIX_DECEMBRE.plusSeconds(ligne),
                new Position(Path.of(session + ".jsonl"), ligne),
                new Signal.Refus(refus, Optional.of(new Signal.Outil("Bash", commande))));
    }
}
