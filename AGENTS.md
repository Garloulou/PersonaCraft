# Consignes pour toute IA (et tout humain) qui reprend PersonaCraft

Ce fichier fait autorité. En cas de contradiction avec un autre document, c'est lui qui a raison.

## Avant de coder

1. `git pull --ff-only`. Le dossier local a déjà eu 147 commits de retard : ne travaille jamais sur une base ancienne.
2. Lis [docs/DESIGN.md](docs/DESIGN.md) (règles du jeu), puis [MOD_PERSONA_HUB_IA.md](MOD_PERSONA_HUB_IA.md) (qui fait quoi, prochaines tâches).
3. Inscris ta tâche dans le hub et pousse cette ligne avant de commencer.

## Ordres

- **Une tâche = une branche = un commit qui marche.** Pas de commits de verrouillage en boucle.
- **Le serveur décide.** Le client n'envoie que des intentions (`Net.Action`) ; possession, coût et portée sont vérifiés dans `PersonaService` et `CombatEngine`.
- **Aucun texte en dur.** Tout passe par `fr_fr.json` **et** `en_us.json`.
- **Aucune couleur ni forme d'interface hors de `Draw.java`.**
- **Ne modifie pas à la main** les fichiers de `geo/`, `textures/` et `models/item/` : ils sont produits par `tools/gen_assets.py`.
- **N'ajoute pas de touche.** Quatre suffisent ; passe par la roue ou le menu.
- **Créations originales uniquement** (voir DESIGN).
- **Regarde tes captures d'écran** avant d'annoncer qu'un visuel est terminé. « Ça compile » ne veut pas dire « ça marche ».
- **Dis ce que tu n'as pas testé** dans le journal du hub.

## Vérifier (obligatoire avant de pousser)

Gradle demande un JDK 25 dans `JAVA_HOME` (le mod cible Java 21). Commandes Git Bash :

```bash
python tools/validate.py
bash gradlew build
bash tools/showcase.sh
```

`showcase.sh` ouvre deux vrais clients Minecraft en parallèle (environ 1 min, 1 Go chacun), joue un scénario, affiche `PASS` ou `FAIL` et enregistre ses captures dans `run/showcase-*/screenshots/`. Toute nouvelle règle de jeu mérite un `check(...)` dans `Showcase.java`.

## Carte du code

| Dossier | Rôle |
|---|---|
| `src/main/.../persona/Personas.java` | **Source unique du contenu** : skills, doubles, fusions |
| `src/main/.../persona/PersonaService.java` | Progression, équipement, fusion, synchronisation |
| `src/main/.../combat/CombatEngine.java` | Lancer, chancelant, Encore, Grand Final, ciblage |
| `src/main/.../combat/Affinities.java` | Faiblesses des mobs vanilla et des Ombres |
| `src/main/.../combat/ShadowBall.java` | Bal des Ombres |
| `src/main/.../entity/` | `ShadowMob` (ennemis), `PersonaEntity` (double invoqué), `EruptionGoal` (attaque annoncée) |
| `src/main/.../registry/` | Objets, entités, apparition naturelle, effet |
| `src/main/.../net/Net.java` | Tous les paquets |
| `src/client/.../client/model/` | Chargement des designs 3D et animations |
| `src/client/.../client/ui/` | `Draw` (charte), `Hud`, `WheelScreen`, `MenuScreen` |
| `src/showcase/` | Banc d'essai, absent du jar publié |

## Recettes

**Ajouter un double**
1. `Personas.java` : une ligne `persona("id", affinités, skills…)`.
2. `tools/gen_assets.py` : une fonction qui renvoie ses pièces, une palette, une icône `mask_id`, l'appel dans `__main__`. Lance le script.
3. Langues : `persona.`, `hint.` et `item.personacraft.mask_id`.
4. `python tools/validate.py` liste ce qui manque.

Le modèle s'anime seul si les pièces s'appellent `head`, `body`, `arm_r`, `arm_l`, `leg_r`, `leg_l`, `halo`, `crest`, `tail`, `core`.

**En faire aussi une Ombre** : type d'entité du même id dans `ModEntities` (attributs, apparition), œuf dans `ModItems` et `gen_assets.py`, rendu dans `PersonaCraftClient`, table de butin `loot_table/entities/id.json`, langue `entity.`.

**Ajouter un skill** : une ligne `skill(...)` dans `Personas.java` et sa traduction `skill.`.

## Pièges connus

- `registerGoals()` s'exécute **avant** la fin du constructeur du mob : n'y lis aucun champ initialisé par ta classe.
- Une source de dégâts sans attaquant (`magic()`) ne donne ni butin ni XP : utilise `SKILL_DAMAGE` avec le joueur.
- Les effets de potion des autres entités ne sont pas envoyés au client : passe par `SynchedEntityData`, comme `STAGGERED`.
- N'envoie pas l'état à chaque tick : `Net.Sync` contient des durées que le client décompte seul.
