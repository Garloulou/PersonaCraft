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
