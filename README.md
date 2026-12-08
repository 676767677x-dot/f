# BlixCornSMP

A polished Paper SMP plugin for Minecraft 1.21.x, with an Arabic interactive menu hub.

## GUI
- `/menu` opens the main hub. `/home` and `/homes` open the homes menu; `/home <name>` still teleports directly.
- Homes are shown as clickable beds with world and coordinates. Left-click teleports; right-click deletes. Use the sign button to save a new home with an automatic name.
- Separate menus for travel, warps, online players/TPA requests, wallet/shop, profile, player utilities, and server information.
- Paginated lists and locked menu inventories prevent moving menu items into player inventory.

## Build
Requires Java 21 and Maven. Run `mvn clean package`, then install `target/BlixCornSMP.jar` in a Paper 1.21.x server's `plugins` folder.
