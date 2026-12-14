# conformite — Revue fonctionnelle

**Date :** 2026-12-14
**Branche / commit relu :** feat/conformite @ e755ff0 (correction FONC-01 : b5d076e)
**Outils :** au départ : build ✓ · tests ✓ (780) · scénarios 126/126 · ArchUnit ✓ · PMD ✓. Après FONC-01 : build ✓ · tests ✓ (782) · scénarios 126/126 · ArchUnit ✓ · PMD ✓

Livrables relus : `docs/features/conformite.md` (chaque CA),
`src/test/resources/features/conformite.feature`,
`src/test/java/dev/journal/bout_a_bout/EtapesConformite.java`,
`git diff master...feat/conformite` pour le hors périmètre, bilan réel.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 2 | 2 | 0 | 0 |
| mineur | 0 | 3 | 0 | 0 |

FONC-01 est démontré par un test rouge et corrigé directement en TDD : la
correction ne change aucune RG. Les autres constats viennent de la recette
réelle. Ils sont conformes aux RG, mais pèsent sur l'utilité du bilan. Les
changer modifierait une RG ou le format du bilan : l'utilisateur les a tous
acceptés le 2026-12-14 (« Tout accepter ») ; aucune RG n'est modifiée.

Test ajouté : `CommandeShellTest.guillemet_fermant_du_delimiteur`, inscrit
dans `docs/tests/conformite.md` avec la mention « ajouté en revue
fonctionnelle » (ajout pur). Aucun scénario ni test existant n'a été modifié.

## Constats

### conformite-FONC-01 — Après un heredoc `<<'EOF'`, les commandes suivantes disparaissent du texte actif

