# conformite — tests unitaires

**Statut :** validée

Fiche : [features/conformite.md](../features/conformite.md) ·
cadrage technique : [tech/conformite.md](../tech/conformite.md)

Les sections sont dans l'ordre d'implémentation prévu : d'abord ce qu'il faut
pour qu'un bilan vide traverse toute la pile (période, fichier, commande,
lecture, portée, taux), avec le rattachement des worktrees ; puis la lecture
des commandes (texte actif, lancements de tests, commits de session,
recopies) ; puis les contrôles du plus simple au plus riche (C5, C6, C4, C2,
C3, C1) ; enfin le contexte des écarts. Les tests portent sur les règles
internes ; les CA sont couverts par les scénarios. Tous les jeux de test sont
synthétiques (règle 12) : commandes, chemins et messages inventés.

Code réutilisé ou touché par ajout (D-0028) : les tests existants de
`LectureJournal`, `JsonlSourceJournaux`, `GitCliHistorique`,
`FichiersDepotReleves`, `ConfigurationProperties`, `NombreDeSemaines`,
`Masquage` et `Texte` ne changent pas et restent verts. Seuls les nouveaux
comportements sont listés ici.

Scénarios : aucun manquant relevé. Un ajout a déjà été fait à l'étape 3 :
rapportHebdo-RG-0002-CA-04 dans `rapportHebdo.feature`.

## rapportHebdo-RG-0002 — Projet ciblé (worktree, rouverte par conformite)

Racine du dépôt (`GitCliHistorique.racineDepot`, dépôt temporaire réel) :

- un répertoire du dépôt principal donne la racine du dépôt principal, comme avant
- la racine d'un worktree créé par `git worktree add` donne la racine du dépôt principal
- un sous-répertoire d'un worktree donne la racine du dépôt principal
- un worktree placé hors du dossier du dépôt principal donne aussi la racine du dépôt principal
- un répertoire hors de tout dépôt ne donne aucune racine, comme avant

Rattachement (`RattachementProjet`, port simulé) :

- deux sessions, l'une dans le dépôt et l'autre dans un de ses worktrees, ont le même projet

## conformite-RG-0001 — Période et sessions analysées

Sessions de la période (`SessionsDeLaPeriode`) :

- une session avec un prompt humain propre dans la période est analysée
- une session dont aucun prompt humain n'est dans la période n'est pas analysée, même avec des commandes dans la période
- une session dont les seuls prompts de la période sont recopiés d'une autre n'est pas analysée
- le plus ancien prompt humain est le plus ancien des sessions analysées, même s'il précède la période ; absent sans session analysée
- le nombre de projets compte les projets distincts des sessions analysées

Occasions et semaines (`CalculDuBilan`, D-0029) :

- une occasion datée hors de la période n'est pas comptée, même dans une session analysée
- une occasion est comptée dans la semaine qui contient sa date ; une occasion à l'heure exacte de fin de semaine est dans la semaine suivante
- les lignes ignorées sont la somme de celles des sessions examinées — *D-0029*

Période désignée et chiffres de lecture (`ProduireBilan`) :

- sans semaine désignée, la période se termine par la dernière semaine complète (horloge injectée)
- une date désignée qui n'est pas une fin de semaine est ramenée à la fin de sa semaine
- le bilan reçoit sessions et projets analysés, plus ancien prompt et fichiers illisibles (ajouté en route ; lignes ignorées passées dans `CalculDuBilan`, D-0029)

Commande (`CommandeConformite`) :

- `--semaines` illisible ne fait pas échouer la commande : le bilan est produit sur 4 semaines, avertissement affiché

## conformite-RG-0014 — Fichier du bilan

Dépôt (`FichiersDepotReleves` avec sous-dossier) :

- avec le sous-dossier `_conformite`, le bilan est écrit dans `rapports/_conformite/AAAA-MM-JJ-<N>s.md`, chemin rendu
- le constructeur sans sous-dossier écrit toujours dans `_recadrages`
- les bilans listés et supprimés sont ceux de `_conformite`, jamais ceux de `_recadrages`

Conservation (`ProduireBilan`) :

- un bilan dont la fin est strictement antérieure à aujourd'hui moins la durée est supprimé ; égal à la limite, il est gardé
- le bilan qui vient d'être produit n'est jamais supprimé
- le résultat rend le nombre de bilans supprimés et non supprimés
- sans semaine désignée, le résultat rend le fichier du bilan produit — *ajouté en revue technique (conformite-TECH-06)*

