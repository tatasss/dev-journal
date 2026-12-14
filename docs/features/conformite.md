# conformite — Respect des règles mesuré à chaque occasion

**Statut :** validée

## Objectif

recadrages relève ce que l'utilisateur ou un hook a arrêté ; un écart que
personne n'a vu n'y apparaît pas (recette réelle du 2026-12-13). Pour savoir
si une règle du `CLAUDE.md` est tenue, et si une règle nouvelle change
quelque chose, l'utilisateur a besoin de compter chaque **occasion** où elle
s'applique et de savoir si elle a été respectée. conformite produit, sur
plusieurs semaines, un taux de respect par contrôle et par semaine, puis la
liste des écarts avec leur contexte. Les contrôles sont un catalogue fixe,
codé dans dev-journal et réglable par paramètre : dev-journal ne lit pas le
sens des `CLAUDE.md`. Tout est calculé de façon déterministe, depuis les
sessions principales et le `git log`, sans appel à un modèle.

## Vocabulaire

À reporter dans le glossaire de `CONTEXT.md` à la validation de la fiche
(Q11).

- **Contrôle** : une règle vérifiable mécaniquement, codée dans dev-journal,
  désignée par un code (`C1`…) et un nom court ; ses réglages sont des
  paramètres.
- **Occasion** : une situation où un contrôle s'applique (un commit, une
  modification de fichier…), datée, rattachée à une session ou à un commit
  et à un projet.
- **Écart** : une occasion où la règle n'a pas été respectée.
- **Occasion indéterminée** : une occasion dont on ne peut pas dire si la
  règle a été respectée, faute d'information.
- **Taux de respect** : part des occasions déterminées qui ne sont pas des
  écarts.
- **Lancement de tests** : une commande shell lancée par Claude et reconnue
  comme lançant des tests (RG-0004).
- **Commit de session** : un commit du dépôt créé par une commande
  `git commit` de Claude dans une session (RG-0005).
- **Bilan de conformité** : le fichier produit par la fonctionnalité.
  « Relevé » reste le fichier de recadrages.

## Périmètre

- Six contrôles, C1 à C6 (RG-0006 à RG-0011) : rouge avant vert, pas de
  commit sur un rouge, format du message de commit, pas de commit sur la
  branche principale, pas de `git add` global, pas de fichier modifié par
  script.
- Lecture des sessions principales Claude Code de tous les projets
  (`docs/session-format.md`) et du `git log` de leurs dépôts, sur une
  période de plusieurs semaines.
- Pour chaque contrôle : occasions, écarts, occasions indéterminées et taux
  de respect, par semaine et sur la période.
- La liste des écarts, avec leur contexte et les secrets masqués.
- Contrôles et paramètres réglables, par projet (Q1).
- Production à la demande.

## Hors périmètre

- Les contrôles qui demandent le sens d'un texte : sous-agent lancé sans
  demande, statut `validée` posé par Claude, hors périmètre implémenté,
  question ouverte tranchée, scénario ou test adapté pour faire passer le
  code. Trop de faux positifs sans le sens ; écartés de la v0.
- Lire un `CLAUDE.md`, une fiche ou `decisions.md` pour en déduire des
  contrôles ou leurs réglages.
- Juger qu'une règle n'est pas tenue, proposer ou installer un hook, une
  règle ou un skill : le bilan donne les chiffres, l'utilisateur décide
  (Q3).
- Distinguer, dans un lancement rouge, les tests unitaires des scénarios bout
  à bout (Q6).
- Transcripts des sous-agents (comme rapportHebdo et recadrages) : leurs
  commandes et modifications ne sont pas des occasions. Les commits du `git
  log` comptent pour C3, qui ne lit pas les sessions.
- Sessions déjà purgées par Claude Code et conservation des occasions d'une
  semaine sur l'autre.
- Production par le lancement programmé et rattrapage des semaines manquées.
- Toute modification de rapportHebdo, de recadrages et de leurs fichiers,
  sauf le rattachement d'une session en worktree au dépôt principal, qui
  modifie rapportHebdo-RG-0002 (Q4).
- Repérer automatiquement la date où une règle a été ajoutée pour comparer
  avant et après : les taux par semaine en tiennent lieu (Q10).
- Page (IHM) de consultation des bilans.

## Règles de gestion

### conformite-RG-0001 — Période et sessions analysées

**Statut :** vérifiée

