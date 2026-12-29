import json, uuid, datetime, os

INSTANCE = r"C:\Users\guyon\curseforge\minecraft\Instances\PersonaCraft Pack"

d = {
  "baseModLoader": {
    "forgeVersion": "0.20.1",
    "name": "fabric-loader-0.20.1-1.21.1",
    "type": 4,
    "downloadUrl": "",
    "filename": "fabric-loader-0.20.1-1.21.1.jar",
    "installMethod": 4,
    "latest": False,
    "recommended": False,
    "versionJson": "",
    "librariesInstallLocation": "",
    "minecraftVersion": "1.21.1",
    "installProfileJson": ""
  },
  "isUnlocked": True,
  "javaArgsOverride": None,
  "lastPlayed": "0001-01-01T00:00:00",
  "playedCount": 0,
  "timePlayed": 0,
  "manifest": None,
  "fileDate": "0001-01-01T00:00:00",
  "installedModpack": None,
  "projectID": 0,
  "fileID": 0,
  "customAuthor": None,
  "modpackOverrides": [],
  "isMemoryOverride": True,
  "allocatedMemory": 6144,
  "memoryAllocatedType": 1,
  "profileImagePath": None,
  "groupId": None,
  "isVanilla": False,
  "guid": str(uuid.uuid4()),
  "gameTypeID": 432,
  "installPath": INSTANCE + "\\",
  "name": "PersonaCraft Pack",
  "cachedScans": [],
  "isValid": True,
  "lastPreviousMatchUpdate": "0001-01-01T00:00:00",
  "lastRefreshAttempt": "0001-01-01T00:00:00",
  "isEnabled": True,
  "gameVersion": "1.21.1",
  "gameVersionFlavor": None,
  "gameVersionTypeId": None,
  "preferenceAlternateFile": False,
  "preferenceAutoInstallUpdates": False,
  "preferenceDeleteOrphanedDependencies": False,
  "preferenceDeleteSavedVariables": False,
  "preferenceReleaseType": 1,
  "preferenceModdingFolderPath": None,
  "syncProfile": {
    "PreferenceEnabled": False,
    "PreferenceAutoSync": False,
    "PreferenceAutoDelete": False,
    "PreferenceBackupSavedVariables": False,
    "GameInstanceGuid": None,
    "SyncProfileID": None,
    "SavedVariablesProfile": None,
    "LastSyncDate": "0001-01-01T00:00:00"
  },
  "installDate": datetime.datetime.now(datetime.timezone.utc).isoformat().replace("+00:00", "Z"),
  "installedAddons": [],
  "installedGamePrerequisites": [],
  "wasNameManuallyChanged": False,
  "wasGameVersionTypeIdManuallyChanged": False
}

with open(os.path.join(INSTANCE, "minecraftinstance.json"), "w", encoding="utf-8") as f:
    json.dump(d, f)

manifest = {
  "minecraft": {
    "version": "1.21.1",
    "modLoaders": [{"id": "fabric-loader-0.20.1-1.21.1", "primary": True}],
    "recommendedRam": 6144
  },
  "manifestType": "minecraftModpack",
  "manifestVersion": 1,
  "name": "PersonaCraft Pack",
  "version": "1.0.0",
  "author": "chenetulipe",
  "files": [],
  "overrides": "overrides"
}
with open(os.path.join(INSTANCE, "manifest.json"), "w", encoding="utf-8") as f:
    json.dump(manifest, f, indent=2)

readme = """PERSONACRAFT PACK - Fabric 1.21.1
=====================================

Instance CurseForge : "PersonaCraft Pack" (doit apparaitre dans l'app CurseForge).
Minecraft 1.21.1 + Fabric Loader 0.20.1. Premiere fois : CurseForge telecharge
le jeu + loader automatiquement au premier lancement.

Contenu du dossier mods/ :
- personacraft-1.0.0.jar  -> LE MOD (build latest main @ be11eac)
- fabric-api, sodium, lithium, modernfix, ferritecore, immediatelyfast,
  entityculling, memory-safe perf
- iris + reeses-sodium-options (shaders / options video)
- jei, mouse-tweaks, jade, appleskin, jade (QOL inventaire/infos)
- modmenu, spark, notenoughcrashes, dynamic-fps

Commandes en jeu : /persona ... (voir README du repo GitHub)
Touches : V persona, R skill, G guard, P potion, C confusion, X all-out, B baton pass.

Si l'instance n'apparait pas dans CurseForge : creer un profil
"Minecraft 1.21.1 + Fabric" et copier le contenu de mods/ dedans.
"""
with open(os.path.join(INSTANCE, "LISEZ-MOI.txt"), "w", encoding="utf-8") as f:
    f.write(readme)
print("done")
