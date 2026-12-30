# LanguageReloadUnofficial for Minecraft 26.3

The local restart branch is based on HiedaCamellia/LanguageReload 3febdf4 and the tested 26.1.2 restart sources. The language widgets, selection screen, accessors, key labels and sprites adapt Jerozgen/LanguageReload b92a6fb (1.7.8+26.3). See LICENSE and LICENSE-Jerozgen. Version 2.0.1 uses Kaguya154 in the author field.

## Reproduction

Use JDK 25 and the included Gradle 9.2.1 wrapper. The NeoForgeMDKs MDK-26.3-ModDevGradle template specifies ModDevGradle 2.0.152 and NeoForge 26.3.0.119. Minecraft is pinned to 26.3. JavaFML 12 and NeoForge 26.3.0.119 are the lower bounds. Later loader builds require separate testing. Use separate PowerShell commands from the worktree root. Wait for each process to exit.

```powershell
.\gradlew.bat -PheadlessSmoke runClient
.\gradlew.bat -PheadlessSmoke -PjeiSmoke runClient
.\gradlew.bat -PheadlessSmoke -PreiSmoke runClient
.\gradlew.bat -PsearchSmoke runClient
.\gradlew.bat build
```

The first three runs use a test-only Mixin declared in generated mod metadata. The test runs after RenderSystem.initRenderThread, before creating the game window. Check MIXIN_TARGETS_PASS, RELOAD_EVENTS_PASS and HEADLESS_SEARCH_PASS. The tests use temporary resource packs, the actual language reload listener, NeoForge Component translations, real SessionSearchTrees and direct reloads. The pre-window client has no connected registry data or physical key state. A test diamond gets a translatable name, attribute tooltips are hidden on that test stack, and a test Mixin supplies neutral modifier flags. Production code leaves tooltips alone.

JEI 31.25.0.136 uses Mezz Config 0.7.1 and Mezz Config GUI mc26.3-0.6.6 in its test run. JEI_SEARCH_PASS 31 checks real ListElementInfo, ElementSearch and Lucene storage with stand-ins for the runtime manager, config and world services. A foreign alias survives, stale aliases disappear and disabling ingredient aliases disables this integration.

REI 26.3.825 uses Cloth Config 26.3.159 and Architectury 22.1.9. REI_SEARCH_PASS exercises TextArgumentType and TagArgumentType with a proxy entry and recording sink. The same entry is reused for a same-language pack replacement, Arabic fallback, Spanish restoration and search disablement. This verifies individual argument matching. A complete interactive REI query and the live overlay refresh still need a world. Architectury 22.0.3 failed its own MixinBlockTransformer injection on this loader. Use the tested 22.1.9.

No NeoForge 26.3 EMI release was found in the Modrinth version listing or Terraformers Maven metadata. EMI is omitted. JEI and REI are optional compile-only dependencies and use small isolated hooks for the tested internal search entry points.

## Client smoke and release checks

Both smoke modes set earlyWindowControl=false in their own build subdirectories. This bypasses the NeoForge progress window, which failed to locate a primary monitor in a previous run. The fourth command still needs a working game window. It runs under build/smoke-client. Look for LANGUAGE_SCREEN_PASS, SHORTCUT_PASS and SEARCH_SMOKE PASS. The test opens the language screen and exercises key events programmatically. Only build without smoke flags produces the intended distribution under build/libs.

Before release, check a connected world, resource-pack changes during play, recipe book, actual F3 chords and rebinding, visually inspect RTL, chat, signs, books and advancements, and exercise JEI and REI from their open overlays. Repeat across disconnect/reconnect and on a large pack. Do not infer mixed viewer support from the separate runs.

## Search and loader details

The 26.3 toolchain uses the native Minecraft class names without a Parchment layer. The port uses the GUI and HUD accessors, SignTextSlot, the advancement widget factory and the InputConstants key API. NeoForge routes recipe outputs through RecipeBookManager. RecipeSearch subscribes to RegisterRecipeBookSearchCategoriesEvent and adds fallback display names without duplicating result identifiers. Look for RECIPE_INDEX_PASS from a synthetic shapeless recipe passed to the real recipe manager. This checks the indexed strings and stale-name removal, not recipe unlocking in a world. FML_TRANSLATIONS_PASS checks all English I18nManager entries against the captured snapshot. The custom test pack also supplies a bold Component.

The version query for Minecraft 26.4.1 returned NeoForge 26.4.1.7-beta, JEI 32.5.0.18 and REI 26.4.827. No matching EMI entry was found. Defer a maintained branch until the loader stabilizes and the recipe registration API can be reviewed. These releases were not tested.