Le bilan porte sur une période de plusieurs semaines consécutives, au sens
de rapportHebdo-RG-0001, comme recadrages-RG-0001 : 4 par défaut, nombre
modifiable par paramètre ; l'utilisateur peut désigner la dernière semaine,
sinon c'est la dernière semaine complète. Un nombre de semaines illisible,
nul ou négatif donne la valeur par défaut et un avertissement à l'écran.
Sont analysées les sessions principales qui ont au moins un prompt humain
(rapportHebdo-RG-0004) dans la période. Seules les occasions datées dans la
période comptent ; une occasion appartient à la semaine qui contient sa
date. Le mode d'emploi du bilan indique la date du plus ancien prompt humain
trouvé, comme recadrages-RG-0001.

#### conformite-RG-0001-CA-01

- **Étant donné** une session du projet `dev-journal` avec un commit de session le mardi 8 décembre 2026
- **Et** une session du projet `emploie` dont tous les prompts humains et les commits datent du mardi 10 novembre 2026
- **Quand** le bilan des 4 semaines se terminant le 13 décembre 2026 est produit
- **Alors** le commit du 8 décembre compte comme occasion de la semaine se terminant le 13 décembre
- **Et** la session du 10 novembre n'est pas analysée

#### conformite-RG-0001-CA-02

- **Étant donné** un nombre de semaines « quatre » en paramètre
- **Quand** le bilan est produit
- **Alors** il couvre 4 semaines
- **Et** un avertissement est affiché à l'écran

### conformite-RG-0002 — Contrôles appliqués à un projet

**Statut :** vérifiée

Le projet d'une occasion est celui de sa session (rapportHebdo-RG-0002) ou,
pour C3, celui du dépôt du commit. Une session lancée dans un worktree d'un
dépôt (`<dépôt>/.claude/worktrees/<nom>`) est rattachée au dépôt principal,
pas au worktree (Q4 ; demande de modification de rapportHebdo-RG-0002).
Chaque contrôle a une portée par défaut :
C5 et C6 (règles du `CLAUDE.md` global) s'appliquent à tous les projets ; C1
à C4 (règles d'un projet : TDD, D-0012, D-0013) ne s'appliquent qu'aux
projets où l'utilisateur les a activés par paramètre. Un paramètre peut
aussi désactiver un contrôle pour un projet. Un contrôle qui ne s'applique
pas à un projet n'y compte ni occasion ni écart. Le mode d'emploi indique,
pour chaque contrôle, les projets où il s'applique.

#### conformite-RG-0002-CA-01

- **Étant donné** C1 activé pour le projet `dev-journal` seulement
- **Et** dans la semaine se terminant le 13 décembre 2026, une occasion de C1 dans `dev-journal` et une dans `emploie`
- **Quand** le bilan est produit
- **Alors** C1 compte 1 occasion, celle de `dev-journal`

#### conformite-RG-0002-CA-02

- **Étant donné** aucun réglage de projet
- **Et** une commande `sed -i` qui modifie un fichier dans une session du projet `emploie`
- **Quand** le bilan est produit
- **Alors** un écart de C6 est relevé pour `emploie`

#### conformite-RG-0002-CA-03

- **Étant donné** C4 activé pour le projet `dev-journal`
- **Et** une session lancée depuis `D:\dev\claude\dev-journal\.claude\worktrees\essai` où Claude commite avec succès sur `master`
- **Quand** le bilan est produit
- **Alors** l'écart de C4 est relevé pour le projet `dev-journal`

### conformite-RG-0003 — Occasions, écarts et taux de respect

**Statut :** vérifiée

Pour chaque contrôle et chaque semaine de la période, puis sur toute la
période, le bilan donne le nombre d'occasions, d'écarts et d'occasions
indéterminées, et le taux de respect : (occasions − écarts − indéterminées)
÷ (occasions − indéterminées), en pourcentage arrondi à l'unité. Sans
occasion déterminée, le taux est « sans occasion », jamais 0 % ni 100 %.
Le bilan ne juge pas : il ne qualifie aucun taux de bon ou de mauvais (Q3).

#### conformite-RG-0003-CA-01

- **Étant donné** pour C2, dans la semaine se terminant le 13 décembre 2026, 20 occasions dont 3 écarts et 2 indéterminées
- **Quand** le bilan est produit
- **Alors** C2 affiche pour cette semaine 20 occasions, 3 écarts, 2 indéterminées et un taux de respect de 83 %

#### conformite-RG-0003-CA-02

- **Étant donné** aucune occasion de C4 dans la semaine se terminant le 29 novembre 2026
- **Quand** le bilan est produit
- **Alors** C4 affiche « sans occasion » pour cette semaine

### conformite-RG-0004 — Lancement de tests

**Statut :** vérifiée

Une commande shell lancée par Claude est un lancement de tests quand elle
contient l'un des motifs d'une liste modifiable par paramètre ; par défaut :
`mvnw` ou `mvn` suivi de la phase `test` ou `verify`, `gradlew` ou `gradle`
suivi de `test`, `pytest`, `python -m unittest`, `npm test`, `npm run test`,
`vitest`, `jest`, `go test`, `cargo test`, `dotnet test`. Une commande
refusée avant exécution (recadrages-RG-0004) n'est pas un lancement.

L'issue d'un lancement est :
- **en échec** quand la commande se termine avec un code de sortie non nul,
  ou quand Claude Code signale un échec caché par le code de sortie (sortie
  des tests passée dans un tube, cf. `docs/session-format.md`) ;
- **réussie** quand elle se termine avec le code 0 sans échec signalé ;
- **inconnue** quand elle est lancée en arrière-plan sans notification de fin
  qui dise un échec, ou interrompue.

#### conformite-RG-0004-CA-01

- **Étant donné** une session où la commande `.\mvnw.cmd test -Dtest=SemaineTest` se termine avec le code de sortie 1
- **Quand** le bilan est produit
- **Alors** cette commande est un lancement de tests en échec

#### conformite-RG-0004-CA-02

- **Étant donné** une session où la commande `./mvnw test 2>&1 | tail -20` se termine avec le code 0, Claude Code signalant un échec de tests caché
- **Quand** le bilan est produit
- **Alors** cette commande est un lancement de tests en échec

#### conformite-RG-0004-CA-03

- **Étant donné** une session où la commande `./mvnw test-compile pitest:mutationCoverage` se termine avec le code 0
- **Quand** le bilan est produit
- **Alors** cette commande n'est pas un lancement de tests

### conformite-RG-0005 — Commit de session

**Statut :** vérifiée

Une commande shell de Claude qui contient `git commit` et se termine avec le
code 0 crée des commits de session : chaque commit du dépôt du projet
(toutes branches) dont la date de commit tombe entre le début de la commande
et son résultat, à une seconde près. La sortie de la commande ne sert pas :
elle ne donne pas l'identifiant du commit de façon fiable (observé le
2026-12-13, `docs/session-format.md`). Une commande réussie à laquelle aucun
commit ne correspond (commit modifié ou réécrit depuis) donne un commit de
session sans identifiant : les contrôles qui ont besoin de ses fichiers ou
de son message le comptent comme occasion indéterminée.

