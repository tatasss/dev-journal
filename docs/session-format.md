# Format des sessions Claude Code (observé le 2026-12-09)

Format non documenté et instable : tout ce qui suit vient de l'observation de
222 fichiers (`~/.claude/projects`, Claude Code desktop + CLI). Le parseur doit
**ignorer les types et champs inconnus** et ne jamais échouer sur eux.

## Arborescence

```
~/.claude/projects/
  <cwd encodé>/                       ex. D--dev-claude-dev-journal  (D:\dev\claude\dev-journal)
    <sessionId>.jsonl                 session principale (61 fichiers)
    <sessionId>/subagents/agent-*.jsonl   transcripts de sous-agents (161 fichiers)
    <sessionId>/tool-results/*.txt    sorties d'outils déportées
    memory/*.md                       mémoire persistante
```

- Encodage du dossier : `:` `\` `/` → `-`. **Non réversible** (un `-` dans le nom
  est ambigu) → prendre le vrai chemin dans le champ `cwd` des entrées.
- v0 : ne lire que les fichiers principaux (`*/<uuid>.jsonl`, pas `subagents/`).

## Lignes

Une ligne = un objet JSON, discriminé par `type`. UTF-8 (attention à la console
Windows, pas aux fichiers). 26 types observés ; ceux qui comptent :

| type | utilité | champs clés |
|---|---|---|
| `user` | prompts humains, résultats d'outils, refus | `message.content`, `origin`, `turnOrigin`, `promptSource`, `permissionDecision`, `toolDenialKind`, `isMeta`, `timestamp`, `cwd`, `gitBranch` |
| `assistant` | réponses, appels d'outils, tokens | `requestId`, `message.model`, `message.usage`, `message.content[]` (`text`/`thinking`/`tool_use`) |
| `system` | durées, erreurs API, compactions | `subtype` : `turn_duration`, `api_error`, `compact_boundary`, `stop_hook_summary`… |
| `cost-state` | coût cumulé de la session | `totalCostUSD`, `modelUsage{model:{inputTokens, outputTokens, cache*…}}`, `totalLinesAdded/Removed`, `totalDuration` |
| `ai-title` / `custom-title` | titre de session | `aiTitle` / `customTitle` (répétés, prendre le dernier) |
| `pr-link` | PR liée | `prNumber`, `prUrl`, `prRepository` |
| `permission-mode` / `mode` | mode (auto, plan…) | `permissionMode` / `mode` |

Bruit à ignorer en v0 : `api-request*`, `data-flow-*`, `attachment`,
`file-history-*`, `queue-operation`, `atis-latch`, `last-prompt`, `agent-name`,
`relocated`, `session-owner`, `tools-used`, `derived-from`.

## Pièges

1. **Tokens dupliqués** : un appel API produit 1 à 6 entrées `assistant` (une par
   bloc de contenu), toutes avec le **même `usage`** (vérifié : 0 divergence sur
   7808 cas). → **dédupliquer par `requestId`** avant de sommer.
2. **Prompt humain** ≠ toute entrée `user`. Critère retenu :
   `origin.kind == "human"` (ou `turnOrigin == "human"`) et `message.content`
   texte. Les autres origines : `peer`, `task_notification`, `auto_continuation`,
   `host_synthetic`, résultats d'outils (`tool_result`), `isMeta: true`.
   `promptSource` : `sdk` (desktop), `typed` (CLI), `suggestion_accepted`, `system`.
3. **`cost-state`** : 0 à 5 par session, cumulatif → prendre le **dernier**.
   Absent dans 8/61 sessions → recalculer depuis `usage` en secours. Sur forfait
   Pro le montant USD est indicatif (équivalent API), pas une dépense réelle.
4. `<synthetic>` comme `model` : messages d'erreur locaux, à exclure des tokens.

## Signaux de « recadrage »

| signal | où | volume observé |
|---|---|---|
| Refus par hook (ex. `block-dangerous-git.js`) | `permissionDecision.decision == "reject"`, `source: "hook"`, `toolDenialKind: "permission-rule"` | 15 |
| Refus classifieur mode auto | `reasonType: "classifier"`, `toolDenialKind: "automode-blocked"`, `classifierCategory` | 6 |
| Refus safety check | `reasonType: "safetyCheck"` | 2 |
| Interruption utilisateur | texte `[Request interrupted by user]` | 2 |
| Accord ponctuel humain | `source: "user_temporary"` | 123 |
| Refus humain explicite d'un outil | `decision: reject, source: user` | **0 observé** (mode auto quasi permanent) |

Forme de `permissionDecision` (relevé des clés le 2026-12-10) : un objet
`{decision, source, reasonType?, reasonCode?, ruleSource?, grantScope?,
classifierCategory?}` porté par l'entrée `user` du `tool_result`. Les refus
ont `decision: "reject"` et `reasonType` dans l'objet : `hook` (source
`hook`), `classifier` (source `config`, avec `classifierCategory`),
`safetyCheck` (source `config`). Les accords ont `decision: "accept"`, avec
`reasonType` `classifier`, `mode`, `rule`, `other`, `hook` ou sans, ou
`source: "user_temporary"`.

→ Le recadrage humain passe surtout par **le texte des prompts** (« non »,
« pas ça », « annule »…), pas par des refus d'outils. À traiter en v1 par
heuristiques lexicales ; les reverts viennent de `git log`.

## Sessions liées et entrées recopiées (observé le 2026-12-09, 67 sessions)

- Une entrée `derived-from` (`sessions[]` : `id` de la session source, `via`)
  relie une session à celle dont elle vient. `via` observés : `launch` (14),
  `compact` (13), `clear` (11), `resume` (7), `fork` (6). Avec `compact` et
  `resume`, `id` est la session elle-même (`resume` vérifié le 2026-12-13 :
  7 sur 7) : une session reprise continue le même fichier et ne recopie
  aucune entrée dans une autre session.
- Les sessions issues de `fork`, `clear` et `launch` peuvent **recopier** des
  entrées de leur source : même `uuid`, même `timestamp`. 1 462 `uuid` sur
  34 200 apparaissent dans plusieurs fichiers.
- Un même texte de prompt humain avec des `uuid` différents correspond à de
  vrais renvois par l'utilisateur, à des moments différents.
- → Dédoublonner par `uuid` toute analyse qui traverse plusieurs sessions
  (recadrages-RG-0007).

## Erreurs d'outils (observé le 2026-12-09)

- Un résultat d'outil en erreur est un bloc `tool_result` avec
  `is_error: true` ; 206 sur les sessions présentes.
- 130 commencent par `Exit code <n>` : commande shell exécutée, terminée en
  échec (tests rouges compris).
- Les messages `<tool_use_error>…` (texte à remplacer introuvable, fichier
  non lu avant écriture, fichier modifié depuis la lecture) ont un texte fixe.
- Les refus apparaissent **aussi** comme des résultats en erreur :
  `PreToolUse:<outil> hook error: [<commande du hook>]: BLOCKED: "<commande>" …`
  pour un hook, `… denied by the Claude Code auto mode classifier. Reason:
  [<catégorie>] …` pour le classifieur, `… denied by a built-in Claude Code
  safety check …` pour la vérification de sécurité. Le message contient la
  commande refusée : il ne sert pas tel quel de clé de regroupement.

## Interruptions et refus par l'utilisateur (session d'essai du 2026-12-10)

Observé sur une session jetable créée exprès (`D:\dev\essai-recadrages`),
en mode de permission `default` :

- **Refus d'une permission par l'utilisateur** : le `tool_result` a
  `is_error: true` et le texte fixe `The user doesn't want to proceed with
  this tool use. The tool use was rejected …` ; l'entrée porte
  `toolDenialKind: "user-rejected"` et `toolUseResult: "User rejected tool
  use"`, mais **pas** de `permissionDecision`. Elle est suivie d'une entrée
  `user` dont le bloc texte est `[Request interrupted by user for tool use]`
  (sans `origin` humain) : ce marqueur accompagne le refus, ce n'est pas une
  interruption de plus.
