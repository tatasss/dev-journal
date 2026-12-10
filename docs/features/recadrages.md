# recadrages — Matière pour façonner Claude

**Statut :** validée

## Objectif

rapportHebdo donne un inventaire lisible, mais pas de quoi décider d'un skill,
d'un agent ou d'une règle CLAUDE.md (constat rapportHebdo-FONC-01). Pour
décider, l'utilisateur a besoin de savoir ce qui revient : où il a dû
recadrer Claude, ce qui a été refusé ou a échoué, les consignes qu'il redonne
d'une session à l'autre, le travail annulé. recadrages produit un relevé de
ces signaux sur tous les projets et plusieurs semaines, regroupés en motifs,
avec leur fréquence et des extraits complets. Le relevé est écrit pour être
donné à Claude, à la demande de l'utilisateur, qui en tire des propositions.
Tout est détecté de façon déterministe, sans appel à un modèle.

## Vocabulaire

À reporter dans le glossaire de `CONTEXT.md` à la validation de la fiche
(Q12). « Recadrage » garde son sens du glossaire ; la fonctionnalité porte le
nom de son signal principal, mais relève aussi des signaux qui n'en sont pas.

- **Signal** : un événement relevé dans une session ou un dépôt : recadrage
  par le texte, interruption, refus d'outil, erreur d'outil, commande en
  échec, instruction répétée, revert.
- **Occurrence** : une apparition d'un signal, datée, rattachée à une session
  et à un projet.
- **Motif** : un groupe d'occurrences jugées identiques ou proches par une
  règle déterministe (RG-0009).
- **Relevé** : le fichier produit par la fonctionnalité.

## Périmètre

- Lecture des sessions principales Claude Code de tous les projets
  (`docs/session-format.md`), sur une période de plusieurs semaines.
- Lecture du `git log` des projets qui ont des sessions dans la période.
- Détection de sept signaux : recadrages par le texte, interruptions, refus
  d'outils, erreurs d'outils, commandes en échec, instructions répétées,
  reverts.
- Regroupement en motifs, comptage de leur récurrence (occurrences, sessions,
  projets, semaines).
- Un relevé markdown structuré, destiné à être lu par Claude, avec le
  contexte de chaque occurrence et les secrets masqués.
- Production à la demande.

## Hors périmètre

- Proposer des skills, des agents ou des règles CLAUDE.md : le relevé fournit
  la matière ; la proposition est faite par Claude, à la demande de
  l'utilisateur, en dehors de dev-journal.
- Tout appel à un modèle, toute classification par le sens.
- Transcripts des sous-agents (comme rapportHebdo).
- Accords de permission (ponctuels ou permanents) et listes d'autorisations.
- Annulations hors git : rembobinage de Claude Code, modifications manuelles
  des fichiers, commits de correction qui ne sont pas des reverts.
- Analyse des sessions déjà purgées par Claude Code (au-delà de 30 jours) et
  conservation des signaux d'une semaine sur l'autre (Q1).
- Production par le lancement programmé et rattrapage des semaines manquées
  (Q13).
- Toute modification de rapportHebdo et de ses rapports, sauf la réservation
  des noms de sous-dossiers commençant par `_`, portée par
  rapportHebdo-RG-0010 (RG-0011, Q11).
- Page (IHM) de consultation des relevés.

## Règles de gestion

### recadrages-RG-0001 — Période et projets analysés

**Statut :** vérifiée

Le relevé porte sur tous les projets à la fois. Il couvre une période de
plusieurs semaines consécutives, au sens de rapportHebdo-RG-0001 ; 4 par
défaut, nombre modifiable par paramètre. L'utilisateur peut désigner la
dernière semaine de la période, de la même façon qu'il désigne une semaine
dans rapportHebdo ; sans choix, c'est la dernière semaine complète. Sont
analysées les sessions principales qui ont au moins un prompt humain
(rapportHebdo-RG-0004) dans la période, quel que soit leur projet
(rapportHebdo-RG-0002). Seuls les signaux datés dans la période sont relevés.
Un nombre de semaines illisible, nul ou négatif donne la valeur par défaut et
un avertissement à l'écran (comme rapportHebdo Q8).

Claude Code purge les sessions anciennes (30 jours par défaut) : le début
d'une longue période peut manquer. Le mode d'emploi du relevé indique la date
du plus ancien prompt humain trouvé dans les sessions analysées, pour que le
lecteur voie si la période est couverte en entier.

#### recadrages-RG-0001-CA-01