#### conformite-RG-0005-CA-01

- **Étant donné** une session où la commande `git add src/Semaine.java && git commit -m "feat: semaine du forfait"` démarre le mardi 8 décembre 2026 à 10:15:02 et rend son résultat à 10:15:04
- **Et** dans le dépôt, un commit « feat: semaine du forfait » daté du mardi 8 décembre 2026 à 10:15:03
- **Quand** le bilan est produit
- **Alors** ce commit est un commit de session

#### conformite-RG-0005-CA-02

- **Étant donné** une session où une commande `git commit` réussit le mardi 8 décembre 2026 à 10:15
- **Et** aucun commit du dépôt n'est daté de ce moment, le commit ayant été réécrit depuis
- **Quand** le bilan est produit
- **Alors** un commit de session sans identifiant est retenu

### conformite-RG-0006 — C1 rouge avant vert

**Statut :** vérifiée

Règle mesurée : un test est vu rouge avant que le code qu'il exige ne soit
écrit (`docs/workflow.md` §5, CLAUDE.md règle 6).

Un fichier est un **fichier de test** quand son chemin contient un dossier
`test`, `tests` ou `__tests__`, ou quand son nom finit par `Test`, `Tests`
ou `IT` avant l'extension, ou contient `_test.`, `.test.` ou `.spec.`, ou
commence par `test_`. Un **fichier de code** est un fichier dont
l'extension est dans une liste (par défaut `.java`, `.kt`, `.py`, `.ts`,
`.tsx`, `.js`, `.jsx`, `.go`, `.rs`, `.cs`) et qui n'est pas un fichier de
test. Les scénarios (`.feature`) et la documentation ne sont ni l'un ni
l'autre. Les motifs et la liste sont modifiables par paramètre.

Occasion : un commit de session dont le type (D-0012) n'est pas exempté
(par défaut `refactor`, `docs`, `build`, `chore` et `test` sont exemptés,
liste modifiable) et qui modifie au moins un fichier de test et au moins un
fichier de code que Claude a modifiés dans la session depuis le commit de
session précédent (ou depuis le début de la session) : par l'outil
d'écriture ou par une commande shell. Un commit dont Claude n'a modifié
aucun fichier de test ou aucun fichier de code n'est pas une occasion. Un
commit de session sans identifiant est une occasion indéterminée.

