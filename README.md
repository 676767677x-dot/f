# BlixCornSMP 2.0

The all-in-one Paper SMP plugin now includes configurable economy, shop and sell menu, bounty contracts, shards, leaderboards, teams, homes, RTP/TPA, AFK tracking, scoreboard/tablist, profile/settings menus, admin tools, and optional Vault/PlaceholderAPI integrations.

## Commands
`/balance`, `/pay`, `/eco`, `/shop`, `/sell`, `/bounty`, `/bounties`, `/shards`, `/leaderboard`, `/team`, `/afk`, `/keyall`, `/clearlag`, `/profile`, `/settings`, `/statswipe`, `/amethyst`, plus homes/travel/TPA commands.

## Integrations
- Vault is detected optionally and its Economy service is bridged to the plugin balance.
- PlaceholderAPI is optional. Placeholders: `%blixcorn_balance%`, `%blixcorn_money%`, `%blixcorn_shards%`, `%blixcorn_homes%`, `%blixcorn_name%`.

## Build
Java 21 and Maven required. Run `mvn clean package` or `build.bat` on Windows. The JAR is `target/BlixCornSMP.jar`; configuration is in `plugins/BlixCornSMP/config.yml`.
