# État du Projet — Layered Jigsaw (Android Natif)

**Dernière mise à jour :** 2026-12-26
**Phase en cours :** Finalisation du 1er Univers (*Voyage au Japon* — 6 tableaux, voir [suivi-carnet-japon.md](file:///d:/Work/Android/layered-jigsaw-android/doc/suivi-carnet-japon.md)) & Phase 6 (Auto-Audit / Release)

---

## Avancement par Phase (`cadre-projet-ia`)

| Phase | Statut | Progression |
| :--- | :---: | :--- |
| **Phase 1 : Specs & Assets** | ✅ Terminée | `AGENTS.md`, specs fonctionnelles, inventaire des assets, `backlog.md` créés. |
| **Phase 2 : Armure IA, Gradle, Splash, Logging & i18n** | ✅ Terminée | Tâches 2.1, 2.2 & 2.3 ✅ (Gradle 8.14.3, ktlint/detekt/lint, Thème Papier Crème `#F9F7F2`, Boot Splash fluide, i18n FR/EN, `LogFileStore` + `FileLoggingTree` + `DiagnosticScreen` + tests JUnit5). |
| **Phase 3 : Domaine Pur, RNG Seedé & Persistance** | ✅ Terminée | Tâches 3.1 à 3.4 ✅ (Domaine pur, génération seedée, snap/clustering, déblocage 1–7, `LevelCatalogParser`, DataStore, assets WebP/MP4/MP3/VectorDrawables optimisés ~4,5 Mo + tests JUnit5). |
| **Phase 4 : Assemblage Atomique (MVI + Compose)** | ✅ Terminée | Tâches 4.1 à 4.4 ✅ (Personnages, Galerie, Plateau Canvas 2D 3 couches + Decks + HUD + Auto-Save, Audio adaptatif 3 couches + SoundPool, Mode Musée Media3 ExoPlayer + tests). |
| **Phase 5 : Performance, Monétisation & CI/CD** | ✅ Terminée | Tâches 5.1 & 5.2 ✅ (`PuzzleBitmapCache` LRU + `Dispatchers.Default` + annulation coroutine, `BackdropEffects` API 33+/fallback 26–32, `RewardedAdService` + recharge aides + workflow GitHub Actions CI + tests JUnit5). |
| **Phase 6 : Auto-Audit & Release Play Store** | ✅ Bloquants soldés | Rapport [revue-code-2026-12-26.md](file:///d:/Work/Android/layered-jigsaw-android/doc/audit/revue-code-2026-12-26.md) : icône adaptative, `com.kryssdev.layeredjigsaw` (`.dev`), Splash & jingle Kryss Studio, `LocalClipboard`, `bundleRelease` R8 vert. Reste : 5 tableaux Japon restants. |

---

## Décisions Architecturales Actées

- **Emplacement :** `d:\Work\Android\layered-jigsaw-android` (dépôt Godot `d:\Work\Android\layered-Jigsaw` conservé intact en référence).
- **Stack :** Kotlin + Jetpack Compose (Material 3) + Clean Architecture + MVI + Media3 (`ExoPlayer`).
- **Cibles SDK :** `minSdk = 26` (Android 8.0+), `targetSdk = 35`, `compileSdk = 35`.
- **Identifiant Play Store :** `com.kryssdev.layeredjigsaw` (`applicationIdSuffix = ".dev"` en debug, `versionName = "1.0.0"`).