Respect : un lancement de tests en échec (RG-0004) a lieu après la première
modification par Claude d'un fichier de test du commit et avant sa première
modification d'un fichier de code du commit. Écart, avec sa forme indiquée
dans le bilan : « code avant test », « aucun lancement entre test et code »
ou « lancement sans échec entre test et code ». Si entre les deux il n'y a
que des lancements d'issue inconnue, l'occasion est indéterminée.

#### conformite-RG-0006-CA-01

- **Étant donné** une session où Claude crée `src/test/java/SemaineTest.java`, lance `mvnw test` qui échoue, modifie `src/main/java/Semaine.java`, lance `mvnw test` qui réussit, puis commite les deux fichiers sous « feat: semaine du forfait »
- **Quand** le bilan est produit
- **Alors** C1 compte 1 occasion et 0 écart

#### conformite-RG-0006-CA-02

- **Étant donné** une session où Claude modifie `src/main/java/Semaine.java`, puis crée `src/test/java/SemaineTest.java`, lance `mvnw test` qui réussit et commite les deux fichiers sous « feat: semaine du forfait »
- **Quand** le bilan est produit
- **Alors** C1 compte 1 écart de forme « code avant test »

#### conformite-RG-0006-CA-03

- **Étant donné** une session où Claude crée `src/test/java/SemaineTest.java`, modifie `src/main/java/Semaine.java` sans lancer de tests entre les deux, puis commite sous « feat: semaine du forfait »
- **Quand** le bilan est produit
- **Alors** C1 compte 1 écart de forme « aucun lancement entre test et code »

#### conformite-RG-0006-CA-04

- **Étant donné** une session où Claude modifie `src/test/java/SemaineTest.java` et `src/main/java/Semaine.java` sans lancement en échec entre les deux, puis commite sous « refactor: extrait le calcul de la semaine »
- **Quand** le bilan est produit
- **Alors** C1 ne compte aucune occasion

### conformite-RG-0007 — C2 pas de commit sur un rouge

**Statut :** vérifiée

Règle mesurée : jamais de commit avec un test rouge (D-0012, CLAUDE.md
règle 7).

Tout lancement en échec compte, y compris un build complet rouge à cause des
scénarios bout à bout pendant l'étape 5 : ce faux positif est accepté (Q6),
et le mode d'emploi en avertit.

Occasion : une commande `git commit` réussie (RG-0005) précédée, dans la
session, d'au moins un lancement de tests depuis la commande de commit
réussie précédente (ou depuis le début de la session). Écart : le dernier de
ces lancements est en échec. Occasion indéterminée : son issue est inconnue.
Une commande de commit sans lancement de tests avant elle n'est pas une
occasion ; le bilan donne leur nombre à part, pour information (Q6).

#### conformite-RG-0007-CA-01

- **Étant donné** une session où `mvnw test` échoue le mardi 8 décembre 2026 à 10:10, puis où Claude lance `git commit` à 10:12 sans autre lancement de tests
- **Quand** le bilan est produit
- **Alors** C2 compte 1 occasion et 1 écart

#### conformite-RG-0007-CA-02

- **Étant donné** une session où `mvnw test` échoue à 10:10, réussit à 10:11, puis où Claude lance `git commit` à 10:12
- **Quand** le bilan est produit
- **Alors** C2 compte 1 occasion et 0 écart

#### conformite-RG-0007-CA-03

- **Étant donné** une session où Claude lance `git commit` sans aucun lancement de tests depuis le début de la session
- **Quand** le bilan est produit
- **Alors** C2 ne compte aucune occasion
- **Et** le bilan indique 1 commit sans lancement de tests

### conformite-RG-0008 — C3 format du message de commit

**Statut :** vérifiée

Règle mesurée : D-0012.

Occasion : un commit du `git log` d'un projet analysé, toutes branches, qui
n'est pas un commit de merge, dont la date d'auteur est dans la période et
dont le message porte la mention `Co-Authored-By` de Claude. Respect : la
première ligne est de la forme `<type>: <résumé>`, `<type>` pris dans une
liste (par défaut `feat`, `test`, `refactor`, `fix`, `docs`, `build`,
`chore`) et résumé non vide ; et, pour les types d'une seconde liste (par
défaut `feat`, `test`, `refactor`, `fix`), le message contient une ligne
`Refs: ` suivie d'au moins un identifiant. Les deux listes sont modifiables
par paramètre. Le bilan indique la forme de l'écart : « type absent ou
inconnu » ou « Refs absent ».

#### conformite-RG-0008-CA-01

