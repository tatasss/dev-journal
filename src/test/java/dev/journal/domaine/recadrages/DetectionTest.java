package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DetectionTest {

    private static final Instant DIX_DECEMBRE = Instant.parse("2026-12-10T09:00:00Z");

    private final Detection detection = new Detection(new Marqueurs(Marqueurs.PAR_DEFAUT));

    @Test
    @DisplayName("recadrages-RG-0002 : le premier prompt humain d'une session qui ne recopie rien n'est jamais un recadrage")
    void premier_prompt_jamais_recadrage() {
        Echange.Prompt premier = prompt("u-1", 0, "non, recommence le cadrage");
        Echange.Prompt second = prompt("u-2", 60, "non, pas ça");
        JournalSession a = journal("A", Set.of(), premier, second);

        List<Occurrence> occurrences = detection.occurrences(a, Reprises.de(List.of(a)));

        assertThat(occurrences).containsExactly(new Occurrence(Categorie.TEXTE, "A", second.horodatage(),
                second.position(), new Signal.Recadrage(second.texte(), List.of("non", "pas ça"))));
    }

    @Test
    @DisplayName("recadrages-RG-0002 : le premier prompt propre à une session qui recopie une autre session peut être un recadrage")
    void session_qui_recopie() {
        Echange.Reponse reponse = new Echange.Reponse(DIX_DECEMBRE, Optional.of("r-1"), new Position(Path.of("a.jsonl"), 3),
                "Le cache est en place.");
        Echange.Reponse copie = new Echange.Reponse(DIX_DECEMBRE, Optional.of("r-1"), new Position(Path.of("b.jsonl"), 1),
                "Le cache est en place.");
        Echange.Prompt premierDeB = prompt("u-9", 600, "non, pas ça");
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "ajoute un cache"), reponse);
        JournalSession b = journal("B", Set.of("A"), copie, premierDeB);

        List<Occurrence> occurrences = detection.occurrences(b, Reprises.de(List.of(a, b)));

        assertThat(occurrences).extracting(Occurrence::position).containsExactly(premierDeB.position());
    }

    @Test
    @DisplayName("recadrages-RG-0007 : une occurrence dont l'entrée est recopiée n'est relevée que dans la session d'origine, avec sa position")
    void recadrage_recopie() {
        Echange.Prompt recadrage = prompt("u-2", 60, "non, pas ça");
        Echange.Prompt copie = new Echange.Prompt(recadrage.horodatage(), recadrage.idEntree(),
                new Position(Path.of("b.jsonl"), 2), recadrage.texte());
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "ajoute un cache"), recadrage);
        JournalSession b = journal("B", Set.of("A"), prompt("u-1", 0, "ajoute un cache"), copie);
        Reprises reprises = Reprises.de(List.of(a, b));

        assertThat(detection.occurrences(a, reprises)).extracting(Occurrence::position)
                .containsExactly(recadrage.position());
        assertThat(detection.occurrences(b, reprises)).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0007 : deux prompts de même texte et d'identifiants différents sont deux occurrences (vrais renvois)")
    void vrais_renvois() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "ajoute un cache"), prompt("u-2", 60, "non, pas ça"),
                prompt("u-3", 120, "non, pas ça"));

        assertThat(detection.occurrences(a, Reprises.de(List.of(a)))).hasSize(2);
    }

    @Test
    @DisplayName("recadrages-RG-0003 : une interruption après un appel d'outil interrompu indique cet outil et sa cible")
    void interruption_pendant_un_outil() {
        Echange.AppelOutil appel = appel("a-1", 60, "toolu_1", "mvnw verify");
        Echange.Interruption interruption = interruption("i-1", 120);
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "lance le build"), appel, interruption);

        assertThat(interruptions(a)).containsExactly(new Occurrence(Categorie.INTERRUPTION, "A",
                interruption.horodatage(), interruption.position(),
                new Signal.Interruption(Optional.of(new Signal.Outil("Bash", "mvnw verify")), Optional.empty())));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : une interruption après une réponse, sans outil en cours, indique « réponse en cours »")
    void interruption_pendant_une_reponse() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "lance le build"),
                appel("a-1", 60, "toolu_1", "mvnw verify"), resultat("r-1", 90, "toolu_1", new Resultat.Reussi()),
                reponse("a-2", 100, "Le build passe. Je regarde maintenant"), interruption("i-1", 120));

        assertThat(interruptions(a)).extracting(Occurrence::signal)
                .containsExactly(new Signal.Interruption(Optional.empty(), Optional.empty()));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : une commande interrompue est relevée comme interruption, une seule fois, même si une interruption textuelle la suit")
    void commande_interrompue() {
        Echange.ResultatOutil arretee = resultat("r-1", 90, "toolu_1", new Resultat.Interrompu());
        JournalSession seule = journal("A", Set.of(), prompt("u-1", 0, "lance le build"),
                appel("a-1", 60, "toolu_1", "mvnw verify"), arretee);
        JournalSession suivie = journal("B", Set.of(), prompt("u-1", 0, "lance le build"),
                appel("a-1", 60, "toolu_1", "mvnw verify"), arretee, interruption("i-1", 120));

        Signal.Interruption pendantLeBuild =
                new Signal.Interruption(Optional.of(new Signal.Outil("Bash", "mvnw verify")), Optional.empty());
        assertThat(interruptions(seule)).containsExactly(new Occurrence(Categorie.INTERRUPTION, "A",
                arretee.horodatage(), arretee.position(), pendantLeBuild));
        assertThat(interruptions(suivie)).extracting(Occurrence::signal).containsExactly(pendantLeBuild);
    }

    @Test
    @DisplayName("recadrages-RG-0003 : le prompt rattaché est le premier prompt humain qui suit l'interruption dans la session")
    void prompt_rattache() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "lance le build"),
                reponse("a-1", 60, "Je lance"), interruption("i-1", 120), prompt("u-2", 180, "attends, d'abord les tests"),
                prompt("u-3", 240, "puis le build"));

        assertThat(interruptions(a)).extracting(Occurrence::signal)
                .containsExactly(new Signal.Interruption(Optional.empty(), Optional.of("attends, d'abord les tests")));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : un prompt qui suit une seconde interruption est rattaché à la seconde, pas à la première")
    void seconde_interruption() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "lance le build"), interruption("i-1", 60),
                reponse("a-1", 90, "Je reprends"), interruption("i-2", 120), prompt("u-2", 180, "stop, on change"));

        assertThat(interruptions(a)).extracting(occurrence -> ((Signal.Interruption) occurrence.signal()).prompt())
                .containsExactly(Optional.empty(), Optional.of("stop, on change"));
    }

    @Test
    @DisplayName("recadrages-RG-0003 : sans prompt humain ensuite, aucun prompt n'est rattaché")
    void sans_prompt_ensuite() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "lance le build"), interruption("i-1", 60),
                reponse("a-1", 90, "D'accord"));

        assertThat(interruptions(a)).extracting(occurrence -> ((Signal.Interruption) occurrence.signal()).prompt())
                .containsExactly(Optional.empty());
    }

    @Test
    @DisplayName("recadrages-RG-0002 : un prompt rattaché à une interruption n'est pas un recadrage, même s'il contient un marqueur")
    void prompt_rattache_pas_un_recadrage() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "lance le build"), interruption("i-1", 60),
                prompt("u-2", 120, "non, pas ça : d'abord les tests"));

        assertThat(detection.occurrences(a, Reprises.de(List.of(a)))).extracting(Occurrence::categorie)
                .containsExactly(Categorie.INTERRUPTION);
    }

    @Test
    @DisplayName("recadrages-RG-0004 : la cible du refus est celle de l'appel d'outil refusé")
    void cible_du_refus() {
        Resultat.Refus parLeHook = new Resultat.Refus(Resultat.Origine.HOOK, Optional.of("bloquer-git"),
                Optional.of("reset interdit"), Optional.empty());
        Echange.ResultatOutil refuse = resultat("r-1", 61, "toolu_1", parLeHook);
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "nettoie"),
                appel("a-1", 60, "toolu_1", "git reset --hard"), refuse);

        assertThat(detection.occurrences(a, Reprises.de(List.of(a)))).containsExactly(new Occurrence(Categorie.REFUS,
                "A", refuse.horodatage(), refuse.position(),
                new Signal.Refus(parLeHook, Optional.of(new Signal.Outil("Bash", "git reset --hard")))));
    }

    @Test
    @DisplayName("recadrages-RG-0005 : une erreur d'outil est relevée avec l'outil, sa cible et le message")
    void erreur_d_outil() {
        Echange.AppelOutil modification = new Echange.AppelOutil(DIX_DECEMBRE.plusSeconds(60), Optional.of("a-1"),
                new Position(Path.of("s.jsonl"), 61), "toolu_1", "Edit", "src/A.java");
        Echange.ResultatOutil echec = resultat("r-1", 61, "toolu_1", new Resultat.Erreur("texte introuvable"));
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "corrige A"), modification, echec);

        assertThat(detection.occurrences(a, Reprises.de(List.of(a)))).containsExactly(new Occurrence(
                Categorie.ERREUR_OUTIL, "A", echec.horodatage(), echec.position(),
                new Signal.ErreurOutil(Optional.of(new Signal.Outil("Edit", "src/A.java")), "texte introuvable")));
    }

    @Test
    @DisplayName("recadrages-RG-0014 : une commande en échec est relevée avec la commande, son programme, le code de sortie et la première ligne de sortie")
    void commande_en_echec() {
        Echange.ResultatOutil echec = resultat("r-1", 90, "toolu_1",
                new Resultat.EchecCommande(128, Optional.of("fatal: not a git repository")));
        JournalSession a = journal("A", Set.of(), prompt("u-1", 0, "regarde le dépôt"),
                appel("a-1", 60, "toolu_1", "cd src && git status"), echec);

        assertThat(detection.occurrences(a, Reprises.de(List.of(a)))).containsExactly(new Occurrence(
                Categorie.COMMANDE_EN_ECHEC, "A", echec.horodatage(), echec.position(),
                new Signal.CommandeEnEchec(Optional.of("cd src && git status"), "git", 128,
                        Optional.of("fatal: not a git repository"))));
    }

    private List<Occurrence> interruptions(JournalSession journal) {
        return detection.occurrences(journal, Reprises.de(List.of(journal))).stream()
                .filter(occurrence -> occurrence.categorie() == Categorie.INTERRUPTION).toList();
    }

    private static Echange.AppelOutil appel(String uuid, int secondes, String id, String commande) {
        return new Echange.AppelOutil(DIX_DECEMBRE.plusSeconds(secondes), Optional.of(uuid),
                new Position(Path.of("s.jsonl"), secondes + 1), id, "Bash", commande);
    }

    private static Echange.ResultatOutil resultat(String uuid, int secondes, String idAppel, Resultat resultat) {
        return new Echange.ResultatOutil(DIX_DECEMBRE.plusSeconds(secondes), Optional.of(uuid),
                new Position(Path.of("s.jsonl"), secondes + 1), idAppel, resultat);
    }

    private static Echange.Reponse reponse(String uuid, int secondes, String texte) {
        return new Echange.Reponse(DIX_DECEMBRE.plusSeconds(secondes), Optional.of(uuid),
                new Position(Path.of("s.jsonl"), secondes + 1), texte);
    }

    private static Echange.Interruption interruption(String uuid, int secondes) {
        return new Echange.Interruption(DIX_DECEMBRE.plusSeconds(secondes), Optional.of(uuid),
                new Position(Path.of("s.jsonl"), secondes + 1));
    }

    private static Echange.Prompt prompt(String uuid, int secondes, String texte) {
        return new Echange.Prompt(DIX_DECEMBRE.plusSeconds(secondes), Optional.of(uuid),
                new Position(Path.of("s.jsonl"), secondes + 1), texte);
    }

    private static JournalSession journal(String id, Set<String> issueDe, Echange... echanges) {
        return new JournalSession(id, Optional.empty(), List.of(echanges), issueDe, 0);
    }
}
