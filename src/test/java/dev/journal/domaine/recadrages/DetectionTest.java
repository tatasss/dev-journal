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

    private static Echange.Prompt prompt(String uuid, int secondes, String texte) {
        return new Echange.Prompt(DIX_DECEMBRE.plusSeconds(secondes), Optional.of(uuid),
                new Position(Path.of("s.jsonl"), secondes + 1), texte);
    }

    private static JournalSession journal(String id, Set<String> issueDe, Echange... echanges) {
        return new JournalSession(id, Optional.empty(), List.of(echanges), issueDe, 0);
    }
}
