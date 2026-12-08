# Build troubleshooting

If Maven reports constructor/API errors against an extracted folder named after an older commit, remove that old folder and download the latest branch source before rebuilding. Use:

```bat
mvn clean package
```

The `sun.misc.Unsafe` and deprecated-API messages are warnings; the build should be judged by the `[ERROR]` compiler diagnostics. The current build-fix commit aligns HomeCommand and GuiManager wiring, makes the plugin a Listener, removes an unavailable systems-data accessor, and avoids wildcard-map default-value type errors.