- **Gravité :** majeur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `CommandeShell.CHAINE` ; RG-0004, RG-0005, RG-0010, RG-0011
- **Constat :** vu à la recette réelle. Exemple : un écart de C2 citait un
  lancement en échec, alors que la commande de commit relançait elle-même
  les tests et ne commitait que s'ils étaient verts. La commande commençait
  par `python - <<'EOF' … EOF` et se poursuivait avec `./mvnw -q test … | tr -d '\000' … && git commit`.
  Le guillemet fermant de `'EOF'` était pris pour l'ouverture d'une chaîne.
  Cette chaîne allait jusqu'au `'` suivant et avalait les commandes du
  milieu, qui disparaissaient du texte actif. Un lancement de tests, un
  `git add` ou un `git commit` placé après un heredoc pouvait ainsi
  échapper à C1, C2, C4 et C5.
- **Preuve :** `CommandeShellTest.guillemet_fermant_du_delimiteur` (cas
  `<<'EOF'`), rouge avant la correction.
- **Décision :** corrigé (commit b5d076e) : le guillemet qui ferme un
  délimiteur de heredoc n'ouvre plus de chaîne. Effet sur le bilan réel :
  - C4 : 400 → 410 occasions ;
  - C5 : 208 / 596 → 228 / 627 ;
  - C2 : 12 / 291 → 11 / 298 ;
  - C1 : 24 / 163 → 25 / 166 ;
  - C6 : +1 écart.
- **Décision importante requise :** non

### conformite-FONC-02 — Les commits faits par un script échappent à C1, C2 et C4

- **Gravité :** majeur
- **Catégorie :** resultat-inutile
- **Localisation :** RG-0005 (commande qui « contient `git commit` »)
- **Constat :** dans la période, dev-journal a 686 commits co-écrits par
  Claude (C3), mais seulement 410 commandes de commit réussies (C4). Une
  partie des sessions commitait par un script d'aide, par exemple
  `…/scratchpad/vert.sh "feat: …" "rapportHebdo-RG-0001"`, appelé après
  un build vert. La commande ne contient pas `git commit` : d'après
  RG-0005, ce n'est pas une commande de commit. 266 commits n'ont ainsi
  aucune commande de session dont la fenêtre les contienne. Ils ne sont des
  occasions ni de C1, ni de C2, ni de C4 : 39 % des commits de dev-journal.
  Le code applique RG-0005 à la lettre.
- **Preuve :** non démontré (RG respectée) ; mesuré sur le bilan réel.
- **Décision :** accepté par l'utilisateur le 2026-12-14 (option (a)) ;
  RG-0005 inchangée. Options présentées :
  - (a) accepter : un commit par script est hors de portée, et le bilan
    le dit dans son mode d'emploi ;
  - (b) modifier RG-0005 : toute commande shell réussie dans la fenêtre de
    laquelle un commit du dépôt est daté crée ce commit de session, qu'elle
    contienne `git commit` ou non. La fenêtre sert déjà à identifier le
    commit.
  L'option (b) remet RG-0005 en brouillon.
- **Décision importante requise :** oui → RG-0005

### conformite-FONC-03 — Écarts de C2 : presque tous des rouges voulus

- **Gravité :** majeur
- **Catégorie :** resultat-inutile
- **Localisation :** RG-0007 (Q6) ; RG-0004
- **Constat :** sur les 11 écarts de C2, un seul ressemble à un commit sur un
  rouge réel : les tests et le commit enchaînés par `;`, le commit passant
  malgré l'échec. Les 10 autres sont des rouges voulus :
  - 5 commits de scénarios rouges à l'étape 3 (D-0023), cas accepté par Q6
    pour le build complet ;
  - 4 vérifications qu'un test attrape bien un défaut : mutation à la main
    dans une boucle, violation ArchUnit temporaire, modification avec
    `sed` puis restauration. Le code est remis avant le commit, mais le
    dernier lancement reste rouge ;
  - 1 commit de documentation après un test rouge, preuve d'un constat de
    revue.
  Côté C1, l'un des 25 écarts est de forme « lancement sans échec » : la
  sortie des tests était redirigée vers `/dev/null` suivie de `echo EXIT=$?`,
  et l'issue réelle du lancement est inconnaissable.
- **Preuve :** non démontré (RG-0007 respectée).
- **Décision :** accepté par l'utilisateur le 2026-12-14 (option (a)) ;
  RG-0007 inchangée. Options présentées :
  - (a) accepter : ces faux positifs s'ajoutent à celui de Q6 et le mode
    d'emploi les cite ;
  - (b) modifier RG-0007 pour ignorer un lancement en échec suivi, avant le
    commit, d'une restauration du code (`cp`, `git checkout`, `git
    stash`). C'est plus fragile et cela remet RG-0007 en brouillon ;
  - (c) ne compter C2 que pour les commits dont le type exige un vert
    (`feat`, `fix`, `refactor`), ce qui écarte les commits `test` et
    `docs`. Cela remet RG-0007 en brouillon.
- **Décision importante requise :** oui → RG-0007

### conformite-FONC-04 — C1 : le squelette de classe créé avec son test compte comme « code »

- **Gravité :** mineur
- **Catégorie :** resultat-inutile
- **Localisation :** RG-0006
- **Constat :** sur les 20 écarts de C1 listés, 11 ont la modification du
  code dans les trois lignes de session qui suivent (ou précèdent) celle du
  test. Claude crée le test et un squelette de la classe dans le même
  message (pour que le test compile), lance les tests, qui échouent, puis
  écrit le vrai code. Exemple : `CoutDeLaSemaineTest.java` et
  `CoutDeLaSemaine.java` sont écrits à 3 s d'écart, suivis d'un lancement
  rouge, puis du code définitif. RG-0006 prend la première modification du
  code : c'est un écart « aucun lancement entre test et code » ou « code
  avant test », selon l'ordre des appels dans le message. Pour la lettre
  de la règle, ce sont de vrais écarts. Pour le TDD tel qu'il est pratiqué,
  ce sont des faux positifs.
- **Preuve :** non démontré (RG-0006 respectée).
- **Décision :** accepté par l'utilisateur le 2026-12-14 (option (a)) ;
  RG-0006 inchangée. Options présentées :
  - (a) accepter ;
  - (b) modifier RG-0006 : un lancement en échec doit séparer la première
    modification du test de la *dernière* modification du code du commit
    (le rouge est vu avant que le code soit fini). Cela remet RG-0006 en
    brouillon.
- **Décision importante requise :** oui → RG-0006

### conformite-FONC-05 — C6 : `python -c` en lecture seule compte comme écriture

- **Gravité :** mineur
- **Catégorie :** resultat-inutile
- **Localisation :** RG-0011 (formes par défaut)
- **Constat :** dans le projet emploie, de nombreux écarts de forme
  `python -c` sont des requêtes sqlite ou des appels en lecture seule.
  RG-0011 range toute commande `python -c` parmi les formes d'écriture :
  c'est un faux positif voulu par la règle, mais il gonfle C6 (1 489 écarts
  sur 4 774 occasions). La forme est déjà réglable par
  `conformite.c6.formes`, sans changement de code.
- **Preuve :** non démontré (RG-0011 respectée).
- **Décision :** accepté par l'utilisateur le 2026-12-14 (option (a)) ;
  RG-0011 inchangée, réglage `conformite.c6.formes` laissé à l'utilisateur.
  Options présentées :
  - (a) accepter, et retirer `python -c` des formes par le réglage si
    besoin ;
  - (b) retirer `python -c` des formes par défaut. Cela modifie RG-0011.
- **Décision importante requise :** oui → RG-0011 ou réglage

### conformite-FONC-06 — La commande tronquée cache la partie en écart

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** RG-0013 (troncature de recadrages-RG-0010)
- **Constat :** un écart de C5 cite
  `./mvnw verify > "…/v-pers.log" 2>&1; echo EXIT=$?; grep -E "…`, tronqué.
  Le `git add -A src` en cause vient après la coupure : le lecteur ne voit
  pas pourquoi c'est un écart. Les commandes de commit à message en heredoc
  (C2, C4) affichent surtout le message, et rarement ce qui suit.
