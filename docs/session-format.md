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

→ Le recadrage humain passe surtout par **le texte des prompts** (« non »,
« pas ça », « annule »…), pas par des refus d'outils. À traiter en v1 par
heuristiques lexicales ; les reverts viennent de `git log`.

## Prochaine étape (v0)

Lister les sessions principales de la semaine (par `timestamp`), avec : projet
(`cwd`), titre, début/fin, nb de prompts humains, tokens dédupliqués, coût
(dernier `cost-state`), PR liées ; + `git log` du projet ciblé → markdown.
