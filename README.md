# Quanta

A free Android **calculator** for everyday sums and science students, from the makers of [Volta](https://github.com/bala-t31/Volta), [Flux](https://github.com/bala-t31/Flux) and [Aero](https://github.com/bala-t31/Aero).
Kotlin + Jetpack Compose, minSdk 26. No ads, no account.

| Area | What it does |
|---|---|
| **Calculate** | Basic and scientific modes, live answers, exact fractions, raised powers, memory, DEG/RAD |
| **Convert** | Currency (daily rates, offline cache) and 17 more categories, including bigha, katha and tola |
| **Tools: study** | Equations, graphs, 44 solvable formulas, periodic table, molar mass, constants, matrices, calculus, statistics, complex numbers, vectors, pH, log tables, significant figures, HCF/LCM |
| **Tools: everyday** | GST, percentage, discount, EMI, SIP/FD, bill split, age, dates, BMI, number to words |
| **History** | Searchable, with pins and notes |

Rates: [Exchange Rate API](https://www.exchangerate-api.com), with [Frankfurter](https://frankfurter.dev) as a fallback.

## Shipping an update

1. Bump `VERSION`, update `RELEASE_NOTES.md`, push to `main` (CI runs the tests and compiles).
2. Push `main` to the `release` branch. GitHub Actions builds the signed APK and publishes the release.
3. Installed copies see the new release and offer to update.

Repo secrets: `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` (alias `quanta`).

Made by Tanmoy, [@bala_t31](https://www.instagram.com/bala_t31/).