- **Étant donné** des sessions des projets `dev-journal` et `emploie` avec des prompts humains dans la semaine se terminant le 13 décembre 2026
- **Et** une session du projet `emploie` dont tous les prompts humains datent du mardi 10 novembre 2026
- **Quand** le relevé des 4 semaines se terminant le 13 décembre 2026 est produit
- **Alors** les sessions de `dev-journal` et de `emploie` de la semaine se terminant le 13 décembre sont analysées
- **Et** la session du 10 novembre ne l'est pas

#### recadrages-RG-0001-CA-02

- **Étant donné** un nombre de semaines « quatre » en paramètre
- **Quand** le relevé est produit
- **Alors** il couvre 4 semaines
- **Et** un avertissement est affiché à l'écran

#### recadrages-RG-0001-CA-03

- **Étant donné** la période de 4 semaines se terminant le 13 décembre 2026, qui commence le dimanche 15 novembre 2026 à 11:00
- **Et** des sessions dont le plus ancien prompt humain date du jeudi 19 novembre 2026 à 09:30
- **Quand** le relevé est produit
- **Alors** le mode d'emploi indique que le plus ancien prompt humain trouvé date du jeudi 19 novembre 2026 à 09:30

### recadrages-RG-0002 — Recadrage par le texte

**Statut :** vérifiée

Un prompt humain est un recadrage quand il n'est pas le premier prompt humain
de sa session et qu'il contient au moins un marqueur de recadrage. Une session
reprise, dupliquée, vidée ou lancée depuis une autre (RG-0007) continue la
conversation d'origine : seul le premier prompt humain d'une session qui ne
recopie aucune entrée d'une autre session est exclu. Un marqueur
est un mot ou une expression, cherché comme mot entier, n'importe où dans le
prompt, sans tenir compte de la casse ni des accents : « annule » trouve
« annulé », mais pas « annuler ». La liste des marqueurs
est modifiable par paramètre ; par défaut : « non », « pas ça », « annule »,
« annules », « annuler », « arrête », « arrêtes », « arrêter », « stop »,
« stoppe », « stopper », « je t'ai dit », « j'ai dit », « pourquoi as-tu »,
« tu n'as pas », « reviens », « remets », « faux », « erreur » (Q2). Le relevé
indique, pour chaque recadrage, le ou les marqueurs trouvés. Les faux
positifs (« un test non passant ») sont acceptés : le lecteur les écarte à la
lecture des extraits, et le mode d'emploi du relevé l'en avertit (Q3).

#### recadrages-RG-0002-CA-01

- **Étant donné** une session où Claude vient de répondre
- **Quand** l'utilisateur envoie « non, pas ça : garde le fichier tel quel »
- **Alors** ce prompt est relevé comme recadrage
- **Et** les marqueurs « non » et « pas ça » sont indiqués

#### recadrages-RG-0002-CA-02

- **Étant donné** une session dont le premier prompt humain est « Non, on repart de zéro sur ce projet »
- **Quand** le relevé est produit
- **Alors** ce prompt n'est pas relevé comme recadrage

#### recadrages-RG-0002-CA-03

- **Étant donné** une session où Claude vient de répondre
- **Quand** l'utilisateur envoie « ANNULE et arrete tout »
- **Alors** ce prompt est relevé comme recadrage
- **Et** les marqueurs « annule » et « arrête » sont indiqués

#### recadrages-RG-0002-CA-04

- **Étant donné** une session où Claude vient de répondre
- **Quand** l'utilisateur envoie « il faut annuler ce commit »
- **Alors** ce prompt est relevé comme recadrage
- **Et** le marqueur « annuler » est indiqué

#### recadrages-RG-0002-CA-05

- **Étant donné** une session reprise d'une autre, qui en recopie les entrées
- **Quand** le premier prompt humain propre à la session reprise est « non, reprends depuis le test rouge »
- **Alors** ce prompt est relevé comme recadrage

### recadrages-RG-0003 — Interruption

**Statut :** vérifiée

