# recadrages — Revue fonctionnelle

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ b866d21
**Outils :** build ✓ · tests ✓ (479) · scénarios 84/84 · ArchUnit ✓

Livrables relus : `docs/features/recadrages.md` (chaque CA),
`src/test/resources/features/recadrages.feature`,
`src/test/java/dev/journal/bout_a_bout/EtapesRecadrages.java` (et les étapes
de rapportHebdo qu'elle réutilise), `docs/session-format.md`,
`git diff master...feat/recadrages` pour le hors périmètre.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 1 | 0 | 0 | 0 |
| mineur | 3 | 5 | 0 | 0 |

Complément du 2026-12-13 (`master` @ 636c2b4) : seconde recette réelle,
après le merge ; FONC-08 et FONC-09.

## Constats

### recadrages-FONC-01 — Le scénario RG-0007-CA-01 ne prouve pas l'absence d'instruction répétée

- **Gravité :** mineur
- **Catégorie :** test-faible
- **Localisation :** scénario `@recadrages-RG-0007-CA-01`, dernière étape ;
  `ProduireReleve.promptsDeLaPeriode`
- **Constat :** le scénario vérifie « le relevé ne liste aucune instruction
  répétée », fidèle au CA. Mais les deux prompts recopiés (« ajoute un cache
  aux sessions », « non, pas ça ») ont moins de 4 mots significatifs : ils ne
  sont jamais comparés (RG-0006). L'étape passerait même sans le
  dédoublonnage de RG-0007. Aucun test unitaire ne couvrait non plus ce cas
  au niveau de `ProduireReleve`.
- **Preuve :** non démontré comme défaut (le code est juste). Test ajouté
  `ProduireReleveTest.prompt_recopie_pas_une_instruction_repetee` : vert
  avec le code, rouge quand on retire le filtre `reprises.propre` de
  `promptsDeLaPeriode` (vérifié, puis code remis).
- **Décision :** corrigé (commit 5a739c2) : ajout pur d'un scénario étiqueté
  `@recadrages-RG-0007-CA-01` (« Un prompt recopié par une session reprise
  ne forme pas une instruction répétée », avec un prompt de 6 mots
  significatifs) et du test unitaire, inscrit dans `docs/tests/recadrages.md`.
  Le scénario existant n'est pas modifié.
- **Décision importante requise :** non

### recadrages-FONC-02 — « Session reprise » simulée par une session dupliquée (recadrages-TECH-12)

- **Gravité :** mineur
- **Catégorie :** scenario-infidele
- **Localisation :** `EtapesRecadrages.session_reprise` ; scénarios
  RG-0002-CA-05 et RG-0007-CA-01
- **Constat :** renvoyé par la revue technique. L'étape « une session …
  reprise depuis la session …, dont elle recopie les entrées » écrit une
  entrée `derived-from` avec `via: "fork"`. `session-format.md` observe
  `resume` (7 cas) comme `via` distinct et ne cite que `fork`, `clear` et
  `launch` parmi les sessions qui recopient des entrées. Le code ne lit pas
  `via` : il dédoublonne par identifiant d'entrée, et RG-0002 et RG-0007
  visent ensemble les sessions « reprise, dupliquée, vidée ou lancée ». Le
  comportement testé est le bon ; seule la forme simulée ne correspond pas au
  mot « reprise » du CA.
- **Preuve :** non démontré.
- **Décision :** accepté par l'utilisateur le 2026-12-10 (RG-0002 et RG-0007
  traitent ensemble les sessions reprises, dupliquées, vidées ou lancées ; le
  code ne lit pas `via`).
- **Décision importante requise :** non

### recadrages-FONC-03 — Interruption pendant une commande simulée sous une forme non observée

- **Gravité :** mineur
- **Catégorie :** scenario-infidele
- **Localisation :** étape « l'utilisateur arrête cette commande » ;
  scénarios RG-0003-CA-01 et RG-0005-CA-02
