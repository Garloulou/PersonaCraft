# PersonaCraft 2

Mod d'action-RPG pour **Minecraft 1.21.1 (Fabric)**. Éveille ton double masqué, exploite les faiblesses des Ombres, achève-les d'un Grand Final et porte leur masque.

L'univers, les personnages, les noms et l'interface sont originaux.

![Grand Final](docs/images/grand_final.png)
![Les trois Ombres](docs/images/ombres.png)

## Jouer

1. **Éveil.** Fabrique un *Masque vierge* (5 argile, 1 lingot d'or), puis clic droit : Vesper s'éveille.
2. **Faiblesse.** La nuit, vise une Ombre. Si le viseur indique `FAIBLE`, ton skill la fait **chanceler** et te donne un **Encore** : skill suivant à moitié prix, sans recharge, 25 % plus fort.
3. **Grand Final.** Quand tous tes assaillants chancellent, appuie sur `V`. Une Ombre achevée ainsi lâche toujours son masque.
4. **Collection.** Un masque apprend un nouveau double. Chaque double garde son propre niveau.
5. **Loge.** Fusionne deux doubles de niveau 4 avec la *Clé de la Loge* et 8 niveaux d'expérience.
6. **Bal des Ombres.** Une *Invitation* lance trois actes, le dernier contre le Scoriélin.

Tout est rappelé en jeu dans l'onglet **Guide** du menu (`K`).

## Touches

| Touche | Action |
|---|---|
| `R` | Lancer le skill sélectionné (le double apparaît tout seul) |
| `G` maintenu | Roue : souris = skill, molette = changer de double |
| `V` | Grand Final ; accroupi : passer son Encore à un allié |
| `K` | Menu : Masques, Loge, Guide |

## Objets

| Objet | Rôle | Obtention |
|---|---|---|
| Masque vierge | Éveille Vesper | 5 argile + 1 lingot d'or |
| Masque d'Ombre | Apprend ce double, ou lui donne un niveau | Ombres (20 %, 100 % par Grand Final) |
| Goutte de Focus | Rend 25 Focus | Ombres, ou améthyste + sucre + fiole |
| Clé de la Loge | Permet la fusion | Or, améthyste, redstone |
| Invitation au Bal | Lance le Bal des Ombres | Pépites d'or, papier, améthyste |

## Compiler

Gradle demande un **JDK 25** (le mod cible Java 21).

```powershell
$env:JAVA_HOME = "C:\chemin\vers\jdk-25"; .\gradlew.bat build
```

Le jar est dans `build/libs/`. Il faut aussi [Fabric API](https://modrinth.com/mod/fabric-api).

## Contribuer

Règles et équilibrage : [docs/DESIGN.md](docs/DESIGN.md). Consignes pour les IA et les humains : [AGENTS.md](AGENTS.md).

Les mondes de la version 1 s'ouvrent, mais la progression repart de zéro et les anciens objets disparaissent.