- **Commande arrêtée par l'utilisateur depuis la liste des tâches** de l'app :
  le `tool_result` est `Exit code 137` suivi de la sortie partielle
  (`is_error: true`), sans aucun `[Request interrupted …]` ; Claude reprend
  la main ensuite. La cause n'apparaît que dans une entrée `queue-operation`
  (et un `attachment` `queued_command`) contenant une `<task-notification>`
  avec le `tool-use-id` de la commande, `<status>killed</status>` et le
  résumé `stopped by the user or by the app connected to this session`.
  Forme : `{"type":"queue-operation","operation":"enqueue"|"remove",
  "content":"<task-notification>…<tool-use-id>toolu_…</tool-use-id>…
  <status>killed</status>…</task-notification>"}` (une commande terminée
  normalement donne `<status>completed</status>`).
- Accord ponctuel : `permissionDecision` `{decision: accept, source:
  user_temporary, grantScope: once}`.
- Une commande `Start-Sleep` seule est bloquée par Claude Code
  (`<tool_use_error>Blocked: standalone Start-Sleep …`), puis relancée en
  arrière-plan : il n'y a alors plus rien à interrompre.
- Non observés : une interruption par Échap ou par le bouton Stop **pendant**
  un outil au premier plan, et un refus accompagné d'une consigne.

## Appels d'outils, tests et commits (observé le 2026-12-13, 81 sessions)

Relevé pour la fonctionnalité conformite, sur les sessions principales du
2026-11-13 au 2026-12-13. Comptages seulement.