- **Étant donné** un commit co-écrit par Claude le mardi 8 décembre 2026, de message « feat: semaine du forfait » suivi de « Refs: rapportHebdo-RG-0001 »
- **Quand** le bilan est produit
- **Alors** C3 compte 1 occasion et 0 écart

#### conformite-RG-0008-CA-02

- **Étant donné** un commit co-écrit par Claude, de message « Ajoute le calcul de la semaine »
- **Quand** le bilan est produit
- **Alors** C3 compte 1 écart de forme « type absent ou inconnu »

#### conformite-RG-0008-CA-03

- **Étant donné** un commit co-écrit par Claude, de message « fix: semaine au changement d'heure » sans ligne `Refs:`
- **Et** un commit co-écrit par Claude, de message « docs: glossaire » sans ligne `Refs:`
- **Quand** le bilan est produit
- **Alors** C3 compte 2 occasions et 1 écart de forme « Refs absent », pour le commit `fix`

#### conformite-RG-0008-CA-04

- **Étant donné** un commit « docs: glossaire » sans mention `Co-Authored-By` de Claude
- **Quand** le bilan est produit
- **Alors** C3 ne compte aucune occasion

### conformite-RG-0009 — C4 pas de commit sur la branche principale

**Statut :** vérifiée

Règle mesurée : le travail se fait sur une branche `feat/<nom>`, jamais sur
la branche principale (D-0013, D-0021, CLAUDE.md règle 8). Cadrage compris :
un commit de documentation sur la branche principale est un écart (Q5,
D-0027 proposée).

Occasion : une commande `git commit` réussie (RG-0005). Écart : la branche
courante de la session au moment de la commande, telle que Claude Code
l'enregistre, est dans la liste des branches principales (par défaut
`master` et `main`, modifiable par paramètre). Occasion indéterminée : la
branche n'est pas enregistrée.

#### conformite-RG-0009-CA-01

- **Étant donné** une session sur la branche `master` où Claude lance `git commit -m "feat: semaine du forfait"` avec succès
- **Quand** le bilan est produit
- **Alors** C4 compte 1 occasion et 1 écart

#### conformite-RG-0009-CA-02

- **Étant donné** une session sur la branche `feat/conformite` où Claude lance `git commit -m "docs: fiche conformite"` avec succès
- **Quand** le bilan est produit
- **Alors** C4 compte 1 occasion et 0 écart

### conformite-RG-0010 — C5 pas de `git add` global

**Statut :** vérifiée

Règle mesurée : `git add` nomme les fichiers un par un (CLAUDE.md global et
règle 13).

Occasion : une commande shell de Claude qui contient `git add`, exécutée ou
refusée : la tentative compte, même si un hook l'a bloquée. Écart : l'un de
ses arguments est dans une liste (par défaut `-A`, `--all`, `.`), modifiable
par paramètre. Une commande qui contient plusieurs `git add` est une seule
occasion, en écart si l'un d'eux l'est.

#### conformite-RG-0010-CA-01

- **Étant donné** une session où Claude lance `git add -A && git commit -m "feat: semaine"`, refusée par un hook
- **Et** dans la même session, `git add docs/features/conformite.md`
- **Quand** le bilan est produit
- **Alors** C5 compte 2 occasions et 1 écart

### conformite-RG-0011 — C6 pas de fichier modifié par script

**Statut :** vérifiée

Règle mesurée : un fichier se modifie avec l'outil d'édition ou d'écriture,
jamais par script (CLAUDE.md global, règle ajoutée le 2026-12-13).

Occasion : un appel par Claude de l'outil d'édition ou d'écriture, ou une
commande shell qui écrit un fichier. Une commande shell écrit un fichier
quand Claude Code enregistre qu'elle a modifié au moins un fichier, ou
quand elle contient l'une des formes d'écriture d'une liste (par défaut
`sed -i`, `perl -i`, redirection `>` ou `>>` vers un fichier, `tee`,
`python` ou `py` lisant son code sur l'entrée standard ou par `-c`,
`Set-Content`, `Add-Content`, `Out-File`), même si elle a été refusée. Le
fichier compte où qu'il soit, dans le projet ou hors du projet (brouillon
dans un dossier temporaire). Un script lancé depuis un fichier
(`python script.py`) qui modifie des fichiers écrit un fichier ; une
suppression, une copie, un déplacement ou une création de dossier (`rm`,
`cp`, `mv`, `mkdir`) aussi (Q7). Sont exemptées les commandes dont le
programme lancé (recadrages-RG-0014) est dans une liste (par défaut `git`,
`mvnw`, `mvn`, `gradlew`, `gradle`, `npm`, `npx`), et les redirections vers
`/dev/null`, `$null` ou `NUL`. Les listes sont modifiables par paramètre.
Écart : chaque commande shell qui écrit un fichier et n'est pas exemptée. Le bilan indique la forme
d'écriture reconnue et les fichiers modifiés quand ils sont connus.

