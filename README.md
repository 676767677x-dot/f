# BlixCornSMP

A polished, dependency-free Paper SMP plugin for Minecraft 1.21.x.

## Player systems
- Homes: `/sethome`, `/home`, `/delhome`, `/homes`
- Economy and shop: `/shop`, `/balance` (`/bal`, `/money`), `/pay`
- Player teleport requests: `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny`
- Travel: `/spawn`, `/back`, `/warp`, `/warps`, `/rtp`
- Social: `/msg` (`/tell`, `/whisper`), `/reply` (`/r`), `/near`
- Utilities: `/feed`, `/heal`, `/fly`, `/enderchest`, `/craft`, `/trash`, `/hat`, `/repair`, `/ping`, `/ptime`
- Progression: `/kit starter`, `/daily`
- Server tools: `/setspawn`, `/setwarp`, `/delwarp`, `/sun`, `/rain`, `/rules`

This update adds 26 command-backed systems alongside homes, economy, shop, and TPA. Persistent locations and reward timestamps are saved in `plugins/BlixCornSMP/systems.yml`; player balances and homes remain in `data.yml`.

## Build
Requires Java 21 and Maven. Run `mvn clean package`, then install `target/BlixCornSMP.jar` in the Paper server's `plugins` folder. Admin commands require `blixcorn.admin`; individual utility permissions are listed in `plugin.yml`.
