package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MasquageTest {

    @Test
    @DisplayName("recadrages-RG-0015 : la valeur après password=, password: ou password est masquée")
    void apres_password() {
        assertThat(Masquage.masquer("password=azerty123").texte()).isEqualTo("password=[secret masqué]");
        assertThat(Masquage.masquer("password: azerty123 ok").texte()).isEqualTo("password: [secret masqué] ok");
        assertThat(Masquage.masquer("le password azerty123").texte()).isEqualTo("le password [secret masqué]");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : une valeur entre guillemets qui contient des espaces est masquée entière (recadrages-TECH-08)")
    void valeur_entre_guillemets() {
        assertThat(Masquage.masquer("password=\"ma phrase secrète\" ensuite").texte())
                .doesNotContain("phrase").doesNotContain("secrète");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : une valeur entre guillemets est masquée guillemets compris, jusqu'au guillemet fermant (recadrages-TECH-08)")
    void valeur_entre_guillemets_exacte() {
        assertThat(Masquage.masquer("non, prends password=\"ma phrase secrète\" à la place").texte())
                .isEqualTo("non, prends password=[secret masqué] à la place");
        assertThat(Masquage.masquer("token: 'a b c', suite").texte()).isEqualTo("token: [secret masqué], suite");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : sans guillemet fermant, la valeur est masquée jusqu'à la fin de la ligne (recadrages-TECH-08)")
    void valeur_sans_guillemet_fermant() {
        assertThat(Masquage.masquer("secret=\"ma phrase\nligne suivante").texte())
                .isEqualTo("secret=[secret masqué]\nligne suivante");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : mot de passe, token, secret, api_key, apikey, authorization déclenchent le même masquage, sans tenir compte de la casse")
    void autres_noms() {
        assertThat(Masquage.masquer("Mot de passe : azerty").texte()).isEqualTo("Mot de passe : [secret masqué]");
        assertThat(Masquage.masquer("TOKEN=abc").texte()).isEqualTo("TOKEN=[secret masqué]");
        assertThat(Masquage.masquer("secret: abc").texte()).isEqualTo("secret: [secret masqué]");
        assertThat(Masquage.masquer("api_key=abc").texte()).isEqualTo("api_key=[secret masqué]");
        assertThat(Masquage.masquer("ApiKey abc").texte()).isEqualTo("ApiKey [secret masqué]");
        assertThat(Masquage.masquer("authorization: abc").texte()).isEqualTo("authorization: [secret masqué]");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : un jeton commençant par sk-, ghp_, gho_, github_pat_, xox ou AKIA est masqué entier")
    void jetons_de_forme_connue() {
        assertThat(Masquage.masquer("non, utilise la clé sk-test-0000aaaa1111bbbb à la place").texte())
                .isEqualTo("non, utilise la clé [secret masqué] à la place");
        for (String jeton : new String[] {"ghp_abc123", "gho_abc123", "github_pat_11AB_cd", "xoxb-123-abc",
                "AKIAABCDEF"}) {
            assertThat(Masquage.masquer("jeton " + jeton + ".").texte()).isEqualTo("jeton [secret masqué].");
        }
    }

    @Test
    @DisplayName("recadrages-RG-0015 : une suite de 32 caractères lettres, chiffres, -, _ mêlant lettres et chiffres est masquée")
    void suite_de_32() {
        String suite = "a1b2c3d4-e5f6_a7b8c9d0e1f2a3b4c5";

        assertThat(suite).hasSize(32);
        assertThat(Masquage.masquer("clé " + suite + " fin").texte()).isEqualTo("clé [secret masqué] fin");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : une suite de 31 caractères ne l'est pas")
    void suite_de_31() {
        String suite = "a1b2c3d4-e5f6_a7b8c9d0e1f2a3b4c";

        assertThat(suite).hasSize(31);
        assertThat(Masquage.masquer("clé " + suite + " fin").texte()).isEqualTo("clé " + suite + " fin");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : une suite de 40 lettres sans chiffre ne l'est pas")
    void quarante_lettres() {
        String suite = "abcdefghij".repeat(4);

        assertThat(Masquage.masquer(suite).texte()).isEqualTo(suite);
    }

    @Test
    @DisplayName("recadrages-RG-0015 : un texte sans secret est rendu tel quel")
    void sans_secret() {
        Masquage masquage = Masquage.masquer("non, garde le nom Semaine dans src/main/java/Semaine.java");

        assertThat(masquage.texte()).isEqualTo("non, garde le nom Semaine dans src/main/java/Semaine.java");
        assertThat(masquage.masquages()).isZero();
    }

    @Test
    @DisplayName("recadrages-RG-0015 : chaque masquage est compté")
    void masquages_comptes() {
        assertThat(Masquage.masquer("password=a token=b ghp_abc a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6").masquages())
                .isEqualTo(4);
    }

    @Test
    @DisplayName("recadrages-RG-0015 : un JWT (trois blocs base64 séparés par des points, le premier commençant par eyJ) est masqué")
    void jwt() {
        assertThat(Masquage.masquer("jeton eyJhbGciOi.eyJzdWIiOi.c2lnbmF0dXJl fin").texte())
                .isEqualTo("jeton [secret masqué] fin");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : un JWT encodé en base64 standard (+, /, =) est masqué entier")
    void jwt_base64_standard() {
        assertThat(Masquage.masquer("jeton eyJhb+Gci/Oi.eyJz=.c2ln/bmF+0dXJl= fin").texte())
                .isEqualTo("jeton [secret masqué] fin");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : trois blocs séparés par des points sans eyJ (nom de package, numéro de version) ne sont pas masqués")
    void faux_jwt() {
        assertThat(Masquage.masquer("dev.journal.domaine en v1.2.3").texte()).isEqualTo("dev.journal.domaine en v1.2.3");
    }

    @Test
    @DisplayName("recadrages-RG-0015 : Authorization: Bearer <jeton> masque le jeton")
    void bearer() {
        assertThat(Masquage.masquer("-H \"Authorization: Bearer abc.def\" https://exemple.invalid").texte())
                .isEqualTo("-H \"Authorization: Bearer [secret masqué] https://exemple.invalid");
    }
}
