# Build troubleshooting

The compiler log you shared was generated from the old `f-861aceb097ece6aafe1eb10f44d518d87584a011` archive (its project identifies itself as version 2.0.0). It cannot pick up fixes committed later on the feature branch.

Download and extract the *branch archive* into a new empty directory:

`https://github.com/676767677x-dot/f/archive/refs/heads/feature/blixcorn-smp-plugin.zip`

Then, in PowerShell, run from the extracted directory that contains `pom.xml`:

```powershell
(Get-Content .\pom.xml | Select-String '<version>').Line
mvn -U clean package
```

The POM should report version `2.1.1`. Do not reuse the `861aceb...` directory. The `Unsafe` and deprecated API notices are warnings, not build failures.
