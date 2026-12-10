package dev.journal.domaine.recadrages;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProgrammeTest {

    @Test
    @DisplayName("recadrages-RG-0014 : le premier mot de la commande est le programme")
    void premier_mot() {
        assertThat(Programme.de("mvnw test -Dtest=X")).isEqualTo("mvnw");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : le chemin et l'extension .cmd, .exe, .bat, .ps1, .sh sont retirés ; une autre extension est gardée")
    void chemin_et_extension() {
        assertThat(Programme.de(".\\mvnw.cmd test")).isEqualTo("mvnw");
        assertThat(Programme.de("./mvnw verify")).isEqualTo("mvnw");
        assertThat(Programme.de("C:\\outils\\node.exe x.js")).isEqualTo("node");
        assertThat(Programme.de("build.bat")).isEqualTo("build");
        assertThat(Programme.de("./scripts/verifier.ps1")).isEqualTo("verifier");
        assertThat(Programme.de("/usr/local/bin/deployer.sh prod")).isEqualTo("deployer");
        assertThat(Programme.de("./script.py --vite")).isEqualTo("script.py");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : la casse est gardée")
    void casse_gardee() {
        assertThat(Programme.de("Get-ChildItem -Recurse")).isEqualTo("Get-ChildItem");
        assertThat(Programme.de(".\\MVNW.CMD test")).isEqualTo("MVNW");
    }

    @Test
    @DisplayName("recadrages-RG-0014 : un premier mot entre guillemets est lu sans ses guillemets")
    void premier_mot_entre_guillemets() {
        assertThat(Programme.de("\"C:\\Program Files\\x\\y.exe\" --version")).isEqualTo("y");
    }
}
