package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContexteTest {

    private static final Instant DIX_DECEMBRE = Instant.parse("2026-12-10T09:00:00Z");
    private static final Path FICHIER = Path.of("S1.jsonl");

    @Test
    @DisplayName("recadrages-RG-0010 : un recadrage cite la dernière réponse de Claude qui le précède dans la session, même avant le prompt précédent")
    void derniere_reponse() {
        JournalSession journal = journal(
                prompt(1, "renomme la classe Semaine"),
                reponse(2, "J'ai renommé la classe en SemaineForfait."),
                prompt(3, "et le test ?"),
                prompt(4, "non, garde le nom Semaine"));

        assertThat(Contexte.de(journal, new Position(FICHIER, 4), 10).reponse())
                .contains("J'ai renommé la classe en SemaineForfait.");
    }

    @Test
    @DisplayName("recadrages-RG-0010 : sans réponse avant lui, un recadrage n'en cite pas")
    void sans_reponse() {
        JournalSession journal = journal(prompt(1, "renomme la classe Semaine"), prompt(2, "non, pas ça"),
                reponse(3, "Bien compris."));

        assertThat(Contexte.de(journal, new Position(FICHIER, 2), 10).reponse()).isEmpty();
    }

    @Test
    @DisplayName("recadrages-RG-0010 : une réponse en tête du journal est citée (recadrages-TECH-04)")
    void reponse_en_tete() {
        JournalSession journal = journal(reponse(1, "Je reprends."), prompt(2, "non, pas ça"));

        assertThat(Contexte.de(journal, new Position(FICHIER, 2), 10).reponse()).contains("Je reprends.");
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un outil appelé en tête du journal est cité (recadrages-TECH-04)")
    void outil_en_tete() {
        JournalSession journal = journal(appel(1, "Read", "a"), prompt(2, "non, pas ça"));

        assertThat(Contexte.de(journal, new Position(FICHIER, 2), 10).outils())
                .containsExactly(new Signal.Outil("Read", "a"));
    }

    @Test
    @DisplayName("recadrages-RG-0010 : un recadrage cite les outils appelés depuis le prompt humain précédent, dans l'ordre")
    void outils_depuis_le_prompt_precedent() {
        JournalSession journal = journal(
                appel(1, "Read", "src/Ancien.java"),
                prompt(2, "renomme la classe Semaine"),
                appel(3, "Edit", "src/Semaine.java"),
                appel(4, "Bash", "mvnw test"),
                reponse(5, "J'ai renommé la classe en SemaineForfait."),
                prompt(6, "non, garde le nom Semaine"));

        Contexte contexte = Contexte.de(journal, new Position(FICHIER, 6), 10);

        assertThat(contexte.outils()).containsExactly(new Signal.Outil("Edit", "src/Semaine.java"),
                new Signal.Outil("Bash", "mvnw test"));
        assertThat(contexte.nombreOutils()).isEqualTo(2);
    }

    @Test
    @DisplayName("recadrages-RG-0010 : au-delà de la limite, seuls les derniers outils sont cités, avec le nombre total")
    void limite_des_outils() {
        JournalSession journal = journal(prompt(1, "range tout"), appel(2, "Read", "a"), appel(3, "Read", "b"),
                appel(4, "Read", "c"), appel(5, "Read", "d"), prompt(6, "non, arrête"));

        Contexte contexte = Contexte.de(journal, new Position(FICHIER, 6), 3);

        assertThat(contexte.outils()).extracting(outil -> outil.cible().orElseThrow()).containsExactly("b", "c", "d");
        assertThat(contexte.nombreOutils()).isEqualTo(4);
    }

    @Test
    @DisplayName("recadrages-RG-0010 : une interruption cite la réponse et les outils qui la précèdent, et le prompt rattaché")
    void interruption() {
        JournalSession journal = journal(
                prompt(1, "renomme la classe Semaine"),
                reponse(2, "Je renomme la classe."),
                appel(3, "Edit", "src/Semaine.java"),
                new Echange.Interruption(DIX_DECEMBRE.plusSeconds(4), Optional.empty(), new Position(FICHIER, 4)),
                prompt(5, "garde le nom Semaine"));
        Occurrence interruption = new Detection(new Marqueurs(Marqueurs.PAR_DEFAUT))
                .occurrences(journal, Reprises.de(List.of(journal))).stream()
                .filter(occurrence -> occurrence.categorie() == Categorie.INTERRUPTION).findFirst().orElseThrow();

        Contexte contexte = Contexte.de(journal, interruption.position(), 10);

        assertThat(contexte.reponse()).contains("Je renomme la classe.");
        assertThat(contexte.outils()).containsExactly(new Signal.Outil("Edit", "src/Semaine.java"));
        assertThat(((Signal.Interruption) interruption.signal()).prompt()).contains("garde le nom Semaine");
    }

    private static Echange.AppelOutil appel(int ligne, String outil, String cible) {
        return new Echange.AppelOutil(DIX_DECEMBRE.plusSeconds(ligne), Optional.empty(), new Position(FICHIER, ligne),
                "t" + ligne, outil, cible);
    }

    private static Echange.Prompt prompt(int ligne, String texte) {
        return new Echange.Prompt(DIX_DECEMBRE.plusSeconds(ligne), Optional.empty(), new Position(FICHIER, ligne),
                texte);
    }

    private static Echange.Reponse reponse(int ligne, String texte) {
        return new Echange.Reponse(DIX_DECEMBRE.plusSeconds(ligne), Optional.empty(), new Position(FICHIER, ligne),
                texte);
    }

    private static JournalSession journal(Echange... echanges) {
        return new JournalSession("S1", Optional.empty(), List.of(echanges), Set.of(), 0);
    }
}
