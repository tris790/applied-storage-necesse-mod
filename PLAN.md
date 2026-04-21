# Applied Storage Plan

## Summary

Build a shared physical storage network mod for Necesse with a hard performance budget: instant terminal open, smooth scrolling, indexed search/sort/filter, exact item aggregation by full metadata identity, and no lingering empty entries. Development workflow is Linux-first and optimized around scripted rebuild/relaunch while hot reload is still treated as an investigation item instead of an assumption.

## Current implementation baseline

- Gradle-based Necesse mod project scaffolded from the official ExampleMod workflow and adapted for Linux.
- Local game path configurable through `local.properties` or `NECESSE_INSTALL_DIR`.
- CLI scripts for build, client, dev client, server, rebuild loop, and log tailing.
- Initial mod content registered with dummy `1 log` recipes for:
  - storage cable
  - storage bay
  - storage terminal
  - storage disk 1k
  - storage disk 10k
  - storage disk max
- Backend storage foundation implemented as an aggregate index keyed by exact item identity plus metadata.
- Terminal container and in-game UI implemented with:
  - indexed search
  - sort
  - category filter
  - paged item browsing
  - stack extraction
  - selected-slot refill
  - held-item deposit
  - deposit-inventory
- Recipe and usage inspection on the selected terminal item.
- Craft-from-network support gated by connected workstation techs discovered next to network tiles.
- Storage bays retain the default settlement storage behavior inherited from `InventoryObjectEntity`.

## Architecture decisions

- Storage must never be modeled as a raw chest-scan or a list of millions of slot objects.
- Aggregation key is `item string id + full metadata fingerprint`.
- Aggregate counts use `long`.
- Terminal result sets must be served from cached indexes and virtualized windows.
- Empty entries are removed immediately when their aggregate count hits zero.
- Multiplayer model is fully shared, with no ownership or permissions.
- First physical network model is explicit cables on a single level/map.

## Remaining caveats

1. The terminal currently uses paged queries rather than scroll-window virtualization inside one unbounded list widget.
2. Dedicated multiplayer gameplay was not fully exercised end-to-end in this environment because Necesse server startup still required an X11-backed AWT window.
3. Hot reload remains documented as unsupported and unverified; use full relaunch for reliable iteration.

## Acceptance targets

- Terminal open is effectively constant-time relative to stored item count.
- Search, sort, and filter use indexes instead of rebuilding the entire result set on every interaction.
- Scrolling cost stays bounded through paged windows served by the query engine.
- Inserting and withdrawing items updates counts immediately and removes empty entries.
- Dummy recipes keep the iteration loop cheap while the core systems are still in flux.