Bilan (`Bilan`) et mise en forme (`MarkdownBilan`) :

- le fichier commence par le titre puis le mode d'emploi, puis le tableau de synthèse, puis une section par contrôle
- le mode d'emploi donne la période, les sessions et projets analysés, le plus ancien prompt, les lignes ignorées, les fichiers illisibles et le nombre de masquages
- le mode d'emploi définit chaque contrôle avec ses réglages en vigueur (ceux de la configuration, pas les défauts) et les projets où il s'applique, « tous » pour C5 et C6 sans exclusion, « aucun » pour un contrôle activé nulle part
- le bilan reçoit la portée réglée, pour le mode d'emploi (`ProduireBilan`, ajouté en route)
- le bilan reçoit les réglages des contrôles, pour le mode d'emploi (`ProduireBilan`) — *ajouté en route*
- le mode d'emploi avertit que la détection est mécanique, et que C2 compte un build rouge à cause des scénarios
- le mode d'emploi explique la lecture d'une case du tableau
- le tableau a une ligne par contrôle, de C1 à C6, une colonne par semaine dans l'ordre chronologique et une colonne période
- une case donne taux, écarts et occasions ; les indéterminées entre parenthèses seulement si non nulles
- une case sans occasion déterminée porte « sans occasion »
- chaque section de contrôle donne ses chiffres par semaine et sur la période
- un contrôle sans écart porte « Écarts : aucun »
- les nombres sont groupés à la française et accordés au singulier (« 1 écart », « 1 bilan supprimé »)

Commande (`CommandeConformite`, `Assemblage`) :

- l'écran affiche les avertissements, puis les bilans supprimés, puis le chemin du bilan en dernière ligne
- sans bilan supprimé, rien n'est affiché à ce sujet
- chaque réglage de `config.properties` atteint son contrôle : le mode d'emploi du bilan produit le donne (`CommandeConformite`, `Assemblage`) — *ajouté en revue technique (conformite-TECH-09)*

## conformite-RG-0015 — Lancement

- le lancement programmé n'écrit rien dans `_conformite` (`LancementProgramme` inchangé ; test de `CommandeProgramme`)

## conformite-RG-0016 — Tolérance au format

Lecture (`JsonlSourceConformite`, `LectureDetails`) :

- un fichier est lu une seule fois et donne à la fois le journal et le détail des appels
- le journal lu est identique à celui que donne `JsonlSourceJournaux` sur le même fichier
- les lignes ignorées et les fichiers illisibles sont comptés comme par `JsonlSourceJournaux`
- un `toolUseResult` qui n'est pas un objet (texte) est sans effet sur le détail
- `bashEditDiff.files[].filePath` donne les fichiers modifiés par la commande (ajouté en route : cas nominal)
- un champ `bashEditDiff` sans `files` lisible ne donne aucun fichier modifié
- une notification de tâche sans `tool-use-id` ou sans statut est ignorée
- une entrée `assistant` sans `gitBranch` donne une branche inconnue
- un chemin relatif de `bashEditDiff` est résolu sur le `cwd` de l'entrée du résultat — *ajouté en revue technique (conformite-TECH-04)*

Informations manquantes :

- une commande de commit sans branche connue est une occasion indéterminée de C4
- un appel de lancement sans résultat a une issue inconnue
- un projet sans dépôt git n'a aucune occasion de C3 et aucun commit de session
- sans dépôt, les commandes de commit ne donnent aucun commit de session (`CommitsDeSession`) — *D-0029*

## conformite-RG-0002 — Contrôles appliqués à un projet

Portée (`Portee`) :

- sans réglage, C5 et C6 s'appliquent à tout projet, C1 à C4 à aucun
- un contrôle C1 à C4 activé pour un projet s'y applique, pas aux autres
- un contrôle désactivé pour un projet ne s'y applique pas, même activé pour lui (la désactivation l'emporte)
- C5 ou C6 désactivé pour un projet s'applique toujours aux autres
- un projet désigné dans les réglages par un sous-répertoire ou un worktree est ramené à sa racine
- une occasion d'une session sans projet n'est comptée que pour C5 et C6

Réglages (`ConfigurationProperties`) :

- les chemins des clés `conformite.Cn.projets` et `conformite.Cn.exclus` sont lus, séparés par des virgules, `/` accepté sous Windows
- une clé illisible donne le défaut et un avertissement qui cite la clé