- **Constat :** l'étape écrit `[Request interrupted by user for tool use]`
  juste après l'appel, sans résultat d'outil. Cette forme n'est pas observée :
  `session-format.md` ne l'a vue qu'à la suite d'un refus par l'utilisateur,
  et le cadrage technique la reconnaît comme interruption « par analogie »
  (Q-T1). La forme observée d'une commande arrêtée par l'utilisateur
  (`Exit code 137` et notification de tâche `killed`) n'est couverte que par
  un test unitaire (`JsonlSourceJournauxTest`, RG-0003), par aucun scénario.
  Le sens du CA est respecté ; la donnée simulée n'est pas celle du terrain.
- **Preuve :** non démontré.
- **Décision :** corrigé (commit 518042f), option b choisie par l'utilisateur
  le 2026-12-10 : ajout pur de deux scénarios étiquetés
  `@recadrages-RG-0003-CA-01` et `@recadrages-RG-0005-CA-02`, avec la forme
  observée (`Exit code 137` et notification `killed`), et de l'étape
  « l'utilisateur arrête cette commande depuis la liste des tâches de
  l'application ». Les scénarios existants ne sont pas modifiés.
- **Décision importante requise :** non

### recadrages-FONC-04 — Résumés de compaction, sorties de `!…` et commandes `/…` lus comme prompts humains

- **Gravité :** majeur
- **Catégorie :** regle-mal-interpretee
- **Localisation :** `LectureJsonl.estPromptHumain` (reconnaissance partagée
  avec rapportHebdo, D-0022) ; rapportHebdo-RG-0004, recadrages-RG-0002,
  RG-0003, RG-0006
- **Constat :** vu à la recette réelle. rapportHebdo-RG-0004 (vérifiée) exclut
  des prompts humains les messages techniques internes, les commandes de
  Claude Code (`/…`) et les commandes shell (`!…`). La reconnaissance retient
  pourtant toute entrée `user` dont `origin.kind`, ou à défaut `turnOrigin`,
  vaut `human`. Trois formes réelles passent :
  - le résumé de compaction (« This session is being continued… »),
    `isCompactSummary: true`, sans `origin`, `turnOrigin: "human"` (14 sur
    16 observés) ;
  - la sortie d'une commande `!…` (`<bash-stdout>…`), sans `origin`,
    `turnOrigin: "human"` (11 observées) ;
  - une commande `/…` avec arguments (`<command-message>…`), `origin.kind:
    "human"` (5 sur 12 observées).

  Dans le relevé réel : 5 des 19 recadrages par le texte n'en sont pas
  (4 résumés de compaction, d'origine de plus de 10 000 caractères, et une
  commande `/…`) ; l'une des 2 instructions répétées est faite de sorties de
  `!…`. Les mêmes entrées comptent comme prompts dans les rapports de
  rapportHebdo (nombre de prompts, session « à cheval », semaine d'une
  session).
- **Preuve :** `JsonlSourceJournauxTest.resume_de_compaction`,
  `sortie_de_commande_shell`, `commande_claude_code` : rouges (vérifié en
  levant `@Disabled`), commités désactivés (commit 072d384).
- **Décision :** corrigé sur `feat/recadrages`, choix de l'utilisateur le
  2026-12-10 (« Ici, sur la branche ») : commits 404b247 (résumé de
  compaction), 11dafa4 (sortie de `!…`), 5888872 (commande `/…`), chacun
  avec sa preuve réactivée comme premier rouge. rapportHebdo-RG-0004 n'est
  pas modifiée : la reconnaissance partagée la respecte désormais, ce qui
  change aussi les rapports de rapportHebdo (prompts comptés). Tests de
  rapportHebdo inchangés et verts.
- **Décision importante requise :** oui, tranchée.

