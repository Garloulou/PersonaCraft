# PersonaCraft

A Persona-inspired RPG combat mod for **Minecraft Fabric 1.21.1** (Java 21).
Summon Personas, cast elemental skills, fuse Personas in the Velvet Room,
hunt night Shadows and awaken ultimate forms.

Built by a multi-AI swarm — see `MOD_PERSONA_HUB_IA.md` for the inter-AI journal
and `AGENT.md` for lane rules.

## Features

- **10 Personas** — Arsène, Pixie, Jack Frost, Orphéus, Izanagi, Johanna,
  Milady, Alice, Yoshitsune, Satanael — each with its own Arcana, stats and
  skill set, plus **Velvet Fusion** recipes to create new ones.
- **Elemental skills** — Physical, Fire, Ice, Electric, Wind, Psychic, Nuclear,
  Bless, Curse and Almighty (Megido) with per-entity type **affinities**
  (WEAK / NORMAL / RESIST / NULL).
- **Arcana passives** — gameplay bonuses while a Persona is summoned
  (regen, damage boost, SP regen, XP bonus, ...).
- **Progression** — XP, levels, SP/HP pools, skill cooldowns, `1 MORE!` buff,
  All-Out Attack, Second Awakening.
- **Shadow encounters** — hostile Shadows spawn at night (tier 1-3), drop
  Velvet loot, and a Reaper boss via `/persona reaper`.
- **Velvet Trial** — 3-wave Shadow challenge with rare rewards
  (`/persona challenge start`).
- **Multiplayer Baton Pass** — during `1 MORE!`, pass the buff to a nearby
  ally (`B` key or `/persona baton <player>`).
- **Confidant ranks** — per-Arcana ranks boosting criticals and bonuses.
- **Items** — Phantom Mask (toggle summon), Velvet Key, Velvet SP Drop,
  Velvet Skill Card, Phantom Calling Card.
- **Persistence** — Persona states are saved per-player in world NBT.

## Controls (defaults, rebindable)

| Key | Action |
|-----|--------|
| `V` | Toggle HUD |
| `R` | Cycle skill |
| `G` | Toggle summon |
| `P` | Status / Persona menu |
| `C` | Cast selected skill |
| `X` | All-Out Attack |
| `B` | Baton Pass (during `1 MORE!`) |

## Commands

```
/persona                 — status
/persona list            — list Personas
/persona equip <id>      — equip a Persona
/persona summon          — toggle summon
/persona restore         — restore HP/SP/cooldowns
/persona skill select <i> / cast
/persona allout          — All-Out Attack
/persona baton <player>  — Baton Pass during 1 MORE!
/persona xp <amount>     — gain XP
/persona confidant       — Confidant ranks
/persona challenge start|stop|status — Velvet Trial
/persona fuse list       — list fusion recipes
/persona fuse <a> <b>    — Velvet Fusion
/persona shadow <1-3>    — spawn a Shadow
/persona reaper          — spawn the Reaper boss
/persona compendium      — compendium progress
/persona awaken          — Second Awakening
```

## Building

Requires **JDK 25 to run Gradle** (Fabric Loom 1.20.x); the mod targets Java 21.

```bash
# Linux/macOS/Git-Bash
JAVA_HOME=/path/to/jdk-25 ./gradlew build

# Windows
set JAVA_HOME=C:\path\to\jdk-25
.\gradlew.bat build
```

The built jar lands in `build/libs/`.

## Credits

- Mod code: multi-AI swarm (Gemini de Garlou / Antigravity / Trae / Kiro / Devin)
- Framework: Fabric API, Fabric Loom, Mojang mappings (1.21.1)