## conformite-RG-0003 — Occasions, écarts et taux de respect

Taux (`Taux`) :

- 20 occasions dont 3 écarts et 2 indéterminées donnent 83 %
- 0 écart donne 100 % ; aucune occasion déterminée donne « sans occasion », même avec des indéterminées
- tous en écart donne 0 %
- l'arrondi se fait à l'unité la plus proche, moitié vers le haut (1 sur 8 respectées : 13 % ; 199 sur 200 : 100 %)
- les comptes de la période sont la somme de ceux des semaines

## conformite-RG-0004 — Lancement de tests

Texte actif (`CommandeShell`) :

- le corps d'un heredoc `<<'EOF'`, `<<"EOF"`, `<<EOF` ou `<<-EOF` est retiré jusqu'à la ligne du délimiteur ; la ligne d'ouverture reste
- un heredoc dont le délimiteur ne revient jamais retire tout ce qui suit
- une here-string PowerShell `@'…'@` ou `@"…"@` est retirée
- une chaîne entre guillemets qui contient un blanc est vidée ; une chaîne sans blanc garde son contenu sans guillemets
- les segments sont coupés sur `&&`, `||`, `;`, `|` et fin de ligne, pas à l'intérieur des guillemets
- une here-string bash `<<<` n'est pas un heredoc : rien n'est retiré après elle — *ajouté en revue technique (conformite-TECH-05)*
- le guillemet fermant du délimiteur d'un heredoc (`<<'EOF'`, `<<"EOF"`) n'ouvre pas une chaîne : les commandes qui suivent le heredoc restent actives — *ajouté en revue fonctionnelle (conformite-FONC-01)*

Reconnaissance (`LancementTests`, motifs par défaut) :

- `mvnw test`, `./mvnw verify`, `.\mvnw.cmd test -Dtest=X`, `mvn -q verify` sont des lancements
- `./mvnw test-compile pitest:mutationCoverage`, `mvnw compile -Dtest=X`, `mvnw package` n'en sont pas
- `gradlew test`, `pytest`, `python -m unittest`, `npm test`, `npm run test`, `vitest`, `jest`, `go test ./...`, `cargo test`, `dotnet test` en sont
- `git commit -m "fix: mvnw test en échec"` n'en est pas (message vidé)
- `cd D:\x && mvnw test | tail -20` en est un
- une liste de motifs réglée remplace la liste par défaut
- les motifs sont lus dans `conformite.tests.motifs` (séparés par `\n`), la liste par défaut sans clé (`ConfigurationProperties`) — *ajouté en route*
- les motifs réglés sont appliqués par la production du bilan, à C1 et C2 (`CalculDuBilan`, D-0029) — *ajouté en route*
- un motif illisible (expression invalide) dans `conformite.tests.motifs` ou `conformite.c1.motifs-test` donne la liste par défaut et un avertissement qui cite la clé ; aucune commande n'échoue (`ConfigurationProperties`, `CommandeConformite`) — *ajouté en revue technique (conformite-TECH-02)*
- seule la cible d'un appel `Bash` ou `PowerShell` est une commande : un `Grep` sur `git add -A`, `x -> y`, `git commit -m x` ou `mvnw test` n'est une occasion d'aucun contrôle ni un lancement (`Action`) — *ajouté en revue technique (conformite-TECH-01)*

Issue (`Issue`) :

- un code de sortie non nul donne « en échec »
- le code 0 avec un échec caché, de valeur `tests` ou `other`, donne « en échec »
- le code 0 sans échec caché donne « réussie »
- un refus n'est pas un lancement ; une erreur `<tool_use_error>` non plus
- une erreur sans code de sortie (délai dépassé) donne « inconnue »
- une commande interrompue (notification `killed` ou Échap) donne « inconnue »
- en arrière-plan : notification `failed` ou code non nul donne « en échec » ; `completed` ou aucune notification donne « inconnue »
- la dernière notification d'une tâche l'emporte sur les précédentes
- sans résultat, « inconnue »

Détail lu (`LectureDetails`) :

- `hiddenRunFailure`, `backgroundTaskId` et `input.run_in_background` sont relevés pour leur appel
- une notification est rattachée à l'appel de son `tool-use-id`, son statut gardé
- un résultat `<tool_use_error>` marque l'appel arrêté avant exécution ; une autre erreur non (ajouté en route : `LectureResultat`, inchangée, retire ce marqueur du message)