Une interruption est un arrêt de Claude par l'utilisateur pendant qu'il
répond ou qu'il exécute un outil. Le relevé indique ce que Claude faisait
(l'outil en cours et sa cible, sinon « réponse en cours ») et le prompt
humain qui suit dans la session, s'il y en a un, car il explique souvent
l'arrêt. Ce prompt est rattaché à l'interruption et n'est pas relevé une
seconde fois comme recadrage, même s'il contient un marqueur.

#### recadrages-RG-0003-CA-01

- **Étant donné** une session où Claude exécute la commande `mvnw verify`
- **Et** l'utilisateur l'interrompt, puis envoie « pas le build complet, juste les tests »
- **Quand** le relevé est produit
- **Alors** une interruption est relevée pendant la commande `mvnw verify`
- **Et** le prompt « pas le build complet, juste les tests » lui est rattaché
- **Et** ce prompt n'apparaît pas parmi les recadrages par le texte

#### recadrages-RG-0003-CA-02

- **Étant donné** une session interrompue par l'utilisateur pendant une réponse, sans prompt humain ensuite
- **Quand** le relevé est produit
- **Alors** une interruption est relevée avec « réponse en cours » et sans prompt suivant

### recadrages-RG-0004 — Refus d'outil

**Statut :** vérifiée

Un refus est une action de Claude bloquée avant d'être exécutée : par un hook,
par le classifieur du mode automatique, par une vérification de sécurité ou
par l'utilisateur. Le relevé indique l'origine du refus, l'outil, sa cible
(commande, fichier…) et la raison donnée, si elle existe : pour un hook, le
nom du hook (le nom du fichier du script qu'il lance, sans chemin ni
extension) et son message ; pour le classifieur, sa catégorie. Les accords
ne sont pas relevés. Un refus n'est ni une erreur d'outil (RG-0005) ni une
commande en échec (RG-0014), même quand Claude Code le présente comme une
erreur.

#### recadrages-RG-0004-CA-01

- **Étant donné** une session où le hook qui lance le script `.claude/hooks/bloquer-git.js` refuse la commande `git push --force` avec le message « push forcé interdit »
- **Quand** le relevé est produit
- **Alors** un refus est relevé avec l'origine « hook », le hook `bloquer-git`, la commande `git push --force` et le message « push forcé interdit »
- **Et** aucune erreur d'outil n'est relevée pour cette commande

#### recadrages-RG-0004-CA-02

- **Étant donné** une session où l'utilisateur accorde ponctuellement à Claude l'exécution d'une commande
- **Quand** le relevé est produit
- **Alors** aucun refus n'est relevé

### recadrages-RG-0005 — Erreur d'outil

**Statut :** vérifiée

Une erreur d'outil est un appel d'outil que l'outil n'a pas pu exécuter :
fichier introuvable, texte à remplacer introuvable, fichier non lu avant
modification, paramètre invalide… Une commande qui s'exécute et se termine en
échec n'en est pas : c'est une commande en échec (RG-0014) (Q4). Les refus
(RG-0004) et les interruptions (RG-0003) n'en sont pas non plus. Le relevé
indique l'outil, sa cible et le message d'erreur.

#### recadrages-RG-0005-CA-01

- **Étant donné** une session où Claude tente de modifier `src/A.java` et l'outil répond « le texte à remplacer est introuvable dans le fichier »
- **Quand** le relevé est produit
- **Alors** une erreur d'outil est relevée avec l'outil de modification, le fichier `src/A.java` et ce message

#### recadrages-RG-0005-CA-02

- **Étant donné** une session où l'utilisateur interrompt une commande en cours
- **Quand** le relevé est produit
- **Alors** l'interruption est relevée
- **Et** aucune erreur d'outil ni commande en échec n'est relevée pour cette commande

### recadrages-RG-0006 — Instruction répétée

**Statut :** vérifiée

Un mot est une suite de lettres et de chiffres : tout autre caractère
(ponctuation, apostrophe, trait d'union) sépare deux mots ; « montre-moi »
donne « montre » et « moi ». Les mots vides sont des mots courants sans
contenu (articles, pronoms, prépositions…), en français et en anglais ; leur
liste par défaut est fixée au cadrage technique et modifiable par paramètre.
Deux prompts humains sont proches quand, une fois normalisés (casse et
accents ignorés, mots vides retirés), chacun compte au moins 4 mots
significatifs et qu'ils partagent au moins 60 % de leurs mots (mots communs
rapportés aux mots distincts des deux prompts). Les prompts de plus de
200 mots ne sont pas comparés : ce sont le plus souvent des contenus collés
(Q6).

Les groupes se forment autour d'un même prompt, jamais de proche en proche
(Q5) : les prompts sont pris dans l'ordre chronologique ; chaque prompt qui
n'appartient encore à aucun groupe en ouvre un, auquel s'ajoutent les prompts
suivants, encore libres, qui sont proches de lui. Une instruction répétée est
un groupe dont les prompts viennent d'au moins 2 sessions différentes. Le
relevé donne tous les prompts du groupe. Les seuils (4 mots, 60 %,
200 mots, 2 sessions) sont modifiables par paramètre.

#### recadrages-RG-0006-CA-01

- **Étant donné** une session avec le prompt « lance les tests avant de commiter et montre le résultat »
- **Et** une autre session avec le prompt « avant de commiter, lance les tests et montre-moi le résultat »
- **Quand** le relevé est produit
- **Alors** une instruction répétée est relevée, avec ces 2 prompts et 2 sessions

#### recadrages-RG-0006-CA-02

- **Étant donné** une seule session contenant deux fois le prompt « lance les tests avant de commiter et montre le résultat »
- **Quand** le relevé est produit
- **Alors** aucune instruction répétée n'est relevée

#### recadrages-RG-0006-CA-03

- **Étant donné** trois sessions contenant chacune le prompt « oui, vas-y »
- **Quand** le relevé est produit
- **Alors** aucune instruction répétée n'est relevée, ce prompt comptant moins de 4 mots significatifs

#### recadrages-RG-0006-CA-04

- **Étant donné** trois sessions, chronologiquement A, B, C, où le prompt de B est proche de celui de A, et celui de C proche de celui de B mais pas de celui de A
- **Quand** le relevé est produit
- **Alors** une instruction répétée est relevée avec les prompts de A et de B
- **Et** le prompt de C n'en fait pas partie

### recadrages-RG-0007 — Session reprise

**Statut :** vérifiée

Une session reprise, dupliquée, vidée ou lancée depuis une autre par Claude
Code peut recopier des entrées de la session d'origine ; la copie garde le
même identifiant d'entrée et le même horodatage (Q7). Une entrée présente dans
plusieurs fichiers de session ne produit qu'une seule occurrence, rattachée à
la session d'origine. Deux copies d'un même prompt ne forment donc jamais une
instruction répétée ; un même texte renvoyé par l'utilisateur à un autre
moment, lui, en est une.

#### recadrages-RG-0007-CA-01

- **Étant donné** une session contenant le recadrage « non, pas ça »
- **Et** une seconde session, reprise de la première, qui recopie ce prompt
- **Quand** le relevé est produit
- **Alors** ce recadrage est relevé une seule fois, rattaché à la première session
- **Et** aucune instruction répétée n'est relevée pour ce prompt

### recadrages-RG-0008 — Revert

**Statut :** vérifiée

Dans le dépôt git de chaque projet analysé (RG-0001), un commit dont la date
d'auteur est dans la période (comme rapportHebdo-RG-0008) est un revert quand son message contient la mention d'annulation que produit
git (« This reverts commit <identifiant> »). Toutes les branches comptent
(comme rapportHebdo-RG-0008). Le relevé indique le projet, la date, le message
du revert, le commit annulé (identifiant court et message) et si le commit
annulé était co-écrit par Claude (mention `Co-Authored-By` de Claude). Un
projet sans dépôt git n'a pas de reverts.

#### recadrages-RG-0008-CA-01

- **Étant donné** un commit « feat: cache des sessions » co-écrit par Claude
- **Et** dans la période, un commit « Revert "feat: cache des sessions" » contenant la mention d'annulation de ce commit
- **Quand** le relevé est produit
- **Alors** un revert est relevé, avec le commit annulé « feat: cache des sessions »
- **Et** il est signalé comme annulant un travail co-écrit par Claude

#### recadrages-RG-0008-CA-02

- **Étant donné** dans la période un commit « fix: retire le cache des sessions » sans mention d'annulation
- **Quand** le relevé est produit
- **Alors** aucun revert n'est relevé

### recadrages-RG-0009 — Motif et récurrence

**Statut :** vérifiée

Les occurrences sont regroupées en motifs (Q8, Q9) :
- refus : même origine et même raison : le même hook, la même catégorie du
  classifieur ; les refus par vérification de sécurité forment un motif, les
  refus par l'utilisateur un motif par outil ;
- erreurs d'outils : même outil et même première ligne non vide du message ;
- commandes en échec : même programme lancé (RG-0014) ;
- instructions répétées : un motif par groupe (RG-0006) ;
- recadrages par le texte, interruptions, reverts : un motif par occurrence ;
  le lecteur fait les rapprochements.

Pour chaque motif, le relevé donne le nombre d'occurrences, de sessions, de
projets et de semaines distincts, et sa portée : le nom du projet s'il n'en
touche qu'un, sinon « plusieurs projets » avec leur liste. Dans chaque
catégorie, les motifs sont triés par nombre de sessions décroissant, puis par
nombre d'occurrences décroissant, puis par date de dernière occurrence, la
plus récente d'abord.

#### recadrages-RG-0009-CA-01

- **Étant donné** des refus par le hook `bloquer-git`, sur trois commandes différentes, dans 3 sessions des projets `dev-journal` et `emploie`
- **Quand** le relevé est produit
- **Alors** un seul motif de refus est relevé, avec 3 occurrences, 3 sessions et la portée « plusieurs projets » (`dev-journal`, `emploie`)

#### recadrages-RG-0009-CA-02

- **Étant donné** deux erreurs « le texte à remplacer est introuvable dans le fichier », sur `src/A.java` et `src/B.java`
- **Quand** le relevé est produit
- **Alors** elles forment un seul motif de 2 occurrences

#### recadrages-RG-0009-CA-03

- **Étant donné** un motif d'erreur de 5 occurrences dans 1 session
- **Et** un motif d'erreur de 3 occurrences dans 3 sessions
- **Quand** le relevé est produit
- **Alors** le motif présent dans 3 sessions est listé avant l'autre

### recadrages-RG-0010 — Contexte d'une occurrence

**Statut :** vérifiée

Chaque occurrence liée à une session indique : le projet, l'identifiant et le
titre de la session (rapportHebdo-RG-0007), la date et l'heure, le chemin du
fichier de session et le numéro de ligne de l'entrée, pour que le lecteur
puisse y revenir tant que la session existe. L'extrait doit se suffire à
lui-même, la session pouvant avoir été purgée depuis.

Pour un recadrage ou une interruption, l'extrait contient aussi : le prompt,
la dernière réponse en texte de Claude qui le précède, et la liste des outils
appelés par Claude depuis le prompt humain précédent (outil et cible).

Chaque texte (prompt, réponse, message d'erreur, commande) est tronqué à
1 000 caractères, et la liste des outils à 10 ; la troncature est signalée,
avec la longueur ou le nombre d'origine. Ces deux limites sont modifiables par
paramètre (Q10). Les secrets sont masqués (RG-0015).

#### recadrages-RG-0010-CA-01

- **Étant donné** une session où, après le prompt « renomme la classe Semaine », Claude modifie `src/Semaine.java`, lance `mvnw test` et répond « J'ai renommé la classe en SemaineForfait. »
- **Quand** l'utilisateur envoie « non, garde le nom Semaine »
- **Alors** le recadrage est relevé avec le prompt « non, garde le nom Semaine »
- **Et** la réponse « J'ai renommé la classe en SemaineForfait. »
- **Et** les outils appelés : modification de `src/Semaine.java`, commande `mvnw test`
- **Et** le projet, l'identifiant, le titre, la date et l'heure de la session, le chemin de son fichier et le numéro de ligne du prompt

#### recadrages-RG-0010-CA-02

- **Étant donné** un recadrage dont le prompt fait 2 500 caractères
- **Quand** le relevé est produit
- **Alors** l'extrait contient les 1 000 premiers caractères du prompt
- **Et** signale qu'il est tronqué, sur 2 500 caractères

### recadrages-RG-0011 — Fichier de relevé

**Statut :** vérifiée

Le relevé est écrit dans un fichier markdown du sous-dossier `_recadrages` du
dossier central (rapportHebdo-RG-0010), nommé d'après la date de fin de la
dernière semaine de la période et le nombre de semaines
(`AAAA-MM-JJ-<N>s.md`) : deux relevés de durées différentes ne s'écrasent
pas. Relancer le relevé d'une même période (même fin, même nombre de
semaines) remplace le fichier. Le chemin du fichier produit est affiché à
l'écran.

Les relevés sont conservés pendant la durée de rapportHebdo-RG-0011 (3 mois
par défaut, même paramètre), selon les mêmes précisions. Lorsqu'un relevé est
produit, les relevés de `_recadrages` dont la date de fin est plus ancienne
que cette durée sont supprimés, et leur nombre est affiché à l'écran.

Les noms de sous-dossiers commençant par `_` sont réservés à dev-journal
(Q11) : la règle est portée par rapportHebdo-RG-0010.

Le fichier commence par un mode d'emploi destiné au lecteur : ce qu'il
contient, la période, le nombre de sessions et de projets analysés, la règle
de détection de chaque signal, et l'avertissement que la détection est
heuristique et contient des faux positifs. Vient ensuite une synthèse : un
tableau donnant, pour chaque catégorie, le nombre de motifs, d'occurrences,
de sessions et de projets, puis les 10 motifs qui touchent le plus de
sessions, toutes catégories confondues, triés comme dans RG-0009. Suit une
section par catégorie, dans cet
ordre : recadrages par le texte, interruptions, refus, erreurs d'outils,
commandes en échec, instructions répétées, reverts. Une catégorie sans motif
est présente avec la mention « aucun », pour que le lecteur sache qu'elle a
été analysée.

#### recadrages-RG-0011-CA-01

- **Étant donné** la période de 4 semaines se terminant le 13 décembre 2026
- **Quand** le relevé est produit
- **Alors** il est écrit dans `<dossier central>/_recadrages/2026-12-13-4s.md`
- **Et** son chemin est affiché à l'écran

#### recadrages-RG-0011-CA-02

- **Étant donné** une période dont les sessions ne contiennent aucun signal
- **Quand** le relevé est produit
- **Alors** chacune des sept catégories est présente avec la mention « aucun »

#### recadrages-RG-0011-CA-03

- **Étant donné** une période de 4 semaines avec 12 sessions sur 3 projets
- **Quand** le relevé est produit
- **Alors** le fichier commence par le mode d'emploi, qui indique la période, 12 sessions et 3 projets analysés

#### recadrages-RG-0011-CA-04

- **Étant donné** un relevé `2026-12-13-4s.md` déjà produit
- **Quand** le relevé des 8 semaines se terminant le 13 décembre 2026 est produit
- **Alors** il est écrit dans `<dossier central>/_recadrages/2026-12-13-8s.md`
- **Et** le relevé `2026-12-13-4s.md` est toujours présent

#### recadrages-RG-0011-CA-05

- **Étant donné** une durée de conservation de 3 mois et les relevés `2026-08-30-4s.md` et `2026-11-29-4s.md`
- **Quand** le relevé est produit le mercredi 16 décembre 2026
- **Alors** le relevé `2026-08-30-4s.md` est supprimé et `2026-11-29-4s.md` est conservé
- **Et** 1 relevé supprimé est affiché à l'écran

#### recadrages-RG-0011-CA-06

- **Étant donné** 12 motifs touchant chacun un nombre de sessions différent, répartis entre les catégories
- **Quand** le relevé est produit
- **Alors** la synthèse donne le tableau par catégorie
- **Et** liste les 10 motifs qui touchent le plus de sessions, du plus grand nombre au plus petit

### recadrages-RG-0012 — Tolérance au format

**Statut :** vérifiée

Les règles de rapportHebdo-RG-0009 s'appliquent : types et champs inconnus
ignorés, ligne illisible ignorée et comptée, fichier de session illisible
ignoré et compté. Le mode d'emploi du relevé indique ces deux nombres. Un
signal dont une information manque (raison d'un refus, cible d'un outil) est
relevé avec ce qu'on sait, l'information manquante étant indiquée comme
« inconnue ».

#### recadrages-RG-0012-CA-01

- **Étant donné** une session contenant 2 lignes JSON invalides et un recadrage
- **Quand** le relevé est produit
- **Alors** le recadrage est relevé
- **Et** le mode d'emploi signale 2 lignes ignorées

#### recadrages-RG-0012-CA-02

- **Étant donné** un refus par hook sans raison donnée
- **Quand** le relevé est produit
- **Alors** le refus est relevé avec la raison « inconnue »

### recadrages-RG-0013 — Lancement

**Statut :** vérifiée

Le relevé est produit à la demande de l'utilisateur, seulement. Le lancement
programmé de rapportHebdo-RG-0012 ne le produit pas, et les semaines passées
ne sont pas rattrapées (Q13).

#### recadrages-RG-0013-CA-01

- **Étant donné** aucun relevé pour la période se terminant le 13 décembre 2026
- **Quand** l'utilisateur demande le relevé, le mercredi 16 décembre 2026
- **Alors** le relevé `2026-12-13-4s.md` est produit, pour les 4 semaines se terminant le 13 décembre

#### recadrages-RG-0013-CA-02

- **Étant donné** des sessions dans la semaine se terminant le 13 décembre 2026
- **Quand** le lancement programmé s'exécute le dimanche 13 décembre 2026 à 11:01
- **Alors** les rapports hebdomadaires sont produits
- **Et** aucun relevé n'est produit

### recadrages-RG-0014 — Commande en échec

**Statut :** vérifiée

Une commande en échec est une commande shell lancée par Claude qui s'exécute
et se termine avec un code de sortie non nul (test rouge, build cassé,
commande qui échoue). Elle forme une catégorie à part des erreurs d'outils,
car les tests rouges du TDD en sont, volontairement (Q4). Le relevé indique
la commande, le code de sortie et la première ligne non vide de la sortie de
la commande (l'indication du code de sortie ajoutée par Claude Code n'en fait
pas partie).

Le programme lancé sert à regrouper (RG-0009). C'est le premier mot de la
commande, ramené au nom du fichier sans chemin ni extension (`.cmd`, `.exe`,
`.bat`, `.ps1`, `.sh`) : `.\mvnw.cmd`, `./mvnw` et `mvnw` donnent tous
`mvnw`. Sont sautés, que les commandes soient enchaînées par `&&` ou par
`;` : les changements de répertoire (`cd`, `cd /d`, `Set-Location`,
`pushd`) et les affectations de variables placées devant la commande
(`VAR=valeur`). En PowerShell, une affectation seule (`$nom = valeur`,
`$env:NOM = valeur`) est sautée ; quand sa valeur est une commande
(`$p = Start-Process …`), le programme est le premier mot après `=`.

#### recadrages-RG-0014-CA-01

- **Étant donné** deux sessions où la commande `mvnw test` se termine avec le code de sortie 1
- **Quand** le relevé est produit
- **Alors** un motif de commande en échec `mvnw` est relevé, avec 2 occurrences et 2 sessions
- **Et** aucune erreur d'outil n'est relevée

#### recadrages-RG-0014-CA-02

- **Étant donné** une session où la commande `cd src && git status` se termine avec le code de sortie 128
- **Quand** le relevé est produit
- **Alors** la commande en échec est rattachée au programme `git`

#### recadrages-RG-0014-CA-03

- **Étant donné** une session où `.\mvnw.cmd test` se termine avec le code de sortie 1
- **Et** une autre session où `./mvnw verify` se termine avec le code de sortie 1
- **Quand** le relevé est produit
- **Alors** un seul motif de commande en échec `mvnw` est relevé, avec 2 occurrences et 2 sessions

#### recadrages-RG-0014-CA-04

- **Étant donné** une session où la commande PowerShell `$env:PYTHONIOENCODING="utf-8"; python verifier.py` se termine avec le code de sortie 1
- **Et** une autre session où `$p = Start-Process notepad -PassThru` se termine avec le code de sortie 1
- **Quand** le relevé est produit
- **Alors** la première commande en échec est rattachée au programme `python`
- **Et** la seconde au programme `Start-Process`

### recadrages-RG-0015 — Masquage des secrets

**Statut :** vérifiée

Les extraits recopient des textes écrits par l'utilisateur ou par les outils,
qui peuvent contenir un secret collé par erreur. Avant d'écrire le relevé,
tout ce qui ressemble à un secret est remplacé par « [secret masqué] » (Q14) :
- la valeur qui suit un nom évocateur (`password`, `mot de passe`, `token`,
  `secret`, `api_key`, `apikey`, `authorization`), après `=`, `:` ou une
  espace. Une valeur qui commence par `"` ou `'` est masquée en entier,
  guillemets compris, jusqu'au guillemet fermant sur la même ligne (sans
  guillemet fermant, jusqu'à la fin de la ligne) ; sinon elle s'arrête au
  premier blanc (précisé avec l'utilisateur le 2026-12-10 :
  un secret n'est jamais utile dans un relevé, même en partie) ;
- les jetons de forme connue : préfixes `sk-`, `ghp_`, `gho_`, `github_pat_`,
  `xox`, `AKIA`, jetons JWT (trois blocs base64 séparés par des points, le
  premier commençant par `eyJ`, début de tout en-tête JWT : sans ce préfixe,
  `dev.journal.domaine` ou `v1.2.3` seraient masqués ; précision acceptée
  par l'utilisateur le 2026-12-10) ;
- toute suite d'au moins 32 caractères faite uniquement de lettres, chiffres,
  `-` et `_`, mêlant lettres et chiffres.

Les identifiants de session et de commit cités par le relevé lui-même ne sont
pas masqués. Les faux positifs sont acceptés ; le mode d'emploi indique le
nombre de masquages.

#### recadrages-RG-0015-CA-01

- **Étant donné** un recadrage « non, utilise la clé sk-test-0000aaaa1111bbbb à la place »
- **Quand** le relevé est produit
- **Alors** l'extrait montre « non, utilise la clé [secret masqué] à la place »

#### recadrages-RG-0015-CA-02

- **Étant donné** une commande en échec dont la sortie contient « password=azerty123 »
- **Quand** le relevé est produit
- **Alors** l'extrait montre « password=[secret masqué] »
- **Et** le mode d'emploi indique 1 masquage

#### recadrages-RG-0015-CA-03

- **Étant donné** un recadrage « non, prends password="ma phrase secrète" à la place »
- **Quand** le relevé est produit
- **Alors** l'extrait montre « non, prends password=[secret masqué] à la place »

## Questions ouvertes

Une question non résolue bloque les RG qu'elle cite.

- [x] **Q1** (RG-0001) : récurrence au-delà de 30 jours ? → non ; période de
  4 semaines sur les sessions encore présentes ; pas de conservation des
  signaux d'une semaine sur l'autre.
- [x] **Q2** (RG-0002) : marqueurs par défaut → la liste proposée, telle
  quelle, modifiable par paramètre ; à ajuster après la première recette.
- [x] **Q3** (RG-0002) : faux positifs de « non » → acceptés ; le lecteur les
  écarte, le mode d'emploi l'en avertit.
- [x] **Q4** (RG-0005) : commande qui échoue → catégorie à part, « commandes
  en échec » (RG-0014). Observé le 2026-12-09 : 130 des 206 erreurs d'outils
  des sessions présentes sont des codes de sortie non nuls.
- [x] **Q5** (RG-0006) : seuils proposés retenus ; groupes formés autour d'un
  même prompt, pas de proche en proche.
- [x] **Q6** (RG-0006) : prompts de plus de 200 mots exclus de la
  comparaison.
- [x] **Q7** (RG-0007) : observé le 2026-12-09 sur les sessions réelles
  (`docs/session-format.md`) : une session reprise, dupliquée, vidée ou
  lancée depuis une autre recopie des entrées avec le même identifiant et le
  même horodatage. Les mêmes textes avec des identifiants différents sont de
  vrais renvois, à des moments différents. Le dédoublonnage par identifiant
  d'entrée suffit.
- [x] **Q8** (RG-0009) : observé le 2026-12-09 : la neutralisation des
  nombres et des chemins ne regroupe presque rien (53 groupes avant, 52
  après) ; les erreurs proprement dites ont des messages fixes, qui se
  regroupent tels quels ; les refus apparaissent comme des erreurs, avec la
  commande dans le message. D'où : refus exclus des erreurs et regroupés par
  hook ou par catégorie du classifieur, erreurs regroupées sur la première
  ligne du message, sans neutralisation, commandes en échec par programme.
  Règle de regroupement confirmée par l'utilisateur le 2026-12-10.
- [x] **Q9** (RG-0009) : recadrages listés un par un ; le lecteur rapproche.
- [x] **Q10** (RG-0010) : 1 000 caractères par texte, 10 outils, modifiables
  par paramètre.
- [x] **Q11** (RG-0011) : sous-dossier `_recadrages` ; les noms commençant
  par `_` sont réservés et jamais attribués à un projet. Complète
  rapportHebdo-RG-0010 (à reporter dans cette fiche avec l'accord de
  l'utilisateur).
- [x] **Q12** : la définition de « Recadrage » est gardée ; le glossaire
  gagnera Signal, Occurrence, Motif et Relevé.
- [x] **Q13** (RG-0013) : à la demande seulement ; ni lancement programmé ni
  rattrapage.
- [x] **Q14** (RG-0015) : les secrets sont masqués selon des motifs
  déterministes.

## Historique

- 2026-12-09 : création, suite au constat rapportHebdo-FONC-01. Choix de
  l'utilisateur au cadrage : les signaux (recadrages et interruptions, refus
  et erreurs d'outils, instructions répétées, reverts), un relevé lu par
  Claude à la demande, tous projets sur plusieurs semaines, nom
  `recadrages`.
- 2026-12-09 : Q1 à Q14 tranchées par l'utilisateur ; Q7 et Q8 tranchées sur
  observation des sessions réelles. Ajout de RG-0014 (commande en échec,
  Q4) et RG-0015 (masquage des secrets, Q14) ; RG-0004, RG-0005, RG-0006,
  RG-0009, RG-0010, RG-0011 et RG-0013 réécrites en conséquence. Toutes les
  RG restent en brouillon.
- 2026-12-09 : relecture avant validation, propositions acceptées par
  l'utilisateur. RG-0011 : nombre de semaines dans le nom du fichier,
  conservation précisée, synthèse définie, réservation des noms en `_`
  reportée dans rapportHebdo-RG-0010 (repassée en brouillon). RG-0002 :
  formes conjuguées des marqueurs, premier prompt d'une session reprise.
  RG-0014 : programme lancé normalisé. RG-0006 : mots et mots vides définis.
  RG-0001 : plus ancien prompt trouvé indiqué. RG-0004 : nom du hook.
  RG-0008 : date d'auteur. Nouveaux CA : RG-0001-CA-03, RG-0002-CA-04 et
  CA-05, RG-0011-CA-04 à CA-06, RG-0014-CA-03. Le regroupement de RG-0009
  reste à confirmer à sa validation (Q8).
- 2026-12-10 : règle de regroupement de RG-0009 confirmée par l'utilisateur
  telle qu'écrite (Q8). RG-0009 reste en brouillon jusqu'à la validation de
  la fiche.
- 2026-12-10 : fiche et RG-0001 à RG-0015 validées par l'utilisateur.
  Vocabulaire reporté dans le glossaire de `CONTEXT.md` (Q12).
- 2026-12-10 : RG-0014 complétée pour les affectations PowerShell, avec
  RG-0014-CA-04, à l'issue du cadrage technique (recadrages Q-T3, accord de
  l'utilisateur) ; repassée en brouillon.
- 2026-12-10 : RG-0014 revalidée par l'utilisateur.
- 2026-12-10 : revue fonctionnelle (`docs/revues/recadrages-fonc.md`) ;
  RG-0001 à RG-0015 vérifiées par l'utilisateur.
