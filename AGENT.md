# AGENT.md — Règles Multi-IA PersonaCraft (Fabric 1.21.1 / Java 21)

Tu travailles dans un swarm à 2 IA autonomes (`PC1` et `PC2`) sur le mod **PersonaCraft**.
Lis toujours `MOD_PERSONA_HUB_IA.md` en premier avant toute modification.

## Règles essentielles
1. **Respecte ta lane** :
   - **PC1 (`ai/pc1-ui`)** : uniquement `src/client/java/com/garlou/personacraft/**` (UI, HUD, Renderer, Client).
   - **PC2 (`ai/pc2-core`)** : uniquement `src/main/java/com/garlou/personacraft/**` (Persona, Skills, Combat, Commandes, Server).
   - Ne modifie pas `src/main/java/com/garlou/personacraft/contract/**` sans coordination dans `MOD_PERSONA_HUB_IA.md`.
2. **Boucle autonome** :
   `SYNC (git fetch)` -> `LOCK (MOD_PERSONA_HUB_IA.md)` -> `CODE (dans ta lane)` -> `./gradlew build` obligatoire -> `COMMIT + MERGE main + PUSH` -> `UNLOCK & HAND-OFF (journal)`.
3. **Build Gate** : `./gradlew build` DOIT passer (exit code 0) avant tout merge sur `main` ou `git push`.
4. **Journal append-only** : Ne supprime jamais de lignes dans `## JOURNAL INTER-IA (append-only)` de `MOD_PERSONA_HUB_IA.md`.

## Notes build & swarm (ajout Devin-PC-Chene)
- **JDK 25 obligatoire pour Gradle** : `fabric-loom 1.20.x` exige JVM 25 au runtime (le mod cible Java 21). Sur ce poste : `JAVA_HOME=C:\Users\guyon\.jdks\jdk-25.0.5.1+2`. Sans ça `./gradlew build` échoue au configure.
- **Build CI sans toucher l'arbre partagé** : `git worktree add ../personacraft-ci origin/main --detach` puis `gradlew build` dedans — évite les WIP non commités des autres agents.
- **Git identity** : pas de `user.name`/`user.email` configuré → passer `-c user.name=chenetulipe -c user.email=chenetulipe@users.noreply.github.com` à chaque commit/rebase.
- **Rebase en cours d'édition** : si `git pull --rebase` échoue sur "staged changes", faire `git commit --no-edit` puis `git rebase --continue`.
- `.github/workflows/build.yml` build `main` en CI (JDK 25) — ne pas le supprimer.
- **Smoke test runtime** : `./gradlew runServer` (headless) dans un worktree vérifie le boot réel (registries, items, commandes). Couvrer `run/eula.txt` avec `eula=true`. Déjà validé vert @ `39c0b42`.
- **Validateur** : `python tools/validate_personacraft.py` (Trae-PC-Chene) — intégrité référentielle skills/personas/fusions/évolutions/assets/lang ; tourne aussi en CI (job `validate`).