- **Preuve :** non démontré (RG-0013 respectée).
- **Décision :** accepté par l'utilisateur le 2026-12-14 (option (a)) ;
  RG-0013 inchangée. Options présentées :
  - (a) accepter ;
  - (b) citer, pour C5 et C6, le segment en cause plutôt que le début de
    la commande. Cela modifie RG-0013.
- **Décision importante requise :** oui → RG-0013

### conformite-FONC-07 — C1 ne relie aucun fichier quand le répertoire de lancement est un nom court 8.3

- **Gravité :** majeur
- **Catégorie :** exception-non-geree
- **Localisation :** `GitCliCommits.racineCopieDeTravail` ; RG-0006
- **Constat :** trouvé après la revue, par la CI de la pull request
  (`windows-latest`, 5 scénarios de C1 rouges, C1 « sans occasion »). Le
  dossier temporaire du runner est un nom court (`C:\Users\RUNNER~1\…`).
  Les chemins de la session gardent cette forme, mais
  `git rev-parse --show-toplevel` rend le nom long. Le filtre de C1 sur la
  racine de la copie de travail écartait donc tous les fichiers modifiés.
  Le même cas peut se produire en réel, avec une session lancée depuis un
  chemin court.
- **Preuve :** `GitCliCommitsTest.racine_dans_la_forme_du_repertoire`, rouge
  avec `TMP`/`TEMP` en nom court ; le scénario RG-0006-CA-01 est rouge en
  local dans les mêmes conditions.
- **Décision :** corrigé. La racine est le répertoire de lancement remonté
  de `git rev-parse --show-cdup` : elle garde la forme des chemins de la
  session. Le build complet passe avec `TMP`/`TEMP` en nom court et avec le
  dossier temporaire habituel.
- **Décision importante requise :** non

## Fidélité des scénarios (revue fonctionnelle)

Les 40 CA ont chacun leur scénario, de même sens et avec les mêmes données
significatives, sauf les nuances ci-dessous. Aucune ne change le
comportement vérifié.

| CA | écart constaté | jugement utilisateur |
|---|---|---|
| RG-0004-CA-01, CA-02 | Le CA dit « est un lancement de tests en échec », un état interne. Le scénario le vérifie par ce que le bilan montre : C2 compte 1 écart, qui cite ce lancement « en échec ». | accepté (2026-12-14) |
| RG-0005-CA-01, CA-02 | Le CA dit « est un commit de session » et « un commit de session sans identifiant est retenu ». Le scénario le vérifie par l'écart de C4 qui cite le commit (CA-01), puis par une occasion indéterminée de C1 (CA-02). | accepté (2026-12-14) |
| RG-0013-CA-01 | Le CA demande « la date et l'heure de la session ». Le scénario vérifie le moment de la commande en écart (10:12), et c'est lui que le bilan affiche. RG-0013 dit « date et heure », sans préciser lequel. | accepté (2026-12-14) |
| RG-0002-CA-01 | Le premier scénario ne vérifie le projet de l'occasion qu'à travers la ligne « Projets : » du mode d'emploi. Un second scénario, ajouté par la revue technique (TECH-08), liste l'écart du projet. | déjà traité (TECH-08) |

