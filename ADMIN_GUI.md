# BlixCorn SMP Admin GUI

Use `/smpadmin` (permission `blixcorn.admin.gui`) for the in-game control panel.

- Shop Items: add an item from your held item, remove with right-click, edit buy/sell price with left-click.
- Shop Categories: add, rename (left-click), or delete (right-click). Deleting a category moves its entries to `General`.
- System Controls: toggle the exposed system config flags and reload the config.
- Player Permissions: choose an offline/online player, then click safe BlixCorn permission nodes to grant/revoke. Grants persist in `systems.yml`; no wildcard or server operator permission is granted by this menu.

Chat prompts accept `cancel` to abort. Category names are stored in `config.yml`; shop changes take effect immediately.
