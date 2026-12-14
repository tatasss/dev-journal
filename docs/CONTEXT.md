# dev-journal — Contexte

CLI qui produit chaque semaine un bilan markdown du travail fait avec Claude
Code, pour mesurer où Claude s'écarte des critères de qualité et ajuster les
règles. Conventions : `docs/workflow.md`.

## Glossaire

Rédigé à la main. Un terme défini ici a ce sens partout.

- **Session** : une conversation Claude Code principale, stockée dans un fichier
  `<uuid>.jsonl`. Un transcript de sous-agent n'est pas une session.
- **Prompt humain** : message tapé par l'utilisateur (voir rapportHebdo-RG-0004).
- **Recadrage** : intervention de l'utilisateur qui corrige la direction prise
  par Claude (refus, interruption, correction, revert).
- **Semaine** : du dimanche 11:00 au dimanche suivant 11:00, heure locale,
  alignée sur le reset hebdomadaire du forfait Claude ; désignée par la date
  de son dimanche de fin (voir rapportHebdo-RG-0001).
- **Projet ciblé** : le répertoire sur lequel porte un rapport.
- **Signal** : un événement relevé dans une session ou un dépôt : recadrage
  par le texte, interruption, refus d'outil, erreur d'outil, commande en
  échec, instruction répétée, revert (voir recadrages).
- **Occurrence** : une apparition d'un signal, datée, rattachée à une session
  et à un projet.
- **Motif** : un groupe d'occurrences jugées identiques ou proches par une
  règle déterministe (voir recadrages-RG-0009).
- **Relevé** : le fichier produit par la fonctionnalité recadrages.
- **Contrôle** : une règle vérifiable mécaniquement, codée dans dev-journal,
  désignée par un code (`C1`…) et un nom court ; ses réglages sont des
  paramètres (voir conformite).
- **Occasion** : une situation où un contrôle s'applique (un commit, une
  modification de fichier…), datée, rattachée à une session ou à un commit
  et à un projet.
- **Écart** : une occasion où la règle n'a pas été respectée.
- **Occasion indéterminée** : une occasion dont on ne peut pas dire si la
  règle a été respectée, faute d'information.
- **Taux de respect** : part des occasions déterminées qui ne sont pas des
  écarts (voir conformite-RG-0003).
- **Lancement de tests** : une commande shell lancée par Claude et reconnue
  comme lançant des tests (voir conformite-RG-0004).
- **Commit de session** : un commit du dépôt créé par une commande
  `git commit` de Claude dans une session (voir conformite-RG-0005).
- **Bilan de conformité** : le fichier produit par la fonctionnalité
  conformite.

## Index des règles de gestion

Généré à partir de `docs/features/*.md`. Ne pas éditer à la main.

<!-- index:debut -->
| RG | Intitulé | Fiche | Statut | CA |
|---|---|---|---|---|
| rapportHebdo-RG-0001 | Semaine couverte | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
| rapportHebdo-RG-0002 | Projet ciblé | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
| rapportHebdo-RG-0003 | Session de la semaine | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
| rapportHebdo-RG-0004 | Prompt humain | [rapportHebdo.md](features/rapportHebdo.md) | validée | 1 |
| rapportHebdo-RG-0005 | Consommation de tokens | [rapportHebdo.md](features/rapportHebdo.md) | validée | 2 |
| rapportHebdo-RG-0006 | Coût indicatif | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
| rapportHebdo-RG-0007 | Titre de session | [rapportHebdo.md](features/rapportHebdo.md) | validée | 1 |
| rapportHebdo-RG-0008 | Commits de la semaine | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
| rapportHebdo-RG-0009 | Tolérance au format | [rapportHebdo.md](features/rapportHebdo.md) | validée | 1 |
| rapportHebdo-RG-0010 | Fichier de rapport | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
| rapportHebdo-RG-0011 | Durée de conservation | [rapportHebdo.md](features/rapportHebdo.md) | validée | 2 |
| rapportHebdo-RG-0012 | Lancement programmé | [rapportHebdo.md](features/rapportHebdo.md) | validée | 3 |
<!-- index:fin -->
