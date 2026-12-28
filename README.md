# Range Lens

[简体中文](README.zh-CN.md)

**Minecraft 1.21.1 · NeoForge · Java 21**

Forgot which chest holds your items? Hover over a matching item and press **K** to see nearby containers outlined in cyan, even through walls. Craft a Range Terminal to browse everything stored nearby.

## Search performance

At a **64-block radius**, FindMe 3.2.3 (GTO, Minecraft 1.20.1) builds a list of **2,146,689 block positions** (129³) and checks each one for a block entity in a single task.

Range Lens checks **at most 81 chunk coordinates** (9 × 9) and visits only block entities in loaded chunks. Searches share a **1.5 ms soft budget per server tick**. Dense storage areas may take several ticks to search. These figures describe the algorithms, not measured speedups.

## Range Terminal

| Left | Center | Right |
| --- | --- | --- |
| Copper ingot | Amethyst shard | Copper ingot |
| Redstone dust | Compass | Redstone dust |
| Copper ingot | Ender pearl | Copper ingot |

Hold the terminal in either hand and right-click the air to see item totals. In Creative mode, find it under Tools & Utilities.

- Search by name, item ID, mod namespace (`@minecraft`) or tag (`#logs` or `tag:logs`). Combine terms with spaces, for example `@minecraft #stone`. Press **Ctrl+F** to select the query or right-click the field to clear it.
- Use the side tabs to view all storage, chests, barrels, shulker boxes, hoppers or furnaces. Left-click an item to locate it or right-click to try opening the nearest match in the selected category.
- Click **+** and choose a block from your inventory. The terminal shows only storage in that exact block type, so a chest and a trapped chest can be searched separately. The sample stays in your inventory. Right-click the slot to clear it.
- Edit **Radius** at the bottom and press **Enter** or click **OK** to refresh the current search. This shares the setting opened with **G**.
- Sort by count or name in either direction, refresh the results or switch themes using the top buttons. Scroll by row, drag the scrollbar or use **Page Up / Page Down**. Drag the bottom-right corner to resize.

## Installation and controls

Place the JAR in `mods`. Install it on both the client and server for multiplayer. You can change all shortcuts in Controls.

| Default key | Action |
| --- | --- |
| **K** | Highlight containers holding the hovered item for 15 seconds. |
| **O** | Try opening the nearest container holding the hovered item. |
| **G** | Adjust your search radius in blocks. |

Searches only visit loaded chunks. A message above the hotbar shows when a search is in progress. Up to 256 locations are highlighted, including the nearest match.

Opening containers requires permission and depends on distance. The host of a single-player world can remotely open vanilla chests, trapped chests and barrels within the search radius. In other cases, move closer to the highlighted container and try again.

## Search radius

The initial radius and default limit are both **256 blocks**. Edit `config/rangelens-server.toml` to set the limit. To override it for one world, place the file in that world’s `serverconfig/` directory. For example, this setting allows searches up to 512 blocks away.

```toml
maxRadius = 512
```

Valid limits range from 1 to 32767 blocks. After increasing the limit, press **G** to select a larger radius. Your preference is saved in `config/rangelens-radius.txt` and capped at each world's limit. Larger searches can take longer and never load additional chunks.

## Optional integrations

- **Applied Energistics 2** adds storage cells in nearby ME Drives and ME Chests to searches. The terminal also works without AE2.
- **EMI, JEI and REI** support **K** and **O** on hovered items. The shortcuts stay inactive while you type in the browser's search field.

## License

Range Lens © 2026 nutant233 · [GNU Lesser General Public License v3.0 only](LICENSE.txt) (`LGPL-3.0-only`)
