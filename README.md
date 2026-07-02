# AE2 Tooltip Fix

A tiny NeoForge 1.21.1 mod that fixes intermittent missing AE2 Jade tooltip lines (the
`Stored: X AE / Y AE` energy line and the Online/Offline line) on AE2 machines.

## What it does

AE2's `TooltipProviders` registers fixed provider ids (`ae2:power_storage`, `ae2:grid_node`,
`ae2:debug`) for every registered base block-entity class "and sub-classes". When another mod (e.g.
**ModularBees**) registers a class that is *itself* a subclass of one AE2 already registered
(`AEBaseBlockEntity`), those ids get registered twice. Jade warns:

```
Found different data providers with same id ae2:power_storage, this may cause issues
```

and keeps one of the two nondeterministically per launch — so the energy line works or breaks
depending on launch order.

This mod modifies the return value of AE2's `BaseClassRegistrationImpl.getBaseClasses()` and drops any
entry whose block-entity class is a subclass of another entry already present (the ancestor's "and
sub-classes" registration already covers it). No mod names are hardcoded; an entry is only removed
when a genuine ancestor is present.

The mixin targets AE2 by string name and reads its entries reflectively, so the mod compiles against
**only NeoForge + MixinExtras** — no AE2 dependency, and nothing to update when AE2 changes internals.

## Building

This project has no committed Gradle wrapper jar. Two options:

1. **Copy the wrapper from your QuickStackCraft fork** (recommended — guaranteed-compatible toolchain):
   copy `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar` from that repo into this
   project root. (`gradle/wrapper/gradle-wrapper.properties` is already provided here.)
2. Or, with any local Gradle: run `gradle wrapper --gradle-version 8.10.2` in this folder.

Then:

```
./gradlew build
```

Output jar: `build/libs/ae2tooltipfix-1.0.0.jar`.

### Version knobs

If the build complains, align these in `gradle.properties` to your working QSC fork:

- `moddev_version` — the `net.neoforged.moddev` Gradle plugin version (default `2.0.78`)
- `neoforge_version` — NeoForge 21.1.x (default `21.1.172`; any 1.21.1 build works for compile)

## Installing

Drop `ae2tooltipfix-1.0.0.jar` into the `mods/` folder of **only the client(s) that see the bug**.

This is a **client-side** mod. The duplicate-provider dedup is nondeterministic *per game process*, so
the bug shows up on some clients and not others — it's the affected client keeping the wrong
`ae2:power_storage` provider. Fixing that client's registration is all that's needed:

- The **server does not need it** (unaffected players prove the server sends the data fine).
- **Other players do not need it** — `displayTest = "IGNORE_ALL_VERSION"` means the mod never forces
  the server or other clients to have it, and never blocks joining a server that lacks it.

## Verifying

Launch a few times and hover an AE2 Charger / Energy Cell / ME Controller with Jade. The
`Stored: X AE / Y AE` and Online/Offline lines should appear **every** launch, and
`logs/latest.log` should no longer contain `Found different data providers with same id
ae2:power_storage` (nor `ae2:grid_node` / `ae2:debug`).