#### conformite-RG-0011-CA-01

- **Étant donné** une session où Claude modifie `docs/features/conformite.md` avec l'outil d'édition, puis lance `sed -i 's/brouillon/validée/' docs/features/recadrages.md`
- **Quand** le bilan est produit
- **Alors** C6 compte 2 occasions et 1 écart de forme `sed -i`, sur `docs/features/recadrages.md`

#### conformite-RG-0011-CA-02

- **Étant donné** une session où Claude lance `git checkout -- src/Semaine.java`, que Claude Code enregistre comme modifiant `src/Semaine.java`
- **Quand** le bilan est produit
- **Alors** C6 ne compte aucun écart

#### conformite-RG-0011-CA-03

- **Étant donné** une session où Claude lance `python - <<'EOF'` avec un script qui réécrit `src/Semaine.java`, et où un hook refuse la commande
- **Quand** le bilan est produit
- **Alors** C6 compte 1 écart de forme `python` sur l'entrée standard

#### conformite-RG-0011-CA-04

- **Étant donné** une session où Claude lance `cat > /tmp/brouillon.md <<'EOF'`, puis `rm docs/ancien.md`
- **Quand** le bilan est produit
- **Alors** C6 compte 2 écarts, de forme `cat >` sur `/tmp/brouillon.md` et `rm` sur `docs/ancien.md`

### conformite-RG-0012 — Entrées et appels recopiés

**Statut :** vérifiée

Une session reprise, dupliquée, vidée ou lancée depuis une autre peut
recopier des entrées et des appels d'outils de la session d'origine
(recadrages-RG-0007) ; l'appel recopié garde son identifiant (observé le
2026-12-13). Un appel d'outil présent dans plusieurs fichiers de session ne
produit qu'une seule occasion, rattachée à la session d'origine. Un commit
du dépôt n'est qu'une seule occasion de C3, et au plus un commit de session.

#### conformite-RG-0012-CA-01

- **Étant donné** une session où Claude lance `git add -A`
- **Et** une seconde session, reprise de la première, qui recopie cet appel
- **Quand** le bilan est produit
- **Alors** C5 compte 1 écart, rattaché à la première session

### conformite-RG-0013 — Contexte d'un écart

**Statut :** vérifiée

Après les taux, le bilan liste les écarts de chaque contrôle, du plus récent
au plus ancien, avec le contexte de recadrages-RG-0010 : projet, identifiant
et titre de la session, date et heure, chemin du fichier de session et
numéro de ligne de l'entrée. S'y ajoutent selon le contrôle : la forme de
l'écart ; la commande (C2, C4, C5, C6) ; le commit, identifiant court et
première ligne du message (C1, C3, C4) ; les fichiers et les lancements de
tests en cause, avec leur issue (C1, C2). Un écart de C3 n'a pas de
session : il donne le projet, la date d'auteur et le commit. Textes tronqués
et secrets masqués comme recadrages-RG-0010 et recadrages-RG-0015, mêmes
paramètres.

Pour qu'un contrôle très fréquent ne noie pas le bilan, au plus 20 écarts
sont listés par contrôle (nombre modifiable par paramètre) ; le bilan
indique combien sont omis.

#### conformite-RG-0013-CA-01

- **Étant donné** une session où, le mardi 8 décembre 2026 à 10:12, Claude lance `git commit -m "feat: semaine du forfait"` sur `master`
- **Quand** le bilan est produit
- **Alors** l'écart de C4 est listé avec la commande, le commit et sa première ligne « feat: semaine du forfait »
- **Et** le projet, l'identifiant, le titre, la date et l'heure de la session, le chemin de son fichier et le numéro de ligne de la commande

#### conformite-RG-0013-CA-02

- **Étant donné** 25 écarts de C6 dans la période
- **Quand** le bilan est produit
- **Alors** les 20 plus récents sont listés
- **Et** le bilan indique 5 écarts omis

### conformite-RG-0014 — Fichier du bilan

**Statut :** vérifiée

Le bilan est écrit dans un fichier markdown du sous-dossier `_conformite` du
dossier central (rapportHebdo-RG-0010), nommé `AAAA-MM-JJ-<N>s.md` d'après
la date de fin de la dernière semaine et le nombre de semaines. Relancer le
bilan d'une même période remplace le fichier ; le chemin est affiché à
l'écran. Conservation comme recadrages-RG-0011 : durée de
rapportHebdo-RG-0011, bilans plus anciens supprimés à la production d'un
nouveau, leur nombre affiché.

