# État du Projet — Layered Jigsaw (Android Natif)

**Dernière mise à jour :** 2026-12-22
**Phase en cours :** Phase 2 (Terminée ✅) → Prêt pour **Phase 3 : Domaine Pur, RNG Seedé & Persistance** (Tâche 3.1)

---

## Avancement par Phase (`cadre-projet-ia`)

| Phase | Statut | Progression |
| :--- | :---: | :--- |
| **Phase 1 : Specs & Assets** | ✅ Terminée | `AGENTS.md`, specs fonctionnelles, inventaire des assets, `backlog.md` créés. |
| **Phase 2 : Armure IA, Gradle, Splash, Logging & i18n** | ✅ Terminée | Tâches 2.1, 2.2 & 2.3 ✅ (Gradle 8.14.3, ktlint/detekt/lint, Thème Papier Crème `#F9F7F2`, Boot Splash fluide, i18n FR/EN, `LogFileStore` + `FileLoggingTree` + `DiagnosticScreen` + tests JUnit5). |
| **Phase 3 : Domaine Pur, RNG Seedé & Persistance** | ⏳ À démarrer | Prochaine étape : Tâche 3.1 (Modèles de domaine purs & `GeneratePuzzleUseCase` seedé). |
| **Phase 4 : Assemblage Atomique (MVI + Compose)** | ⬜ En attente | Personnages, Galerie, Plateau Canvas 2D + Decks + HUD, Audio 3 couches, Mode Musée Media3. |
| **Phase 5 : Performance, Monétisation & CI/CD** | ⬜ En attente | Cache Bitmap, AGSL/fallback, AdMob Rewarded, GitHub Actions AAB. |
| **Phase 6 : Auto-Audit & Release Play Store** | ⬜ En attente | Revue critique, tests UI, validation AAB final. |

---

## Décisions Architecturales Actées

- **Emplacement :** `d:\Work\Android\layered-jigsaw-android` (dépôt Godot `d:\Work\Android\layered-Jigsaw` conservé intact en référence).
- **Stack :** Kotlin + Jetpack Compose (Material 3) + Clean Architecture + MVI + Media3 (`ExoPlayer`).
- **Cibles SDK :** `minSdk = 26` (Android 8.0+), `targetSdk = 35`, `compileSdk = 35`.
- **Package provisoire :** `com.layeredjigsaw.app` (à confirmer avant publication Play Store si nom de domaine d'agence défini).