## conformite-RG-0005 — Commit de session

Reconnaissance (`CommandeShell`) :

- un segment `git commit …` ou `git.exe commit …` est une commande de commit ; `git commit-tree` et `git log --grep "git commit"` ne le sont pas
- une commande de commit est reconnue dans une chaîne `git add x && git commit -F - <<'EOF'`

Appariement (`CommitsDeSession`) :

- un commit daté entre le début de la commande et son résultat est son commit de session
- un commit daté une seconde avant le début ou une seconde après le résultat l'est aussi ; deux secondes, non
- deux commits dans la fenêtre donnent deux commits de session de la même commande
- une commande réussie sans commit dans sa fenêtre donne un commit de session sans identifiant
- une commande refusée, en échec ou interrompue ne donne aucun commit de session
- un commit dans les fenêtres de deux commandes revient à celle dont le résultat est le plus ancien, l'autre restant sans identifiant si elle n'en a pas d'autre (Q-T3)
- la comparaison se fait sur la date de commit, pas sur la date d'auteur
- un commit de merge créé par `git commit` est un commit de session

Commits du dépôt (`GitCliCommits`, dépôt temporaire réel) :

- chaque commit donne hash complet et court, date d'auteur, date de commit, message complet, merge ou non
- les fichiers d'un commit sont ses chemins relatifs à la racine du dépôt ; un merge n'en a pas
- les commits de toutes les branches sont lus, chacun une fois
- un répertoire qui n'est pas un dépôt donne un résultat vide, sans erreur
- un message sur plusieurs lignes avec accents est lu entier, en UTF-8
- la racine de la copie de travail d'un worktree est le worktree lui-même
- la racine de la copie de travail garde la forme du répertoire donné, nom court 8.3 compris — *ajouté en route (conformite-FONC-07)*

Dans le bilan :

- les commandes de commit d'une session sont appariées aux commits du dépôt de son projet ; l'écart de C4 cite son commit de session (`ProduireBilan`) — *ajouté en route*
- un écart de C4 cite le commit de session de sa commande, identifiant court et première ligne ; sans identifiant sinon (`C4BranchePrincipale`, ligne de RG-0013 faite ici) — *ajouté en route*

## conformite-RG-0012 — Entrées et appels recopiés

Actions (`Actions`) :

- un appel dont l'entrée est recopiée d'une autre session n'est pas une action de la session qui recopie
- l'appel reste une action de sa session d'origine, avec la position dans son fichier
- un même id d'appel sous deux ids d'entrée différents ne donne qu'une action, dans la session d'origine de la première entrée
- la session qui recopie, lue la première, n'emporte pas l'appel : il reste à sa session d'origine — *ajouté en revue technique (conformite-TECH-06)*
- de deux résultats d'un même appel, le dernier lu l'emporte — *ajouté en revue technique (conformite-TECH-06)*
- un commit du dépôt n'est lu qu'une fois quand deux projets analysés ont le même dépôt (C3) (`CalculDuBilan`, D-0029)

## conformite-RG-0010 — C5 pas de `git add` global

`C5GitAddGlobal` :

- `git add -A`, `git add --all` et `git add .` sont des écarts
- `git add src/A.java docs/b.md` respecte la règle
- `git add -Av` et `git add ./` respectent la règle avec la liste par défaut
- `git add x && git add -A` est une seule occasion, en écart
- un `git add` refusé, en erreur ou interrompu est une occasion
- `git commit -m "pas de git add -A"` n'est pas une occasion
- un `git add .` dans le corps d'un heredoc n'est pas une occasion
- une liste d'arguments réglée remplace la liste par défaut
- la liste est lue dans `conformite.c5.arguments`, la liste par défaut sans clé (`ConfigurationProperties`) — *ajouté en route*
- la liste réglée est appliquée par la production du bilan (`CalculDuBilan`, D-0029) — *ajouté en route*
- un appel shell sans commande lue n'est pas une occasion — *ajouté en revue technique (conformite-TECH-06)*

## conformite-RG-0011 — C6 pas de fichier modifié par script

Occasions (`C6EcritureParScript`) :

