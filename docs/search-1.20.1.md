# LanguageReloadUnofficial on Minecraft 1.20.1

Use JDK 17, the checked-in Gradle 8.8 wrapper and Forge 47.3.0. Run these commands separately from the project root in PowerShell. ForgeGradle generates shared intermediate files, so wait for each invocation to finish.

```powershell
.\gradlew.bat -PheadlessSmoke runClient -x downloadAssets
.\gradlew.bat -PheadlessSmoke "-PjeiVersion=15.20.0.135" runClient -x downloadAssets
.\gradlew.bat -PheadlessSmoke "-PjeiVersion=15.74.0.234" runClient -x downloadAssets
.\gradlew.bat build
```

The headless test starts the client launcher, initializes the Forge game event bus and uses synthetic language packs before a window is created. This is why the graphical asset download can be skipped. Its game directory is under build/headless-client. Use a normal build without the test flags for packaging.

## What to check

- The console must show FORGE_EVENTS_AND_SEARCH_PASS and HEADLESS_SEARCH_PASS. JEI runs must also show JEI_SEARCH_PASS and the API generation.
- Two temporary packs exercise English resource priority and Chinese display text. The full language listener and direct reload path must each publish one generation and one completion on the client thread.
- The fixture registers creative and recipe trees with the real SearchRegistry. It uses a diamond and a synthetic recipe. Switching to English with Spanish fallback must remove the old Chinese match. Arabic must activate RTL and disabling multilingual search must remove Spanish.
- JEI name and index checks preserve a pre-existing gem alias, replace diamond with diamante and respect the ingredient-alias switch. Runtime dependencies that normally require a world or a GUI are simulated.

## Client checks requiring a display

Launch with .\gradlew.bat runClient, first without JEI and then with a JEI version property. Select Chinese above English, enter a disposable world and compare creative, recipe book and JEI results. Use F3+J and Shift+F3+J with and without a screen open. Check chat, signs, book pages, advancements, rejoining the world and refreshing resource packs. Verify that actual hover text stays in the selected display language.

## Version differences

Forge 47.3.0 loads language files with the two-argument Language.loadFromJson. The capture hook observes the original string consumer. SearchRegistry is a separate reload listener. A quick switch explicitly refreshes it without reloading the resource packs. FullTextSearchTree captures one snapshot during refresh and adds fallback display names for item stacks and recipe outputs. It leaves tag and resource-location search alone. The Forge port does not add fallback translations for every tooltip line.

The original authorship and license are retained. The local source version is 2.0.1. The author field is Kaguya154. The Forge dependency starts at 47.3.0 with no upper bound. Minecraft remains pinned to 1.20.1.

## Optional search integrations

This checkout targets EMI 1.1.24+1.20.1 and REI 12.1.785 (Cloth Config 11.0.99, Architectury 9.0.7). Each run adds only the selected viewer and its dependencies. Run separately, then package without smoke flags.

```powershell
.\gradlew.bat -PheadlessSmoke -PemiSmoke runClient -x downloadAssets
.\gradlew.bat -PheadlessSmoke -PreiSmoke runClient -x downloadAssets
.\gradlew.bat build
```

Require Emi_SEARCH_PASS or Rei_SEARCH_PASS followed by HEADLESS_SEARCH_PASS. The same diamond stays in Chinese while the Spanish pack changes from Diamante to GemaNueva, the fallback changes to Arabic and back, and multilingual search is disabled. The tests check both added and removed terms.

- EMI's registry does not expose removal of individual aliases. The optional hook supplies a temporary list to EmiSearch.bake, retaining third-party registrations. The plugin requests one rebake on a client tick after the EMI worker finishes. The test registers the listener explicitly, simulates loading and ready states, posts ticks, and queries the real suffix array and CompiledQuery including @ and a third-party alias. The fixture supplies a one-line tooltip, substitutes the mod namespace before FML startup and skips the missing search widget.
- REI's public overlay can request a new search. Its text argument has no public alias registration method. The optional hook passes independent additional values to the existing result sink for item stacks only. It keeps a weak identity cache per entry with a generation check. The plugin resets REI's argument cache for same-language pack changes and queues a search on an existing overlay. The fixture uses the real TextArgumentType and TagArgumentType with a proxy entry, recording sink and REI tooltip context factory. It checks text inversion and the @ and $ prefixes. This does not exercise the full query parser or overlay.

Before release, use the same viewer flags **without** -PheadlessSmoke or -x downloadAssets. Verify automatic plugin discovery, an open search during resource reload and fast switching, negative and prefixed queries, real tooltips, reconnects, and performance with a large index. EMI rebuilds the search index on the client thread. Test mixed viewer installations separately. These hooks depend on internal methods, so repeat the fixtures for any viewer update.

Forge logs a missing minVersion in REI 12.1.785’s own rei.mixins.json during startup. The headless fixture still completes.
