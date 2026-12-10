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
    @DisplayName("recadrages-RG-0015 : Authorization: Bearer <jeton> masque le jeton")
    void bearer() {
        assertThat(Masquage.masquer("-H \"Authorization: Bearer abc.def\" https://exemple.invalid").texte())
                .isEqualTo("-H \"Authorization: Bearer [secret masqué] https://exemple.invalid");
    }
}
