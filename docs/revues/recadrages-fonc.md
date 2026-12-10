# recadrages — Revue fonctionnelle

**Date :** 2026-12-10
**Branche / commit relu :** feat/recadrages @ b866d21
**Outils :** build ✓ · tests ✓ (476) · scénarios 82/82 · ArchUnit ✓

Livrables relus : `docs/features/recadrages.md` (chaque CA),
`src/test/resources/features/recadrages.feature`,
`src/test/java/dev/journal/bout_a_bout/EtapesRecadrages.java` (et les étapes
de rapportHebdo qu'elle réutilise), `docs/session-format.md`,
`git diff master...feat/recadrages` pour le hors périmètre.

## Synthèse

| gravité | corrigé | accepté | rejeté | à discuter |
|---|---|---|---|---|
| bloquant | 0 | 0 | 0 | 0 |
| majeur | 0 | 0 | 0 | 0 |
| mineur | 1 | 0 | 0 | 2 |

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
- **Décision :** à discuter.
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
- **Décision :** à discuter.
- **Décision importante requise :** non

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
| RG-0007-CA-01 | assertion « aucune instruction répétée » sans portée (FONC-01) ; scénario ajouté | |
| RG-0002-CA-05, RG-0007-CA-01 | « reprise » simulée par `via: "fork"` (FONC-02) | |
| RG-0003-CA-01, RG-0005-CA-02 | arrêt d'une commande simulé sous une forme non observée (FONC-03) | |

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

À faire, avec l'accord de l'utilisateur.
