# BlixCornSMP

A Paper plugin for Minecraft 1.21 SMP servers.

## Features
- `/sethome [name]` / `/home [name]` / `/delhome [name]` / `/homes`
- GUI shop with left-click buy and right-click sell
- `/balance`, `/bal`, `/pay`
- `/tpa <player>`, `/tpahere <player>`, `/tpaccept`, `/tpdeny`
- YAML persistence for homes and balances
- Configurable home limit, default balance, TPA timeout, and shop items

## Build
```bash
mvn clean package
```

Place `target/BlixCornSMP.jar` in the server's `plugins` folder.