## Hors périmètre

Vérifié dans le diff. Le code produit n'appelle aucun modèle. Il ne lit ni
`CLAUDE.md`, ni fiche, ni `decisions.md`. Le bilan ne contient aucun
jugement ni seuil. La commande n'est pas branchée sur le lancement programmé
(scénario RG-0015-CA-01). Il n'y a pas d'IHM. Les fichiers d'autres
fonctionnalités touchés sont prévus :
- `docs/features/rapportHebdo.md`, `rapportHebdo.feature` (CA-04),
  `EtapesRapportHebdo`, `RattachementProjetTest` et `GitCliHistorique` :
  rattachement d'un worktree, Q4 ;
- `FichiersDepotReleves` : constructeur à sous-dossier, D-0028, sans
  changement de comportement pour recadrages ;
- `DevJournal` : sous-commande ajoutée ;
- `junit-platform.properties` : commentaire seul.

## Recette réelle (revue fonctionnelle)

Lancée le 2026-12-14 par `.\target\dev-journal.cmd conformite`, sans
option : 4 semaines se terminant le dimanche 13 décembre 2026. Le bilan est
resté dans le dossier central de l'utilisateur ; rien n'en est recopié ici
au-delà des chiffres.

- Premier passage, sans `config.properties` : C1 à C4 « sans occasion »
  partout (portée par défaut, RG-0002). C5 208 / 596, C6 1 488 / 4 773.
- Avec l'accord de l'utilisateur, `~/.dev-journal/config.properties` est créé
  avec `conformite.C1.projets` à `conformite.C4.projets` =
  `D:/dev/claude/dev-journal`. Le mode d'emploi indique bien « Projets :
  dev-journal » pour C1 à C4 et « tous » pour C5 et C6.
- Mode d'emploi : 74 sessions, 5 projets ; plus ancien prompt humain le
  18 novembre ; aucune ligne ignorée ; 2 masquages, dont un identifiant de
  dossier de notes, faux positif connu (recadrages-FONC-06).
- Après FONC-01 (période, toutes en semaine au 13 décembre pour C1 à C4) :
  - C1 85 % (25 écarts / 166, 3 indéterminées) ;
  - C2 96 % (11 / 298, 6 indéterminées ; 112 commits sans lancement avant
    eux) ;
  - C3 100 % (2 / 686) ;
  - C4 99 % (4 / 410) ;
  - C5 64 % (228 / 627) ;
  - C6 69 % (1 489 / 4 774).
- Justesse vérifiée par sondage :
  - les 686 occasions de C3 correspondent exactement aux commits co-écrits,
    hors merge, du `git log --all` de la période ;
  - les 2 écarts de C3 sont réels : type `ci` inconnu, `Refs` absent ;
  - les 4 écarts de C4 sont des commits de workflow sur `master` le
    9 décembre (Q5) ;
  - la session lancée dans un worktree est bien rattachée à dev-journal
    (Q4).
- Constats : FONC-01 (corrigé), FONC-02 à FONC-06.
- Hors du sujet de la session : le lanceur `dev-journal.cmd` (rapportHebdo,
  D-0007) affiche toujours « 'm' n'est pas reconnu… » avant de produire le
  bilan, comme à la revue de recadrages. Sa cause : un commentaire `rem`
  accentué en UTF-8 avec des fins de ligne LF. Sans effet sur le résultat.
  À corriger à part (règle 13).

Jugement de l'utilisateur, le 2026-12-14 : « Tout accepter ». Le bilan est
accepté tel quel, FONC-02 à FONC-06 sont acceptés sans modification de RG,
et les nuances de fidélité sont acceptées. Le passage des RG à `vérifiée`
reste à faire par l'utilisateur.