- chaque appel `Edit` ou `Write` est une occasion respectée, réussi ou non
- une commande sans forme d'écriture et sans fichier modifié relevé n'est pas une occasion
- une commande dont Claude Code relève des fichiers modifiés est une occasion, sans forme reconnue
- une commande refusée avec une forme d'écriture est une occasion

Formes reconnues (`CommandeShell`, `C6EcritureParScript`) :

- `sed -i` et `sed --in-place`, `perl -i` : formes `sed -i`, `perl -i`, fichier = dernier argument
- `cat > f`, `echo x >> f`, `cat > f <<'EOF'` : forme `<programme> >`, fichier = cible de la redirection
- `2>&1`, `>&2`, `> /dev/null`, `> $null`, `> NUL`, `2>/dev/null` ne sont pas des écritures
- un `>` dans une chaîne ou dans le corps d'un heredoc n'est pas une écriture
- `tee f`, `Set-Content`, `Add-Content`, `Out-File` sont reconnus
- `python - <<'EOF'`, `python3 -`, `py -`, `cat s.py | python` : forme « python sur l'entrée standard »
- `python -c "…"` : forme `python -c`
- `rm`, `cp`, `mv`, `mkdir` : forme du nom de la commande, fichiers = arguments non-options
- `python script.py` qui modifie des fichiers (relevés par Claude Code) : forme `python`, fichiers relevés
- plusieurs formes dans une commande : une seule occasion, formes listées dans l'ordre
- `sed` ou `perl` sans `-i` ni `--in-place` (`sed -n 1,5p f`) n'écrit pas de fichier — *ajouté en revue technique (conformite-TECH-06)*
- python sans argument `-`, lisant un heredoc ou un tube, avec ou sans option (`python3 <<'EOF'`, `cat s.py | python -u`) : forme « python sur l'entrée standard » — *ajouté en revue technique (conformite-TECH-06)*

Exemptions :

- `git checkout -- f` relevé comme modifiant `f` est une occasion respectée
- `mvnw clean` qui modifie `target/` est une occasion respectée
- `git add f && sed -i 's/a/b/' g` est un écart de forme `sed -i` (exemption par segment, Q-T2)
- `cd x && npm install > log.txt` est une occasion respectée (segment exempté)
- une liste de programmes exemptés réglée remplace la liste par défaut
- une forme absente de la liste réglée des formes actives n'est pas reconnue ; les autres le restent — *ajouté en route*
- la liste des formes actives est lue dans `conformite.c6.formes`, toutes sans clé (`ConfigurationProperties`) — *ajouté en route*

Fichiers affichés :

