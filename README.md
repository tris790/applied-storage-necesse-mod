# Applied Storage

Performance-first Necesse storage network mod for Necesse.

## Local setup

1. Copy `local.properties.example` to `local.properties`.
2. Set `necesseInstallDir` to your Necesse install if it differs from the default Linux Steam path.
3. Run `./gradlew printGameDirectory` to confirm the resolved path.

## Workflow

- `./scripts/build.sh`: build the mod jar
- `./scripts/run-client.sh`: build and launch the main dev client
- `./scripts/run-dev-client.sh`: build and launch the second client
- `./scripts/run-server.sh`: build and launch a local server
- `./scripts/rebuild-client.sh`: fastest reliable rebuild and relaunch loop
- `./scripts/tail-log.sh`: tail the latest Necesse log

The scripts pin Gradle to the Necesse-bundled Java 17 runtime and use a repo-local Gradle cache so they keep working even if your system default Java is newer.

## Current scope

This repo currently contains:

- the Necesse Gradle workflow adapted for Linux
- cable, bay, terminal, and 3 disk tiers registered as placeable mod content
- world-backed storage disk persistence in storage bays
- aggregate indexing keyed by exact item identity plus metadata
- terminal container/UI with search, sort, category filtering, paging, stack extraction, selected-slot refill, held-item deposit, and deposit-inventory actions
- recipe and usage inspection for the selected item
- craft-from-network support using connected workstation techs discovered adjacent to the storage network
- settlement-compatible storage bays through the default `OEInventory` settlement storage path inherited from `InventoryObjectEntity`

## Network crafting

- Workstations are considered connected when they are directly adjacent to any cable, bay, or terminal tile in the same network.
- The terminal can craft recipes whose required tech is available from those connected workstations.
- Crafted outputs are inserted into the player's inventory or dropped back to the player if inventory space runs out.

## Validation notes

- `./scripts/build.sh` succeeds and produces `build/jar/AppliedStorage-1.2.0-0.1.0.jar`.
- In this execution environment, dedicated-server startup cannot be fully validated because Necesse's server bootstrap still tries to open an AWT window and fails without X11.
- Hot reload should still be treated as unsupported in practice; use `./scripts/rebuild-client.sh` for the reliable full rebuild/relaunch loop.