### recadrages-FONC-05 — Programme d'une commande mal nommé pour certaines formes de shell

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** `Programme` ; RG-0014
- **Constat :** vu à la recette réelle. Sur 37 motifs de commandes en échec,
  une dizaine portent un nom qui n'est pas un programme : `-q` et `-m` (une
  affectation bash dont la valeur est une substitution, `R=$(./mvnw -q …)`),
  `if`, `foreach`, `(Get-Command`, `$ws` (affectation PowerShell suivie d'un
  saut de ligne, que RG-0014 ne compte pas comme séparateur), et deux chaînes
  PowerShell affichées (`"…" + …`). RG-0014 ne prévoit pas ces formes : le
  code l'applique à la lettre. Environ 12 occurrences sur 115.
- **Preuve :** non démontré (RG-0014 respectée).
- **Décision :** accepté par l'utilisateur le 2026-12-10 ; RG-0014 inchangée.
- **Décision importante requise :** non (RG-0014 non complétée).

### recadrages-FONC-06 — Titres de motifs et masquages peu lisibles

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** `MarkdownReleve` (titre d'un motif de recadrage, de
  revert) ; `Masquage` ; RG-0009, RG-0011, RG-0015
- **Constat :** vu à la recette réelle.
  - Le titre d'un motif de recadrage est le prompt entier, jusqu'à
    1 000 caractères : certains titres font plusieurs lignes d'écran.
    FONC-04 en supprime les plus longs.
  - Un motif de revert affiche « 0 session », dans son titre et dans la
    synthèse : un revert n'est rattaché à aucune session (RG-0008), mais le
    chiffre se lit comme une anomalie.
  - Sur 55 masquages, une bonne partie sont des faux positifs : noms d'outils
    MCP contenant un identifiant, dossiers temporaires dont un segment fait
    32 caractères, mot qui suit « token » dans une phrase. Faux positifs
    acceptés par RG-0015 ; ils gênent un peu la lecture.
- **Preuve :** non démontré (format et RG respectés).
- **Décision :** accepté par l'utilisateur le 2026-12-10 ; format et RG
  inchangés.
- **Décision importante requise :** non.

### recadrages-FONC-07 — Code hors domaine peu découpé : méthodes longues et imbrications profondes

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** `MarkdownReleve` (`categorie` : trois `if` dans deux
  boucles), `JsonlSourceJournaux.lire` (une centaine de lignes),
  `ProduireReleve`, `JsonlSourceSessions.lire`, `LectureJsonl.parcourir`,
  `ConfigurationProperties` ; dans le domaine, `Programme`, `Detection`,
  `Contexte`, `InstructionsRepetees`
- **Constat :** signalé par l'utilisateur à la relecture du code. Mesure
  ponctuelle avec PMD 7 (complexité cognitive > 10, cyclomatique > 8,
  NCSS > 20 par méthode, `if` imbriqués > 2, NPath > 50), hors build :
  30 constats avant, 0 après.
- **Correction :** refactors sans changement de comportement, un commit par
  classe ou groupe de classes (020f8b9, 929ae73, eb13e4d, aa937cf, dc0a608,
  8845362, 81eff74, et le dernier pour `InstructionsRepetees`) : classes
  extraites (`LectureJournal`, `LectureResultat`, `LectureSession`,
  `SessionsAnalysees`, `ModeDEmploi`, `Synthese`, `Libelles`,
  `LignesDeTrace`, `Textes`, `Nombres`), `switch` exhaustifs sur les types
  scellés. Tests et scénarios inchangés et verts ; relevé réel produit
  avant et après identique octet pour octet. Code partagé avec rapportHebdo
  (`LectureJsonl`, `JsonlSourceSessions`, `ConfigurationProperties`) sous
  D-0022, tests de rapportHebdo inchangés.
- **Preuve :** mesure PMD (non démontré par un test : constat de lisibilité).
- **Décision :** correction demandée par l'utilisateur le 2026-12-10 (« refacto
  le plus possible »). Pour que ça ne revienne pas : D-0026, retenue par
  l'utilisateur le 2026-12-10 (PMD dans `verify`, `pmd-regles.xml`).
- **Décision importante requise :** oui (D-0026), prise.

### recadrages-FONC-08 — Erreurs d'outils à parties variables : un motif par occurrence