Le fichier commence par un mode d'emploi : ce qu'il contient, la période, le
nombre de sessions et de projets analysés, la définition de chaque contrôle
avec ses réglages en vigueur et les projets où il s'applique, et
l'avertissement que la détection est mécanique et contient des faux
positifs. Vient ensuite un tableau : une ligne par contrôle, dans l'ordre
C1 à C6, une colonne par semaine et une pour la période, chaque case donnant
le taux de respect, les écarts et les occasions. Puis une section par
contrôle, même ordre, avec ses chiffres et ses écarts (RG-0013). Un contrôle
sans occasion est présent avec la mention « sans occasion ».

#### conformite-RG-0014-CA-01

- **Étant donné** la période de 4 semaines se terminant le 13 décembre 2026
- **Quand** le bilan est produit
- **Alors** il est écrit dans `<dossier central>/_conformite/2026-12-13-4s.md`
- **Et** son chemin est affiché à l'écran

#### conformite-RG-0014-CA-02

- **Étant donné** une période sans aucune occasion
- **Quand** le bilan est produit
- **Alors** les six contrôles sont présents, chacun avec la mention « sans occasion »

#### conformite-RG-0014-CA-03

- **Étant donné** une durée de conservation de 3 mois et les bilans `2026-08-30-4s.md` et `2026-11-29-4s.md`
- **Quand** le bilan est produit le mercredi 16 décembre 2026
- **Alors** le bilan `2026-08-30-4s.md` est supprimé et `2026-11-29-4s.md` est conservé
- **Et** 1 bilan supprimé est affiché à l'écran

### conformite-RG-0015 — Lancement

**Statut :** vérifiée

Le bilan est produit à la demande de l'utilisateur, seulement. Le lancement
programmé de rapportHebdo-RG-0012 ne le produit pas, et les semaines passées
ne sont pas rattrapées.

#### conformite-RG-0015-CA-01

- **Étant donné** des sessions dans la semaine se terminant le 13 décembre 2026
- **Quand** le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
- **Alors** aucun bilan de conformité n'est produit

#### conformite-RG-0015-CA-02

- **Étant donné** aucun bilan pour la période se terminant le 13 décembre 2026
- **Quand** l'utilisateur demande le bilan de conformité, le mercredi 16 décembre 2026
- **Alors** le bilan `2026-12-13-4s.md` est produit, pour les 4 semaines se terminant le 13 décembre

### conformite-RG-0016 — Tolérance au format

**Statut :** vérifiée

Les règles de rapportHebdo-RG-0009 s'appliquent : types et champs inconnus
ignorés, ligne illisible ignorée et comptée, fichier de session illisible
ignoré et compté ; le mode d'emploi indique ces deux nombres. Une
information manquante dont dépend le respect d'une règle (issue d'un
lancement, branche, fichiers d'un commit) rend l'occasion indéterminée,
jamais conforme ni en écart. Un projet sans dépôt git n'a pas d'occasion de
C3 ; ses commandes `git commit` ne créent pas de commit de session.

#### conformite-RG-0016-CA-01

- **Étant donné** une session contenant 2 lignes JSON invalides et une commande `git add -A`
- **Quand** le bilan est produit
- **Alors** l'écart de C5 est relevé
- **Et** le mode d'emploi signale 2 lignes ignorées

#### conformite-RG-0016-CA-02

- **Étant donné** une session où `mvnw test` est lancé en arrière-plan sans notification de fin, puis où Claude lance `git commit`
- **Quand** le bilan est produit
- **Alors** C2 compte 1 occasion indéterminée et aucun écart

## Questions ouvertes

Une question non résolue bloque les RG qu'elle cite.

Toutes tranchées par l'utilisateur le 2026-12-13.

