package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReprisesTest {

    private static final Instant DIX_DECEMBRE = Instant.parse("2026-12-10T09:00:00Z");

    @Test
    @DisplayName("recadrages-RG-0007 : l'origine d'un identifiant présent dans une seule session est cette session")
    void entree_d_une_seule_session() {
        Echange.Prompt prompt = prompt("u-1", DIX_DECEMBRE, "a.jsonl");
        JournalSession a = journal("A", Set.of(), prompt);

        assertThat(Reprises.de(List.of(a)).propre(a, prompt)).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0007 : l'origine suit la règle de rapportHebdo-RG-0013 : le lien d'abord, puis l'entrée la plus ancienne")
    void meme_regle_que_rapport_hebdo() {
        Echange.Prompt original = prompt("u-1", DIX_DECEMBRE, "a.jsonl");
        Echange.Prompt copie = prompt("u-1", DIX_DECEMBRE, "b.jsonl");
        // B est plus ancienne que A, mais B est issue de A : le lien l'emporte.
        JournalSession a = journal("A", Set.of(), original);
        JournalSession b = journal("B", Set.of("A"), prompt("u-0", DIX_DECEMBRE.minusSeconds(3600), "b.jsonl"), copie);
        Reprises avecLien = Reprises.de(List.of(b, a));

        assertThat(avecLien.propre(a, original)).isTrue();
        assertThat(avecLien.propre(b, copie)).isFalse();

        // Sans lien, la session dont l'entrée la plus ancienne est la plus ancienne est l'origine.
        JournalSession bSansLien = journal("B", Set.of(), prompt("u-0", DIX_DECEMBRE.minusSeconds(3600), "b.jsonl"), copie);
        Reprises sansLien = Reprises.de(List.of(a, bSansLien));

        assertThat(sansLien.propre(a, original)).isFalse();
        assertThat(sansLien.propre(bSansLien, copie)).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0007 : un échange sans identifiant n'est jamais dédoublonné")
    void sans_identifiant() {
        Echange.Prompt dansA = new Echange.Prompt(DIX_DECEMBRE, Optional.empty(), new Position(Path.of("a.jsonl"), 1), "texte");
        Echange.Prompt dansB = new Echange.Prompt(DIX_DECEMBRE, Optional.empty(), new Position(Path.of("b.jsonl"), 1), "texte");
        JournalSession a = journal("A", Set.of(), dansA);
        JournalSession b = journal("B", Set.of("A"), dansB);
        Reprises reprises = Reprises.de(List.of(a, b));

        assertThat(reprises.propre(a, dansA)).isTrue();
        assertThat(reprises.propre(b, dansB)).isTrue();
    }

    @Test
    @DisplayName("recadrages-RG-0007 : une session recopie si au moins une de ses entrées a pour origine une autre session ; sinon, elle ne recopie rien")
    void recopie() {
        JournalSession a = journal("A", Set.of(), prompt("u-1", DIX_DECEMBRE, "a.jsonl"));
        JournalSession b = journal("B", Set.of("A"), prompt("u-1", DIX_DECEMBRE, "b.jsonl"),
                prompt("u-2", DIX_DECEMBRE.plusSeconds(60), "b.jsonl"));
        JournalSession c = journal("C", Set.of(), prompt("u-3", DIX_DECEMBRE, "c.jsonl"));
        Reprises reprises = Reprises.de(List.of(a, b, c));

        assertThat(reprises.recopie(b)).isTrue();
        assertThat(reprises.recopie(a)).isFalse();
        assertThat(reprises.recopie(c)).isFalse();
    }

    private static Echange.Prompt prompt(String uuid, Instant horodatage, String fichier) {
        return new Echange.Prompt(horodatage, Optional.of(uuid), new Position(Path.of(fichier), 1), "texte");
    }

    private static JournalSession journal(String id, Set<String> issueDe, Echange... echanges) {
        return new JournalSession(id, Optional.empty(), List.of(echanges), issueDe, 0);
    }
}