- **Gravité :** mineur
- **Catégorie :** resultat-inutile
- **Localisation :** RG-0009 (erreurs regroupées sur la première ligne du
  message, sans neutralisation, Q8)
- **Constat :** relevé du 2026-12-13 : 46 erreurs d'outils donnent
  36 motifs, dont 30 à une seule occurrence. Les erreurs des outils de
  navigateur portent des parties variables dans leur première ligne
  (coordonnées de clic, `ref_N`, identifiant de groupe d'onglets, durée,
  URL) : quatre « Failed to query tabs: No group with id: <n> » forment
  quatre motifs, de même pour « ref not found or stale: ref_<n> ». Q8 avait
  mesuré le 2026-12-09 que neutraliser nombres et chemins ne regroupait
  presque rien ; la mesure portait sur l'ensemble des erreurs, pas sur ces
  outils, apparus depuis. Une partie de ces erreurs vient aussi de
  l'application elle-même (`wrap_up` refusé), sans lien avec un écart de
  Claude.
- **Preuve :** non démontré (données réelles, règle 12).
- **Décision :** accepté par l'utilisateur le 2026-12-13 : le bruit est
  gardé, le lecteur rapproche lui-même ces motifs ; Q8 et RG-0009
  inchangées.
- **Décision importante requise :** oui (tranchée) → rouvrir Q8 et RG-0009,
  ou accepter le bruit.

### recadrages-FONC-09 — Revert affiché « 0 session »

- **Gravité :** mineur
- **Catégorie :** lisibilite
- **Localisation :** relevé, titres des reverts et ligne « Reverts » de la
  synthèse (RG-0008, RG-0009, RG-0011)
- **Constat :** un revert vient du `git log`, pas d'une session : son motif
  est titré « 1 occurrence, 0 session, 1 semaine » et la synthèse indique
  0 session. Exact, mais se lit comme une anomalie.
- **Preuve :** non démontré.
- **Décision :** accepté par l'utilisateur le 2026-12-13 ; RG-0011
  inchangée.
- **Décision importante requise :** oui, mineure (tranchée) → forme
  d'affichage.

## Fidélité des scénarios (revue fonctionnelle)

Les 43 CA ont chacun leur scénario, de même sens et avec les mêmes données
significatives, sauf les écarts ci-dessous. Différences jugées sans effet :
le chemin du hook (`D:/hooks/bloquer-git.js` au lieu de
`.claude/hooks/bloquer-git.js`, seul le nom compte) ; RG-0001-CA-01 vérifie
« 2 sessions, 2 projets » plutôt que la liste des sessions (le relevé ne
liste pas les sessions analysées, le compte exclut bien la session du
10 novembre).

| CA | écart constaté | jugement utilisateur |
|---|---|---|
| RG-0007-CA-01 | assertion « aucune instruction répétée » sans portée (FONC-01) ; scénario ajouté | corrigé, signalé à l'utilisateur |
| RG-0002-CA-05, RG-0007-CA-01 | « reprise » simulée par `via: "fork"` (FONC-02) | accepté |
| RG-0003-CA-01, RG-0005-CA-02 | arrêt d'une commande simulé sous une forme non observée (FONC-03) | option b : scénarios ajoutés avec la forme observée |

## Hors périmètre

Vérifié dans le diff : aucun appel à un modèle ; seuls les fichiers de
session de premier niveau sont lus (`LectureJsonl.lireDossier`, profondeur 2 :
les transcripts de sous-agents ne le sont pas) ; les accords ne produisent
aucun signal ; aucune annulation hors git ; pas de conservation des signaux
d'une semaine sur l'autre ; la commande `recadrages` n'est pas branchée sur le
lancement programmé (scénario RG-0013-CA-02) ; pas d'IHM. Les fichiers de
rapportHebdo touchés le sont par refactor sans changement de comportement
(D-0022, D-0024) : `rapportHebdo.feature` et ses tests unitaires sont
inchangés.

## Recette réelle (revue fonctionnelle)