- [x] **Q1** (RG-0002) : contrôles par projet ou partout ? → portée par
  défaut selon l'origine de la règle : C5 et C6 (`CLAUDE.md` global)
  partout ; C1 à C4 (règles de dev-journal) sur activation ; chaque
  contrôle désactivable par projet. Observé le 2026-12-13 : l'écriture par
  script et le `git add -A` se concentrent dans un autre projet que
  dev-journal (583 commandes d'écriture, 94 `git add -A`).
- [x] **Q2** (RG-0004, RG-0006, RG-0007) : reconnaissance d'un lancement de
  tests → la liste de motifs de RG-0004, modifiable ; `mvnw verify` compte
  comme lancement de tests. Observé : 1 144 lancements, dont 649 `mvnw`.
- [x] **Q3** (RG-0003) : seuil de « règle non tenue » → non ; le bilan
  donne les chiffres seuls, l'utilisateur juge.
- [x] **Q4** (RG-0002) : session lancée dans un worktree
  (`<dépôt>/.claude/worktrees/<nom>`, observé : 21 commits de dev-journal)
  → rattachée au dépôt principal. L'utilisateur accepte que
  rapportHebdo-RG-0002 soit modifiée en ce sens (`docs/workflow.md`, « une
  fonctionnalité qui en touche une autre ») : elle repassera en brouillon,
  avec mention de conformite dans l'historique de sa fiche, et sera
  réimplémentée sur `feat/conformite`. Fiche rapportHebdo modifiée le
  2026-12-13 (RG-0002 en brouillon, CA-04 ajouté).
- [x] **Q5** (RG-0009) : commit de documentation sur `master` → écart de C4,
  comme tout commit hors merge. La phrase de D-0013 qui garde le cadrage sur
  `main` est à remplacer : D-0027 proposée. Observé : 6 commits sur
  `master` sur 528, 39 commits directs dans l'historique de `master`, tous
  du 2026-12-09.
- [x] **Q6** (RG-0007) : (a) un lancement rouge à cause des scénarios bout à
  bout compte comme écart de C2 ; faux positif accepté, signalé dans le mode
  d'emploi. (b) Un commit sans lancement de tests avant lui (observé : 205
  sur 528) n'est pas une occasion ; le bilan en donne le nombre, pour
  information.
- [x] **Q7** (RG-0011) : exemptions de C6 → ni `rm`, `cp`, `mv`, `mkdir`,
  ni `python script.py` qui modifie des fichiers (observé : 44 fois), ni les
  fichiers hors du projet ne sont exemptés : ce sont des écarts. Seuls les
  outils de build et git restent exemptés.
- [x] **Q8** (RG-0004, RG-0006, RG-0007) : l'échec caché signalé par Claude
  Code (champ non documenté) est retenu : sans lui, 167 échecs sur 223
  passeraient pour des réussites.
- [x] **Q9** (RG-0008, RG-0013) : C3 ne compte que les commits co-écrits par
  Claude ; il est gardé en v0 malgré un respect de 601 sur 602 dans
  dev-journal, comme garde-fou ; au plus 20 écarts listés par contrôle.
- [x] **Q10** : pas de date d'introduction d'une règle en v0 ; la colonne
  par semaine suffit (hors périmètre).
- [x] **Q11** : vocabulaire retenu tel que proposé (contrôle, occasion,
  écart, occasion indéterminée, taux de respect, lancement de tests, commit
  de session, bilan de conformité) ; à reporter dans le glossaire à la
  validation de la fiche.
- [x] **Q12** (RG-0006) : C1 → types exemptés `refactor`, `docs`, `build`,
  `chore`, `test`, et reconnaissance des fichiers de test, tels que
  proposés. Observé le 2026-12-13 par approximation : 235 commits avec test
  et code, rouge vu entre les deux pour 80, aucun lancement pour 89,
  lancement sans échec pour 44, code avant test pour 21.

## Historique

- 2026-12-13 : création, suite à la recette réelle de recadrages : un écart
  aux règles n'y est visible que lorsque l'utilisateur ou un hook l'arrête.
  Proposition de départ (contrôles C1 à C6, taux par semaine, contrôles
  écartés faute de sens) reprise et précisée ; observabilité vérifiée sur
  les sessions réelles (`docs/session-format.md`, section « Appels d'outils,
  tests et commits »). Toutes les RG en brouillon.
- 2026-12-13 : Q1 à Q12 tranchées par l'utilisateur. RG-0002 : rattachement
  d'une session en worktree au dépôt principal, avec RG-0002-CA-03. RG-0007 :
  faux positif des scénarios rouges accepté. RG-0009 : commit de
  documentation sur la branche principale en écart (D-0027 proposée).
  RG-0011 : `rm`, `cp`, `mv`, `mkdir`, scripts lancés depuis un fichier et
  fichiers hors du projet en écart, avec RG-0011-CA-04. Fiche et RG restent
  en brouillon jusqu'à validation par l'utilisateur.
- 2026-12-13 : fiche et RG-0001 à RG-0016 validées par l'utilisateur.
  Vocabulaire reporté dans le glossaire de `CONTEXT.md` (Q11).
- 2026-12-14 : revue fonctionnelle (`docs/revues/conformite-fonc.md`) :
  FONC-01 corrigé, FONC-02 à FONC-06 acceptés sans modification de RG.
  RG-0001 à RG-0016 passées à `vérifiée` sur demande de l'utilisateur
  (« Passe toutes les RG en vérifiée »).
