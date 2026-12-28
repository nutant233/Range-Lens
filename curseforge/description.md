![Which chest was it? Hover an item and press K to find it.](images/locate.png)

**Minecraft 1.21.1 · NeoForge · Java 21**

You need a stack of redstone. You know you have one somewhere. Hover over redstone in your inventory or in JEI, REI or EMI and press **K**. The containers holding it light up in cyan for 15 seconds, even through walls.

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

## Search performance

Range Lens checks block entities in loaded chunks and skips ordinary blocks. Searches never load extra chunks. All players’ searches share a soft budget of **1.5 ms per server tick**. Large searches can take several ticks, with a progress message above the hotbar.

The default radius is **256 blocks**. Server owners can change the limit with `maxRadius` in the world's `serverconfig/rangelens-server.toml`.

## Installation and compatibility

For multiplayer, install the same version on the **client and server**.

- **JEI, REI and EMI** let you use K and O directly on items in their browsers.
- **Applied Energistics 2** adds support for searching storage cells in nearby ME Drives and ME Chests.

All integrations are optional. The Range Terminal works on its own.

**License** · LGPL-3.0-only
