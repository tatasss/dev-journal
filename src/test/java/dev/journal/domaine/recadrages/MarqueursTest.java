package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarqueursTest {

    private final Marqueurs marqueurs = new Marqueurs(List.of("non", "pas ça", "annule", "je t'ai dit"));

    @Test
    @DisplayName("recadrages-RG-0002 : un marqueur d'un mot est trouvé n'importe où dans le prompt")
    void un_mot_n_importe_ou() {
        assertThat(marqueurs.trouves("Non, reprends")).containsExactly("non");
        assertThat(marqueurs.trouves("reprends, non")).containsExactly("non");
        assertThat(marqueurs.trouves("ce test, non, il passe")).containsExactly("non");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : un marqueur n'est trouvé que comme mot entier")
    void mot_entier() {
        assertThat(marqueurs.trouves("nonobstant le reste")).isEmpty();
        assertThat(marqueurs.trouves("il faut annuler")).isEmpty();
        assertThat(marqueurs.trouves("tu as annulé")).containsExactly("annule");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : un marqueur de plusieurs mots n'est trouvé que si ses mots se suivent")
    void mots_consecutifs() {
        assertThat(marqueurs.trouves("pas de ça")).isEmpty();
        assertThat(marqueurs.trouves("non, pas ça !")).containsExactly("non", "pas ça");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : « je t'ai dit » est trouvé dans « je t’ai dit » (apostrophe typographique)")
    void apostrophe_typographique() {
        assertThat(marqueurs.trouves("je t’ai dit de lancer les tests")).containsExactly("je t'ai dit");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : les marqueurs trouvés sont rendus sous leur forme de la liste, dans son ordre, chacun une fois")
    void forme_ordre_et_unicite() {
        assertThat(marqueurs.trouves("JE T'AI DIT : annule, annule, et NON")).containsExactly("non", "annule", "je t'ai dit");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : la liste par défaut est celle de la fiche ; une liste en configuration la remplace entièrement")
    void liste_par_defaut() {
        assertThat(Marqueurs.PAR_DEFAUT).containsExactly("non", "pas ça", "annule", "annules", "annuler", "arrête",
                "arrêtes", "arrêter", "stop", "stoppe", "stopper", "je t'ai dit", "j'ai dit", "pourquoi as-tu",
                "tu n'as pas", "reviens", "remets", "faux", "erreur");
        assertThat(new Marqueurs(Marqueurs.PAR_DEFAUT).trouves("pourquoi as-tu supprimé ça ? reviens"))
                .containsExactly("pourquoi as-tu", "reviens");
        assertThat(new Marqueurs(List.of("bof")).trouves("non, bof")).containsExactly("bof");
    }

    @Test
    @DisplayName("recadrages-RG-0002 : un prompt sans marqueur n'a aucun marqueur trouvé")
    void sans_marqueur() {
        assertThat(marqueurs.trouves("ajoute le relevé")).isEmpty();
    }
}
