# PlayerDataEdit

A Minecraft plugin that lets admins browse and edit player data files through an in-game GUI. Instead of hand-editing `.dat` files, you can navigate a player's NBT tree, change values, add or remove fields, and manage list and array entries for both online and offline players.

## Features

- GUI-based NBT editor with pagination and breadcrumb navigation.
- Works on online and offline players.
- Edit primitive types: Byte, Short, Int, Long, Float, Double, String.
- Edit Byte, Int and Long arrays as comma-separated values or per element.
- Add and remove fields in compounds, and add/remove elements of typed lists.
- Automatically saves live player data before editing and reloads it after saving.
- Creates a timestamped backup of the player data file before every write.
- Automatic detection of the server's player data directory, with `/recheckdirectory` to refresh it.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/playerdataedit [player]` | Opens the player list menu. With a name, opens that player's action menu directly. Aliases: `/pde`. | `playerdataedit.menu`, `playerdataedit.player` |
| `/recheckdirectory` | Re-scans the server for the player data directory and updates the config if the current one is stale. | `playerdataedit.recheckNBTDirectory` |

## Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `playerdataedit.menu` | Access the main player list menu. | op |
| `playerdataedit.player` | Access a player's action menu. | op |
| `playerdataedit.nbt` | Access the NBT edit menu. | op |
| `playerdataedit.nbt.type` | Access the NBT type selection menu. | op |
| `playerdataedit.recheckNBTDirectory` | Use `/recheckdirectory`. | op |

## Usage

1. Run `/playerdataedit` to see all online players, or `/playerdataedit <player>` to target an online or offline player.
2. Select a player, then click **Edit NBT**.
3. In the NBT editor:
   - **Left-click** a container (compound, list or array) to open it.
   - **Left-click** a primitive value to edit it; you will be prompted in chat.
   - **Right-click** an entry to delete it; type `CONFIRM` in chat to finish.
   - **Add Field** (star) creates a new entry in a compound.
   - **Add Element** (emerald) appends to a list, or lets you choose the type of an empty list.
   - **Replace Array** (anvil) replaces a whole byte/int/long array with comma-separated values.
   - Use the compass, arrow, and page buttons to navigate. Type `cancel` at any prompt to abort.
4. Chat prompts expire after 2 minutes.

When an edit is saved, the plugin:

1. Saves the target's live data if they are online.
2. Backs up the current data file to `plugins/PlayerDataEdit/backups/`.
3. Writes the edited NBT atomically.
4. Reloads the target's live data if they are online.

## Configuration

`plugins/PlayerDataEdit/config.yml`:

```yaml
firstLaunch: true
NBTDirectory: ""
```

- `firstLaunch` — when `true`, the plugin attempts to auto-detect the player data directory on startup.
- `NBTDirectory` — path to the directory containing player `.dat` files, relative to the server root (`getWorldContainer()`). For example, `world/playerdata`.