Lancée le 2026-12-10 avec l'accord de l'utilisateur, par
`target\dev-journal.cmd recadrages`, sans option : 4 semaines se terminant le
dimanche 6 décembre 2026 (dernière semaine complète). Le relevé est resté
dans le dossier central de l'utilisateur ; rien n'en est recopié ici.

- Mode d'emploi : 58 sessions, 5 projets ; plus ancien prompt humain trouvé
  le 13 novembre (le début de la période est purgé, comme prévu par
  RG-0001) ; aucune ligne ignorée ; 55 masquages.
- Synthèse : 19 recadrages par le texte, 3 interruptions, 18 refus
  (5 motifs), 46 erreurs d'outils (36 motifs), 115 commandes en échec
  (37 motifs), 2 instructions répétées, 1 revert co-écrit par Claude.
- Constats : FONC-04, FONC-05, FONC-06.
- Relancée après la correction de FONC-04 (build ✓, 479 tests, scénarios
  82/82) : mêmes 58 sessions ; 14 recadrages par le texte au lieu de 19,
  1 instruction répétée au lieu de 2, 47 masquages au lieu de 55 ; plus aucun
  résumé de compaction, sortie de `!…` ni commande `/…` dans le relevé.
- Faux positifs des marqueurs (Q2 : liste à ajuster après la première
  recette) : « arrêter » dans « on va s'arrêter là pour cette session »,
  « annule » dans une réponse à une question de Claude. Réglable par
  `recadrages.marqueurs`, sans changement de code.
- Hors du sujet de la session : le lanceur `dev-journal.cmd` (rapportHebdo,
  D-0007) affiche « 'm' n'est pas reconnu… » avant de produire le relevé ;
  son commentaire `rem` contient des lettres accentuées en UTF-8, que `cmd`
  lit mal. Sans effet sur le résultat. À corriger à part (règle 13).

Jugement de l'utilisateur, le 2026-12-10 : relevé accepté après la
correction de FONC-04 et les décisions ci-dessus ; RG-0001 à RG-0015 passées
à `vérifiée` par l'utilisateur (« Oui, toutes vérifiées »).

### Seconde recette, 2026-12-13 : usage du relevé

Lancée à la demande de l'utilisateur après le merge (`master` @ 636c2b4),
sans option : mêmes 4 semaines se terminant le 6 décembre, mêmes
58 sessions et 5 projets, synthèse identique à la relance du 2026-12-10.
Les sessions de dev-journal, presque toutes de la semaine se terminant le
13 décembre, ne sont pas encore dans la période. Cette fois, le relevé a été
lu par Claude pour en tirer des propositions, ce qui est son usage
(FONC-01 de rapportHebdo).

- Propositions tirées, à la décision de l'utilisateur, hors dev-journal :
  ne pas tenter `git push` ni `git add -A`, bloqués par un hook (refus
  `block-dangerous-git` : 11 occurrences, 8 sessions, 3 semaines) ;
  modifier les fichiers par l'outil d'édition, pas par script `python -`,
  `sed -i` ou heredoc (commandes en échec `python` et `cat`, deux refus du
  classifieur sur des copies de sauvegarde) ; sous Windows, appeler le
  Python de l'environnement virtuel ou `py`, pas `python` (code de
  sortie 49).
- Jugement : le relevé permet de dégager des règles ; le résultat attendu
  par FONC-01 est atteint pour les refus et les commandes en échec.
- Toujours présents, déjà jugés le 2026-12-10 : faux positifs des
  marqueurs (environ 10 recadrages par le texte sur 14, surtout « arrêter »
  pour clore une session ; réglable par `recadrages.marqueurs`), tests
  rouges du TDD parmi les commandes en échec (voulu, Q4), noms de
  programme mal lus pour certaines formes de shell (FONC-05).
- Nouveaux constats : FONC-08, FONC-09.
- Limite observée : le relevé ne montre un écart aux règles d'un projet
  (un `git add -A`, par exemple) que lorsqu'un hook ou l'utilisateur
  l'arrête ; mesurer le respect des règles elles-mêmes sort du périmètre de
  recadrages.
