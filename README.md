# Mini-Projet JADE — Enchère Multi-Agents (Partie 1)
## M1 SII — Module Agents Technology — USTHB 2025-2026
### *by melissa jouda **

---

## Structure du projet

```
jade-auction/
├── lib/
│   └── jade.jar          ← À télécharger (voir ci-dessous)
├── src/
│   └── auction/
│       ├── SellerAgent.java     ← Agent vendeur
│       ├── BuyerAgent.java      ← Agent acheteur (instancié 3 fois)
│       └── AuctionLauncher.java ← Point d'entrée / lancement des containers
├── bin/                   ← Créé automatiquement par la compilation
├── run.sh                 ← Script Linux/Mac
└── run.bat                ← Script Windows
```

---

## Prérequis

1. **Java JDK 8 ou supérieur** — vérifier avec `java -version`
2. **JADE** — télécharger `jade.jar` depuis :
   - https://jade.tilab.com/download/jade/license/jade-all-in-one/
   - Placer `jade.jar` dans le dossier `lib/`

---

## Compilation & Exécution

### Linux / Mac
```bash
chmod +x run.sh
./run.sh
```

### Windows
```bat
.\run.bat
```

### Manuellement (toutes plateformes)
```bash
# Compiler
javac -cp lib/jade.jar -d bin src/auction/*.java

# Lancer
java -cp "bin:lib/jade.jar" auction.AuctionLauncher
# Windows : java -cp "bin;lib/jade.jar" auction.AuctionLauncher
```

---

## Architecture des containers JADE

```
JVM
 ├── Main Container  (port 1099)
 │    ├── DF (Directory Facilitator)
 │    ├── AMS (Agent Management System)
 │    └── Vendeur          ← SellerAgent
 │
 └── BuyersContainer       ← Container fils (même JVM, nœud différent)
      ├── Acheteur1        ← BuyerAgent (budget 750€)
      ├── Acheteur2        ← BuyerAgent (budget 900€)
      └── Acheteur3        ← BuyerAgent (budget 650€)
```

L'interface graphique JADE (GUI) est activée — elle s'ouvre automatiquement
et vous permet de visualiser les agents et les messages ACL échangés.

---

## Scénario d'enchère (conforme au sujet)

| Étape | Description |
|-------|-------------|
| 1 | Le vendeur met un produit en vente (`Laptop Gaming`) |
| 2 | Le vendeur annonce le prix d'ouverture (500 €) via un message **CFP** |
| 3 | Chaque acheteur répond : **PROPOSE** (offre) ou **REFUSE** (abandon) |
| 4 | Le vendeur diffuse la meilleure offre via **INFORM** |
| 5 | Les étapes 2-4 se répètent jusqu'à : tous les acheteurs se retirent, ou 30s écoulées |
| 6 | Si la meilleure offre ≥ prix réserve (700€) → **VENDU** ; sinon → **PAS DE VENTE** |

---

## Messages ACL utilisés

| Message | Émetteur | Contenu | Signification |
|---------|----------|---------|---------------|
| `CFP` | Vendeur → Acheteurs | `CFP:<prix>:<produit>` | Demande d'offre |
| `PROPOSE` | Acheteur → Vendeur | `BID:<montant>` | Offre de prix |
| `REFUSE` | Acheteur → Vendeur | `OVER_BUDGET` | Abandon |
| `INFORM` | Vendeur → Acheteurs | `HIGHEST:<prix>:<nom>` | Meilleure offre actuelle |
| `ACCEPT_PROPOSAL` | Vendeur → Gagnant | `WON:<prix>:<produit>` | Victoire |
| `REJECT_PROPOSAL` | Vendeur → Perdants | `LOST:<prix>:<gagnant>` | Défaite |

---

## Paramètres configurables (dans AuctionLauncher.java)

```java
// Dans SellerAgent.java :
private String productName   = "Laptop Gaming";
private double startingPrice = 500.0;    // Prix d'ouverture
private double reservePrice  = 700.0;    // Prix réserve SECRET
private long auctionDurationMs = 30_000; // Durée max : 30 secondes

// Dans AuctionLauncher.java, arguments des acheteurs :
// new Object[]{"budget", "incrément_min", "incrément_max"}
new Object[]{"750", "15", "40"}   // Acheteur1 : budget 750€, +15 à +40€
new Object[]{"900", "20", "60"}   // Acheteur2 : budget 900€, +20 à +60€
new Object[]{"650", "10", "30"}   // Acheteur3 : budget 650€, +10 à +30€
```

---

## Exemple de sortie console

```
========================================
  VENDEUR [Vendeur] démarré
  Produit      : Laptop Gaming
  Prix départ  : 500.0 €
  Prix réserve : [SECRET]
========================================

[ACHETEUR Acheteur1] démarré | Budget max : 750.0 € | Incrément : 15.0-40.0 €
[ACHETEUR Acheteur2] démarré | Budget max : 900.0 € | Incrément : 20.0-60.0 €
[ACHETEUR Acheteur3] démarré | Budget max : 650.0 € | Incrément : 10.0-30.0 €

--- ROUND 1 ---
[VENDEUR] Prix actuel : 500.0 €
[ACHETEUR Acheteur1] Offre : 527.34 € pour 'Laptop Gaming'
[ACHETEUR Acheteur2] Offre : 548.21 € pour 'Laptop Gaming'
[ACHETEUR Acheteur3] Offre : 514.67 € pour 'Laptop Gaming'
[VENDEUR] Offre reçue de Acheteur1 : 527.34 €
[VENDEUR] Offre reçue de Acheteur2 : 548.21 €
[VENDEUR] Offre reçue de Acheteur3 : 514.67 €
[VENDEUR] Meilleure offre diffusée : 548.21 € par Acheteur2

--- ROUND 2 ---
...

========================================
       CLÔTURE DE L'ENCHÈRE
  Produit        : Laptop Gaming
  Prix réserve   : 700.0 €  [RÉVÉLÉ]
  Meilleure offre: 742.56 €
  RÉSULTAT       : VENDU à Acheteur2 pour 742.56 €
========================================

🏆 [ACHETEUR Acheteur2] J'AI GAGNÉ l'enchère !
   Produit : Laptop Gaming
   Prix    : 742.56 €
```
