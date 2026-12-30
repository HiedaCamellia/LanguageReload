# LanguageReloadUnofficial search verification

Use JDK 21 with the included Gradle 8.8 wrapper. The default is Minecraft 1.21.1 with NeoForge 21.1.69. The dependency starts at 21.1.69 with no upper bound. Another tested build is 21.1.238. The 2.0.1 author field is Kaguya154. These checks include results from the 1.0.1 development build. They do not establish parity with the published 1.0.2 binary.

From PowerShell at the project root, run each command separately.

```powershell
.\gradlew.bat --no-configuration-cache build
.\gradlew.bat --no-configuration-cache -PheadlessSmoke runClient
.\gradlew.bat --no-configuration-cache -PsearchSmoke runClient
```

The build runs JUnit checks for fallback order, Component translation parsing, snapshot isolation, repeated switches and failed loads.

The headless client uses the real client launch target and the production language and search mixins. A test-only hook runs after bootstrap and before window creation. It reports no pressed modifier keys, uses two temporary packs and an empty enchantment registry for an unenchanted diamond with attribute comparison hidden (no world exists), and calls the vanilla language manager and creative search tree. Check for `HEADLESS_SEARCH_PASS` and a successful Gradle exit. Test files live under `build/headless-client`.

The graphical check requires a display. It uses `build/smoke-client`, calls the mod's language switch method and stops after `SEARCH_SMOKE PASS`. The two smoke flags are for separate invocations. Run a normal build without either flag for packaging.

## JEI and reload events

Run these from the same directory with no manually installed JEI jar. Each command uses its own Gradle invocation. The normal jar does not bundle JEI.

```powershell
.\gradlew.bat --no-configuration-cache -PheadlessSmoke "-PjeiVersion=19.22.1.316" runClient
.\gradlew.bat --no-configuration-cache "-Pneo_version=21.1.238" -PheadlessSmoke "-PjeiVersion=19.69.0.457" runClient
```

Expect `RELOAD_EVENTS_PASS`, `JEI_SEARCH_PASS legacy` or `JEI_SEARCH_PASS modern`, and `HEADLESS_SEARCH_PASS`. Omit the JEI property to verify the optional dependency path. The client tests use actual JEI name builders and search implementations. They provide a synthetic ingredient manager, runtime services and filter settings for one diamond. The older build invokes the real IngredientFilter constructor and rebuildItemFilter. The newer build tests dispatch through the runtime API with a test manager that rebuilds the real ElementSearch index. The GUI, world lifecycle and JEI's own runtime update queue still require manual verification.

Dynamic aliases are added only while JEI builds searchable names. They stay out of the registration-time alias list and hover text. The tests preserve the existing gem alias, replace diamond with diamante, disable aliases, and unload the runtime.

The following events are posted to NeoForge.EVENT_BUS on the client thread for each successful language-manager reload.

1. LanguageChangingEvent carries the incoming profile and the previous snapshot before loading translations.
2. LanguageSearchIndexInvalidatedEvent carries the newly installed snapshot. Vanilla schedules its own search refresh next.
3. LanguageReloadedEvent is sent at the end of the language manager callback. This indicates that translations are ready. Background search tasks may still be running. Consumers can compare the snapshot to ReloadCoordinator.current() before applying asynchronous results.

The test runs the resource listener's reload method and subsequent direct language-manager reloads, then checks the order, thread and monotonically increasing generation. It starts the NeoForge game bus explicitly before the window would normally be created.

## Manual checks

1. Run `.\gradlew.bat runClient`. Select Chinese with English underneath. Enter a disposable world and search the creative inventory for both 钻石 and diamond. Inspect the displayed name and tooltip.
2. Select English with Spanish underneath. Check Diamond and diamante, then verify that 钻石 is gone. Repeat rapidly with Shift+F3+J. F3+J should reload languages without a pack reload.
3. Switch to Arabic. Inspect direction, chat, signs, books and advancements. Leave and rejoin the world. Repeat with multilingual search disabled.
4. Check the recipe book separately. Run once without JEI and again with a compatible JEI build. Keep the JEI query visible while switching fallbacks. Confirm a previous match disappears and the new term matches. Disable JEI ingredient aliases and check again. Leave and rejoin the world, then repeat.

Reference implementations reviewed include Jerozgen/LanguageReload 1.21.1 at 7cad7a9 and NeoForge's patched ClientLanguage and SessionSearchTrees. Retain the original project attribution and license.

## Optional search integrations

This checkout targets EMI 1.1.24+1.21.1 and REI 16.0.799 (Cloth Config 15.0.130, Architectury 13.0.6) on NeoForge 21.1.69. Each run adds only the selected viewer and its dependencies. Run separately, then package without smoke flags.

```powershell
.\gradlew.bat -PheadlessSmoke -PemiSmoke runClient
.\gradlew.bat -PheadlessSmoke -PreiSmoke runClient
.\gradlew.bat build
```

Require Emi_SEARCH_PASS or Rei_SEARCH_PASS followed by HEADLESS_SEARCH_PASS. The same diamond stays in Chinese while the Spanish pack changes from Diamante to GemaNueva, the fallback changes to Arabic and back, and multilingual search is disabled. The tests check both added and removed terms.

- EMI's registry does not expose removal of individual aliases. The optional hook supplies a temporary list to EmiSearch.bake, retaining third-party registrations. The plugin requests one rebake on a client tick after the EMI worker finishes. The test registers the listener explicitly, simulates loading and ready states, posts ticks, and queries the real suffix array and CompiledQuery including @ and a third-party alias. The fixture supplies a one-line tooltip, substitutes the mod namespace before FML startup and skips the missing search widget.
- REI's public overlay can request a new search. Its text argument has no public alias registration method. The optional hook passes independent additional values to the existing result sink for item stacks only. It keeps a weak identity cache per entry with a generation check. The plugin resets REI's argument cache for same-language pack changes and queues a search on an existing overlay. The fixture uses the real TextArgumentType and TagArgumentType with a proxy entry, recording sink and REI tooltip context factory. It checks text inversion and the @ and $ prefixes. This does not exercise the full query parser or overlay.

Before release, use the same viewer flags **without** -PheadlessSmoke. Verify automatic plugin discovery, an open search during resource reload and fast switching, negative and prefixed queries, real tooltips, reconnects, and performance with a large index. EMI rebuilds the search index on the client thread. Test mixed viewer installations separately. These hooks depend on internal methods, so repeat the fixtures for any viewer update.
