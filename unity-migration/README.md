# Unity migration handoff

The Unity working copy has not been published in this repository yet. These files are deliberately outside Unity's Assets directory to avoid overwriting the user's local Antigravity work.

- fiberclash-catalog.json: all 126 legacy card definitions (89 troops, 13 buildings, 24 spells), all 37 card fields, stable string IDs, two languages, starter deck, unlocks, market prices, three skins, three mods and eight emotes. Source blob hashes are included.
- LegacyCatalog.cs: optional Unity JsonUtility DTO reader with validation. Copy into the actual Unity project's Assets/Scripts/Migration only after reviewing its existing catalog. Copy JSON as a TextAsset into that project's Assets. Call FiberClash.LegacyMigration.LegacyCatalog.Read(textAsset); adapt the result to the existing game data model rather than introducing a second competing catalog.
- These files are a data handoff, NOT a game implementation, compiled Unity project, saved-game migration or multiplayer implementation.
- Catalog export checked against all enum IDs and spawn references. C# has not been compiled in Unity.

To continue development, publish the existing Unity project including Assets (with .meta files), Packages and ProjectSettings to fiberclash-nextgen. Do not commit generated Library, Temp, Logs, obj or credentials. Do not force-push. Preserve original project and local changes. If the Unity project is elsewhere, keep it in a separate subdirectory of the same repository rather than deleting the old Android project.