- les fichiers relevés par Claude Code passent avant les cibles lues dans la commande
- une forme sans cible lisible (python sur l'entrée standard) n'affiche aucun fichier
- un fichier hors du projet (`/tmp/x.md`) est affiché tel quel
- les occasions de C6 entrent dans le bilan, l'écart situé dans sa session (`CalculDuBilan`, D-0029) — *ajouté en route*
- la liste de programmes exemptés est lue dans `conformite.c6.programmes-exemptes`, la liste par défaut sans clé, et appliquée (`ConfigurationProperties`, `CalculDuBilan`) — *ajouté en route*
- un écart de C6 affiche sa forme et ses fichiers (`MarkdownBilan`) — *ajouté en route*

## conformite-RG-0009 — C4 pas de commit sur la branche principale

`C4BranchePrincipale` :

- une commande de commit réussie sur `master` ou `main` est un écart
- sur `feat/x` ou `HEAD` (tête détachée), elle respecte la règle
- une branche inconnue donne une occasion indéterminée
- une commande de commit refusée ou en échec n'est pas une occasion
- une commande de commit réussie sans commit de session (sans identifiant, ou projet sans dépôt) est une occasion
- la branche est celle de l'entrée de l'appel, pas celle d'une entrée suivante
- une liste de branches réglée remplace la liste par défaut
- une commande réussie qui n'est pas un commit n'est pas une occasion ; `git add f && git commit` l'est — *ajouté en route*
- la liste est lue dans `conformite.c4.branches`, la liste par défaut sans clé (`ConfigurationProperties`) — *ajouté en route*
- la liste réglée est appliquée par la production du bilan (`CalculDuBilan`, D-0029) — *ajouté en route*
- un écart de C4 cite le commit de sa propre commande, pas celui d'une autre — *ajouté en revue technique (conformite-TECH-06)*

## conformite-RG-0007 — C2 pas de commit sur un rouge

`C2CommitSurRouge` :

- dernier lancement en échec avant le commit : écart
- dernier lancement réussi : respect, même après un lancement en échec
- dernier lancement d'issue inconnue : indéterminée, même après un lancement réussi
- aucun lancement depuis le commit précédent : pas d'occasion, compté dans « commits sans lancement »
- un lancement avant le commit précédent ne compte pas pour le commit suivant
- un commit refusé ou en échec ne délimite pas la fenêtre du suivant
- le nombre de commits sans lancement est donné par semaine et sur la période
- le nombre de commits sans lancement est donné sur la période seulement — *ajouté en revue technique (conformite-TECH-11, choix de l'utilisateur du 2026-12-14) ; remplace la ligne précédente, dont la partie « par semaine » est retirée du test*
- l'écart garde le dernier lancement, sa commande et son issue
- un lancement refusé n'est pas un lancement, le précédent reste le dernier — *ajouté en route*
- les occasions de C2 et les commits sans lancement entrent dans le bilan, là où C2 est activé (`CalculDuBilan`, D-0029) — *ajouté en route*
- le bilan affiche le nombre de commits sans lancement sous C2, pour information (`MarkdownBilan`) — *ajouté en route*
- une commande de commit sans lancement n'est pas comptée là où C2 ne s'applique pas (`CalculDuBilan`, D-0029) — *ajouté en revue technique (conformite-TECH-06)*
- une commande `mvnw test && git commit` réussie délimite la fenêtre du commit suivant — *ajouté en revue technique (conformite-TECH-03), désactivé en attendant la décision de l'utilisateur*
- une commande `mvnw test && git commit` réussie est un lancement puis un commit : une occasion jugée sur son propre lancement — *ajouté en revue technique (conformite-TECH-03, option (a) choisie par l'utilisateur le 2026-12-14) ; avec elle, le test précédent est réactivé*

## conformite-RG-0008 — C3 format du message de commit

`C3FormatDuMessage` :

- un commit sans ligne `Co-Authored-By:` … `Claude` n'est pas une occasion ; casse ignorée sur la mention
- un commit de merge n'est pas une occasion
- un commit dont la date d'auteur est hors de la période n'est pas une occasion, même si sa date de commit y est
- `feat: x` avec `Refs: rapportHebdo-RG-0001` respecte la règle
- `Ajoute x`, `feature: x`, `feat(x): y`, `feat:x`, `feat: ` (résumé vide) sont des écarts « type absent ou inconnu »
- `fix: x` sans ligne `Refs:` est un écart « Refs absent » ; `Refs:` sans identifiant aussi
- `docs: x` sans `Refs:` respecte la règle
- une ligne `Refs:` n'importe où dans le message compte
- deux listes de types réglées remplacent les listes par défaut
- C3 porte sur les commits du dépôt des projets analysés où il est activé ; l'écart reçoit le projet (`CalculDuBilan`, D-0029) — *ajouté en route*
- les listes sont lues dans `conformite.c3.types` et `conformite.c3.types-refs`, les listes par défaut sans clé (`ConfigurationProperties`) — *ajouté en route*
- les listes réglées sont appliquées par la production du bilan (`CalculDuBilan`, D-0029) — *ajouté en route*
- un projet analysé où C3 n'est pas activé n'a aucune occasion de C3 (`CalculDuBilan`, D-0029) — *ajouté en revue technique (conformite-TECH-06)*

## conformite-RG-0006 — C1 rouge avant vert

Fichiers (`FichiersClasses`, défauts) :

- `src/test/java/SemaineTest.java`, `tests/a.py`, `web/__tests__/a.js`, `SemaineIT.java`, `a_test.go`, `a.test.ts`, `a.spec.js`, `test_a.py` sont des tests
- `src/main/java/Semaine.java`, `Contest.java`, `a.py` sont du code
- `README.md`, `conformite.feature`, `pom.xml` ne sont ni l'un ni l'autre
- un chemin Windows est ramené à `/` avant le classement
- des listes réglées remplacent les listes par défaut

Fichiers modifiés par Claude (`C1RougeAvantVert`) :

- un `Edit` ou `Write` réussi modifie son fichier ; en erreur ou refusé, non
- un fichier relevé par Claude Code pour une commande shell est modifié
- les chemins absolus sont comparés aux fichiers du commit relativement à la racine de la copie de travail, casse ignorée
- dans un worktree, un fichier du worktree correspond au même chemin relatif du commit
- un fichier hors de la copie de travail ne compte pas — *ajouté en route*
- C1 porte sur les commits de session des sessions où il est activé, avec la racine de leur copie de travail ; l'écart est situé dans sa session (`ProduireBilan`) — *ajouté en route*
- types exemptés, extensions et motifs de test sont lus dans `conformite.c1.types-exemptes`, `conformite.c1.extensions` et `conformite.c1.motifs-test` (motifs séparés par `\n`), les listes par défaut sans clé (`ConfigurationProperties`) — *ajouté en route*
- les listes réglées sont appliquées par la production du bilan (`CalculDuBilan`, D-0029) — *ajouté en route*
- seules comptent les modifications depuis la commande de commit réussie précédente

Occasion et verdict (`C1RougeAvantVert`) :

- commit de type exempté (`refactor`, `docs`, `build`, `chore`, `test`) : pas d'occasion
- commit sans type reconnu : non exempté
- commit sans test ou sans code modifié par Claude : pas d'occasion, même si le commit en contient d'autres
- commit de session sans identifiant : occasion indéterminée
- test modifié, lancement en échec, puis code : respect
- code modifié avant le premier test du commit : « code avant test », même avec un lancement en échec ensuite
- aucun lancement entre le test et le code : « aucun lancement entre test et code »
- seulement des lancements réussis entre les deux : « lancement sans échec entre test et code »
- seulement des lancements d'issue inconnue : indéterminée
- lancements réussis et d'issue inconnue, sans échec : indéterminée (Q-T5)
- un lancement en échec avant la première modification du test ne compte pas
- avec plusieurs tests et codes, les premières modifications de chaque sorte décident
- une même commande qui modifie le test et le code : « aucun lancement entre test et code », pas « code avant test » — *ajouté en revue technique (conformite-TECH-06)*
- deux commits de session d'une même commande sont deux occasions
- l'écart garde les fichiers en cause et les lancements entre les deux, avec leur issue et leur ligne

## conformite-RG-0013 — Contexte d'un écart

`Ecart`, `Bilan`, `MarkdownBilan` :

- les écarts d'un contrôle sont listés du plus récent au plus ancien ; à date égale, par session puis par ligne
- au plus 20 écarts par contrôle, les autres comptés « N écarts omis » ; aucune mention sans omission
- une limite réglée remplace 20
- la limite est lue dans `conformite.ecarts.max`, 20 sans clé (`ConfigurationProperties`) — *ajouté en route*
- la limite réglée est transmise au bilan (`ProduireBilan`) — *ajouté en route*
- un écart d'une session donne projet, titre et identifiant, date et heure locales, chemin du fichier et ligne
- C2, C4, C5, C6 citent la commande ; C1, C3, C4 le commit, identifiant court et première ligne ; « sans identifiant » sinon
- C1 et C2 citent les fichiers et lancements en cause, avec leur issue
- l'écart de C1 cite chaque fichier en cause avec sa sorte et la ligne de sa première modification (`C1RougeAvantVert`) — *ajouté en route*
- un écart de C1 affiche sa forme, son commit, puis une ligne « Fichiers : test `…` (ligne N) ; code `…` (ligne M) » et ses lancements (`MarkdownBilan`) — *ajouté en route*
- un commit cité sans identifiant s'affiche « commit sans identifiant » (`MarkdownBilan`) — *ajouté en route*
- la première ligne du message de commit est masquée puis tronquée (`MarkdownBilan`) — *ajouté en route*
- un écart de C3 n'a pas de session : projet, date d'auteur, commit
- la commande, le message et le titre sont masqués puis tronqués selon les réglages de recadrages ; le nombre de masquages compte dans le mode d'emploi
- une commande de plusieurs lignes reste sur une ligne, sauts remplacés par « ⏎ »

## D-0029 — Calcul du bilan dans le domaine (conformite-TECH-13)

Refactor sans changement de comportement : aucune RG, aucun scénario ni
aucun test de contrôle (C1 à C6) ne change. Ce qui change, c'est la classe
qui porte certains tests de `ProduireBilan` : ce que chacun vérifie reste
le même, seule sa construction change (une `SessionExaminee` au lieu de
faux ports). Les lignes des sections ci-dessus qui citent `ProduireBilan`
prendront la classe d'arrivée quand leur test sera déplacé.

### Restent dans `ProduireBilanTest` (14) : horloge, ports, transmission

| Test | Pourquoi il reste |
|---|---|
| `derniere_semaine_complete` | horloge |
| `date_ramenee_a_la_fin_de_sa_semaine` | date désignée, réglage de reset |
| `fichier_rendu_sans_semaine_designee` | écriture (`DepotReleves`) |
| `conservation` | conservation (choix commun au projet, D-0029) |
| `bilan_produit_garde_et_non_supprimes` | conservation |
| `supprimes_et_non_supprimes` | conservation |
| `projet_regle_ramene_a_sa_racine` | portée résolue par `RattachementProjet` |
| `chiffres_du_mode_d_emploi` | sessions, projets, plus ancien prompt (`SessionsDeLaPeriode`) et fichiers illisibles (`SourceConformite`) ; le calcul des lignes ignorées en sort, voir plus bas |
| `commit_de_session_cite_par_c4` | commits lus par `HistoriqueCommits` et appariés pour la session |
| `projet_sans_depot` | réponse « pas de dépôt » de `HistoriqueCommits` |
| `occasions_de_c1` | racine de la copie de travail lue par `HistoriqueCommits` |
| `portee_transmise_au_bilan` | portée résolue, transmise |
| `reglages_transmis_au_bilan` | réglages transmis |
| `limite_d_ecarts_transmise_au_bilan` | limite transmise |

### Passent dans `CalculDuBilanTest` (15) : règles du bilan

| Test (`ProduireBilanTest`) | RG |
|---|---|
| `occasion_hors_periode` | RG-0001 |
| `semaine_d_une_occasion` | RG-0001 |
| `commits_sans_lancement_hors_portee` | RG-0007 |
| `c3_hors_portee` | RG-0008 |
| `occasions_de_c2` | RG-0007 |
| `occasions_de_c3` | RG-0008 |
| `types_c3_regles` | RG-0008 |
| `meme_depot_deux_projets` | RG-0012 |
| `listes_c1_reglees` | RG-0006 |
| `motifs_de_tests_regles` | RG-0004 |
| `branches_c4_reglees` | RG-0009 |
| `ecart_situe_dans_sa_session` | RG-0013 |
| `occasions_de_c6` | RG-0011 |
| `programmes_exemptes_c6_regles` | RG-0011 |
| `arguments_c5_regles` | RG-0010 |

### Passe dans `CommitsDeSessionTest` (1)

| Test (`ProduireBilanTest`) | RG |
|---|---|
| `occasions_de_c4_sans_depot`, devenu « sans dépôt, les commandes de commit ne donnent aucun commit de session ». L'occasion de C4 sans commit de session est déjà testée dans `C4BranchePrincipaleTest`. | RG-0016, RG-0009 |

### Tests ajoutés en route (2)

Pour que l'application ne garde pas la connaissance du catalogue,
`CalculDuBilan` lui dit ce qu'il faut demander à git :

- les commits du dépôt ne sont demandés que pour un projet où C1, C3 ou C4
  s'applique (`CalculDuBilan.demandeLesCommits`) — *ajouté en route*
- la racine de la copie de travail n'est demandée que pour un projet où C1
  s'applique (`CalculDuBilan.demandeLaRacine`) — *ajouté en route*

Deux autres tests, ajoutés en route dans `ProduireBilanTest` : PIT a montré
que les tests de C3, partis dans le domaine, laissaient sans test la
transmission des commits du dépôt au calcul, et que rien ne vérifiait que
git n'est interrogé que là où le calcul le demande.

- les commits lus dans le dépôt d'un projet où C3 s'applique sont transmis
  au calcul (`ProduireBilan`) — *ajouté en route*
- git n'est interrogé, dépôt ou racine, que là où le calcul le demande
  (`ProduireBilan`) — *ajouté en route*

### Tests nouveaux (3)

- `CommitsDeSession.de` : seules les commandes de commit (`estUnCommit`)
  sont appariées aux commits du dépôt (RG-0005).
- `CalculDuBilan` : les lignes ignorées sont la somme de celles des sessions
  examinées seulement (RG-0016). Cette part sort de
  `chiffres_du_mode_d_emploi`.
- `CalculDuBilan` : C1 reçoit la racine de la copie de travail de la session
  examinée (RG-0006).

Total : 30 tests avant, 30 après (14 + 15 + 1), plus 3 nouveaux. Aucun test
n'est retiré.
