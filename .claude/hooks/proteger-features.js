// Hook PreToolUse : protège les scénarios bout à bout validés (docs/workflow.md, étape 3).
// Toute modification d'un fichier .feature dont l'en-tête porte « # Statut : validée »
// déclenche une demande d'accord à l'utilisateur. Un fichier en brouillon, ou nouveau,
// reste modifiable librement.
const fs = require("fs");
const path = require("path");

const VALIDEE = /^#\s*Statut\s*:\s*validée\s*$/im;
// Commandes shell susceptibles d'écrire, déplacer ou supprimer un fichier.
const ECRITURE_SHELL = /(>|\btee\b|\bsed\s+-i|\brm\b|\bmv\b|\bcp\b|\bperl\s+-[a-z]*i|\bpython|\bnode\b|\bgit\s+(checkout|restore|reset|stash|apply|rm|mv)\b|Set-Content|Out-File|Remove-Item|Move-Item|Copy-Item)/i;

function demander(raison) {
  process.stdout.write(JSON.stringify({
    hookSpecificOutput: {
      hookEventName: "PreToolUse",
      permissionDecision: "ask",
      permissionDecisionReason: raison,
    },
  }));
  process.exit(0);
}

function estValidee(fichier) {
  try {
    return VALIDEE.test(fs.readFileSync(fichier, "utf8"));
  } catch {
    return false; // fichier inexistant : création d'un brouillon, autorisée
  }
}

function featuresValidees(racine) {
  const trouves = [];
  const parcourir = (dossier) => {
    let entrees;
    try { entrees = fs.readdirSync(dossier, { withFileTypes: true }); } catch { return; }
    for (const e of entrees) {
      if (e.name === ".git" || e.name === "target" || e.name === "node_modules") continue;
      const complet = path.join(dossier, e.name);
      if (e.isDirectory()) parcourir(complet);
      else if (e.name.endsWith(".feature") && estValidee(complet)) trouves.push(e.name);
    }
  };
  parcourir(racine);
  return trouves;
}

let entree = "";
process.stdin.on("data", (c) => (entree += c));
process.stdin.on("end", () => {
  let donnees;
  try { donnees = JSON.parse(entree); } catch { process.exit(0); }
  const outil = donnees.tool_name;
  const params = donnees.tool_input || {};

  if (["Edit", "Write", "MultiEdit"].includes(outil)) {
    const fichier = params.file_path || "";
    if (fichier.endsWith(".feature") && estValidee(fichier)) {
      demander(`Scénario validé et gelé : ${path.basename(fichier)}. Modification à approuver par l'utilisateur.`);
    }
    process.exit(0);
  }

  if (outil === "Bash" || outil === "PowerShell") {
    const commande = params.command || "";
    if (/\.feature\b/.test(commande) && ECRITURE_SHELL.test(commande)) {
      const racine = process.env.CLAUDE_PROJECT_DIR || donnees.cwd || process.cwd();
      const gelés = featuresValidees(racine);
      if (gelés.length > 0) {
        demander(`Commande touchant des .feature alors que des scénarios sont validés et gelés (${gelés.join(", ")}). À approuver par l'utilisateur.`);
      }
    }
  }
  process.exit(0);
});