- **Doublons d'appels** : un appel d'outil recopié dans une session reprise
  garde son `id` (`toolu_…`) ; 9 872 blocs `tool_use` Bash/PowerShell, mais
  5 289 `id` distincts. Dédoublonner par `id` d'appel (en plus de l'`uuid`
  d'entrée), et apparier chaque `tool_result` par `tool_use_id` : 1 seul appel
  shell sans résultat.
- **Outils d'écriture** : `Edit` (`file_path`, `old_string`, `new_string`,
  `replace_all`) et `Write` (`file_path`, `content`) ; `MultiEdit` et
  `NotebookEdit` jamais observés. Shell : `Bash` et `PowerShell` (`command`,
  `description`, `timeout`, `run_in_background`).
- **`toolUseResult` d'une commande shell** (objet, porté par l'entrée `user`
  du résultat) : `stdout`, `stderr`, `interrupted`, `isImage`,
  `noOutputExpected`, et selon les cas :
  - `bashEditDiff` (891) : fichiers modifiés par la commande, relevés par
    Claude Code : `{changedFiles[], files[{filePath, hunks[], created?,
    deleted?}], moreFiles, changedLines?}`. Programmes en cause : `python`
    (434), `sed` (156), `cat` (106), `git` (74 : checkout, merge…), `mkdir`,
    `rm`, `mvnw`, `npm`… → une écriture par script est observable sans
    deviner la commande ; les opérations git en produisent aussi.
  - `hiddenRunFailure` : `"tests"` (173) ou `"other"` (2). Claude Code
    signale un échec que le code de sortie cache : toujours avec le code 0,
    presque toujours sur une commande de tests passée dans un tube
    (`mvnw test | tail`). 1 112 lancements de tests sur 1 144 ont un tube :
    **le code de sortie seul ne dit pas si les tests sont rouges**. Champ
    non documenté, sémantique déduite.
  - `backgroundTaskId` / `backgroundOutputPath` : commande en arrière-plan ;
    le résultat immédiat est `Command running in background…`, l'issue n'est
    connue que par la `<task-notification>` (`queue-operation`), où seul
    `<status>completed</status>` a été observé pour un lancement de tests.
  - `gitOperation` (70) : `{pr: {action: created|edited, number, url}}` ou
    `{branch: {action: merged, ref}}` ; ne couvre pas les commits.
  - `returnCodeInterpretation` : `"No matches found"` (grep sans résultat).
- **Sortie de Maven** : 4 lancements `mvnw` sur 5 n'ont dans leur sortie ni
  `BUILD SUCCESS`/`BUILD FAILURE` ni `Tests run:` (sortie coupée par `tail`
  ou `-q`) : la sortie ne suffit pas non plus à dire rouge ou vert.
- **`git commit`** : 537 commandes, dont 528 réussies (code 0), 7 refusées,
  2 en échec. Le message passe par heredoc (332), `-m` (188) ou `-F` (13).
  Aucune sortie ne garde la ligne `[<branche> <sha>]` exploitable (commandes
  enchaînées, `git log` ajouté…) : le sha ne se lit pas dans la session.
  **Rattachement par l'heure** : sur les 306 commits réussis des sessions de
  dev-journal, 291 ont exactement un commit du dépôt (`git log --all`,
  date de commit) entre le début de la commande et son résultat (± 1 s),
  12 en ont deux (commits enchaînés dans une commande), 3 aucun.
- **Branche** : le champ `gitBranch` de l'entrée donne la branche du
  répertoire courant au moment de l'appel : 6 commits réussis sur `master`,
  522 ailleurs.
- **Projet d'une session en worktree** : `cwd` vaut
  `<dépôt>/.claude/worktrees/<nom>`, dont la racine git est le worktree
  lui-même, pas le dépôt (21 commits de dev-journal faits ainsi).
- **`git add` global** (`-A`, `--all`, `.`) : 230 commandes, 2 refusées par
  un hook ; aucune après le 2026-12-09.
- **Écriture par script** (formes reconnues dans la commande, avec ou sans
  `bashEditDiff`) : `python` sur l'entrée standard 722, `sed -i` 442,
  `cat >` 297, redirection d'un heredoc 258, `python -c` 51, `echo >` 21,
  `Set-Content`/`Out-File`/`Add-Content` 7. Concentrée sur un projet ; dans
  dev-journal, 2 commandes ont modifié des fichiers hors git contre
  1 648 appels `Edit`/`Write`.

## Prochaine étape (v0)

Lister les sessions principales de la semaine (par `timestamp`), avec : projet
(`cwd`), titre, début/fin, nb de prompts humains, tokens dédupliqués, coût
(dernier `cost-state`), PR liées ; + `git log` du projet ciblé → markdown.
