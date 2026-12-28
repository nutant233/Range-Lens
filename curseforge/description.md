![Which chest was it? Hover an item and press K to find it.](images/locate.png)

**Forge 1.18.2 / 1.19.2 / 1.20.1 · NeoForge 1.21.1 / 26.1 / 26.2 / 26.3 / 26.4**

Looking for redstone? Hover over it in your inventory or a supported item browser and press **K**. The containers holding it light up in cyan for 15 seconds, even through walls.

## Browse your storage

Craft a **Range Terminal**, hold it in either hand and right-click the air. You’ll see how much of each item you have in nearby storage.

![The Range Terminal displays item counts across nearby storage.](images/terminal.png)

- Search by name, item ID, mod or tag. Try `@minecraft #logs` to find vanilla logs.
- Filter by container category or click **+** to pick an exact block from your inventory. For example, you can search only trapped chests. You keep the sample.
- Sort by quantity or name, resize the grid and switch between light and dark themes.
- Left-click a result to highlight matching containers. Right-click to try opening the nearest one.

![Pick a block from your inventory to filter by container type.](images/filter.png)

## Crafting recipe

| Left | Center | Right |
| --- | --- | --- |
| Copper ingot | Amethyst shard | Copper ingot |
| Redstone dust | Compass | Redstone dust |
| Copper ingot | Ender pearl | Copper ingot |

## Controls

- **K** highlights containers holding the hovered item.
- **O** tries to open the nearest matching container. Distance and access rules apply.
- **G** adjusts your search radius. You can also edit the radius directly in the terminal.

## Search performance compared with FindMe and Chest Tracker

**Range Lens** can find items in nearby containers you’ve never opened. At a **64-block radius**, it checks up to **81 chunk coordinates** (9 × 9), then visits block entities in loaded chunks and reads eligible inventories. It skips ordinary blocks and never loads extra chunks.

All players’ searches share a **1.5 ms soft budget per server tick**. This spreads work across ticks to reduce lag spikes. More containers and slots can mean a longer wait. A message above the hotbar shows when a search is running.

- **FindMe 3.2.3** (GTO, Minecraft 1.20.1) builds a list of **2,146,689 block positions** (129³) at the same radius and checks them all in one server task, even in empty space.
- **Chest Tracker 2.8.4** (ponuing port) can search saved records on the client without a server scan. That saves server work, but records may be missing or out of date if another player moved items. Refreshing Range Lens reads the inventories again.

*These counts describe different kinds of work. They don’t measure search speed.*

The default radius is **256 blocks**. Server owners can change the limit with `maxRadius` in `rangelens-server.toml`.

## Installation and compatibility

For multiplayer, install the matching build for your Minecraft version and loader on the **client and server**.

- **JEI, REI and EMI** let you use K and O directly on items in their browsers.
- **Applied Energistics 2** adds support for searching storage cells in nearby ME Drives and ME Chests.

The Range Terminal works on its own. Integrations are optional and depend on the Minecraft version. EMI support is available on Forge 1.19.2, Forge 1.20.1 and NeoForge 1.21.1.

**License** · LGPL-3.0-only
