# État du Projet — Layered Jigsaw (Android Natif)

**Dernière mise à jour :** 2026-12-27
**Version :** `1.0.0` (`versionCode = 2`)
**Phase en cours :** Release `v1.0.0` — Déploiement piste **Tests internes** Google Play Console

---

## Avancement par Phase (`cadre-projet-ia`)

| Phase | Statut | Progression |
| :--- | :---: | :--- |
| **Phase 1 : Specs & Assets** | ✅ Terminée | `AGENTS.md`, specs fonctionnelles, inventaire des assets, `backlog.md` créés. |
| **Phase 2 : Armure IA, Gradle, Splash, Logging & i18n** | ✅ Terminée | Tâches 2.1, 2.2 & 2.3 ✅ (Gradle 8.14.3, ktlint/detekt/lint, Thème Papier Crème `#F9F7F2`, Boot Splash fluide, i18n FR/EN, `LogFileStore` + `FileLoggingTree` + `DiagnosticScreen` + tests JUnit5). |
| **Phase 3 : Domaine Pur, RNG Seedé & Persistance** | ✅ Terminée | Tâches 3.1 à 3.4 ✅ (Domaine pur, génération seedée, snap/clustering, déblocage 1–6, `LevelCatalogParser`, DataStore, assets WebP/MP4/OGG/VectorDrawables optimisés + tests JUnit5). |
| **Phase 4 : Assemblage Atomique (MVI + Compose)** | ✅ Terminée | Tâches 4.1 à 4.4 ✅ (Personnages, Galerie cartes postales progressives 0★–3★ + parallaxe 3D gyroscope, Plateau Canvas 2D 3 couches + Decks + HUD + Auto-Save, Audio adaptatif cosy sans Content ID, Mode Musée Media3 ExoPlayer + cérémonies Bronze/Argent/Or + récits 3 paliers). |
| **Phase 5 : Performance, Monétisation & CI/CD** | ✅ Terminée | Tâches 5.1 & 5.2 ✅ (`PuzzleBitmapCache` LRU + `Dispatchers.Default`, `BackdropEffects`, Google AdMob + UMP RGPD avec IDs séparés debug/staging/release, `AdPacingPolicy` + `AssistQuotaPolicy` + modale de confirmation + workflow GitHub Actions CI + tests JUnit5). |
| **Phase 6 : Auto-Audit & Release Play Store** | ✅ Prêt Tests internes | Rapport [revue-code-2026-12-26.md](file:///d:/Work/Android/layered-jigsaw-android/doc/audit/revue-code-2026-12-26.md), icône adaptative, `com.kryssdev.layeredjigsaw`, Splash & jingle Kryss Studio, polices OFL, tutoriel, **6/6 tableaux Japon complets**, upload keystore configuré (`local.properties`). |

---

## Décisions Architecturales Actées

- **Emplacement :** `d:\Work\Android\layered-jigsaw-android` (dépôt Godot `d:\Work\Android\layered-Jigsaw` conservé intact en référence).
- **Stack :** Kotlin + Jetpack Compose (Material 3) + Clean Architecture + MVI + Media3 (`ExoPlayer`).
- **Cibles SDK :** `minSdk = 26` (Android 8.0+), `targetSdk = 36`, `compileSdk = 36`.
- **Identifiant Play Store :** `com.kryssdev.layeredjigsaw` (`applicationIdSuffix = ".dev"` en debug, `versionName = "1.0.0"`).
