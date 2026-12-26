# Auto-Audit Critique & Checklist Pré-Release — Layered Jigsaw

**Date :** 2026-12-26  
**Commit audité :** `71988a5` *(Phase 5 complète)*  
**Statut global :** Build, lint, detekt, tests unitaires et **AAB `bundleRelease` (R8)** **100 % verts** — **3 points bloquants Play Store** à traiter avant publication.

---

## 1. Métriques & Validation Technique

| Contrôle | Résultat | Détails |
| :--- | :---: | :--- |
| `ktlintCheck` | ✅ Vert | 0 erreur de style |
| `detekt` | ✅ Vert | 0 violation |
| `lintDebug` | ✅ Vert | 0 erreur |
| `testDebugUnitTest` | ✅ Vert | Tous les tests JUnit5/Truth/Turbine passent (domaine, data, ViewModels, cache LRU, pubs) |
| `assembleDebug` | ✅ Vert | APK debug : **`29,38 Mo`** |
| `bundleRelease` (R8 + `shrinkResources`) | ✅ Vert | **AAB release : `19,37 Mo`** *(100 % compilé du premier coup !)* |
| Imports `android.*` dans `domain/` | ✅ 0 | Domaine Kotlin strictement pur |
| `println` / `Log.*` / `Random.Default` / `!!` | ✅ 0 | Zéro fuite de debug, zéro RNG global, zéro `!!` |

---

## 2. Répartition du Poids des Assets (`~14,5 Mo`)

- **Vidéos Flow `9:16` / `8 s` (`app/src/main/assets/videos/`) :** `8,44 Mo` (6 tableaux Japon) + `1,04 Mo` (`artist_level_03.mp4` POC) = **`9,48 Mo`**.
- **Musiques Pixabay sans Content ID (`res/raw/*.ogg`, `-18 LUFS`) :** **`2,78 Mo`** (`music_menu_espresso_brown.ogg` `1,36 Mo` + `music_japan_koto.ogg` `1,42 Mo`).
- **SFX (`res/raw/*.mp3`) :** **`1,00 Mo`** *(opportunité : `sfx_bell.mp3` = `614,7 Ko` et `sfx_victory.mp3` = `253,1 Ko` convertibles en `.ogg` pour gagner ~`700 Ko`)*.
- **Couches WebP (`assets/puzzles/`) :** **`1,28 Mo`** (Tokyo + portrait Japon + POC Gare).

---

## 3. Bloquants Avant Publication Google Play

> [!CAUTION]
> Ces 3 éléments doivent impérativement être réglés avant de soumettre le premier AAB sur la Google Play Console (`kryss-studio-release`).

1. **Icône adaptative manquante (`res/mipmap-*` + `android:icon`)**
   - [AndroidManifest.xml](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/AndroidManifest.xml) ne déclare ni `android:icon` ni `android:roundIcon`. Play Console rejette tout AAB sans icône adaptative (foreground/background/monochrome).
2. **`applicationId` provisoire vs charte Kryss Studio**
   - Actuellement `com.layeredjigsaw.app` (suffix `.debug`) dans [app/build.gradle.kts](file:///d:/Work/Android/layered-jigsaw-android/app/build.gradle.kts).
   - Charte studio : `com.kryssdev.layeredjigsaw` (avec `applicationIdSuffix = ".dev"` en debug). *À trancher et migrer définitivement avant le tout premier upload Play Store.*
3. **Splash Screen & Jingle officiel Kryss Studio**
   - Charte studio : écran d'amorce anthracite `#121418`, emblème Coq-`K` (`ic_kryss_studio_emblem.webp`), *tap-to-skip*, jingle cinéma `sfx_kryss_studio.ogg` joué une fois au démarrage à froid.
   - Actuellement : boot direct sur Papier Crème `#F9F7F2`.

---

## 4. Dette Technique & Opportunités (Non Bloquants)

### A. Fichiers dépassant la cible 150–200 lignes (Règle 8)
- **Priorité haute :**
  - [PuzzleViewModel.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleViewModel.kt) (`629` lignes) → extraire `PuzzleSessionCodec` (restore/save) et `PuzzleAssistController`.
  - [PuzzleBoardCanvas.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleBoardCanvas.kt) (`468` lignes) → extraire `PuzzleBoardGestures.kt` et `PuzzlePieceRenderer.kt`.
  - [PuzzleScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleScreen.kt) (`468` lignes) → extraire `PuzzleEffects.kt` et `PuzzleHudOverlays.kt`.
  - [MuseumScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/museum/MuseumScreen.kt) (`362` lignes) → extraire `MuseumVideoPlayer.kt`.
- **Priorité moyenne :** `PuzzleHud.kt` (`301`), `SnapAndClusterUseCase.kt` (`288`), `CharacterSelectorScreen.kt` (`236`), `DeckRail.kt` (`224`), `LayeredJigsawNavHost.kt` (`212`).

### B. Avertissement de dépréciation
- [DiagnosticScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/logging/DiagnosticScreen.kt) (ligne 53) : `LocalClipboardManager` déprécié → migrer vers `LocalClipboard`.

### C. Contenu & Finition Produit
- Finaliser les **5 tableaux Japon restants** (Nikko, Kyoto, Nara, Osaka, Kamakura) selon [suivi-carnet-japon.md](file:///d:/Work/Android/layered-jigsaw-android/doc/suivi-carnet-japon.md).
- Brancher les vrais IDs **AdMob Rewarded** (`AdMobRewardedAdServiceStub`) uniquement quand les blocs d'annonces Play Console sont créés (aucun interstitiel mid-action).
- Configurer la signature release via secrets GitHub Actions (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) pour activer la signature automatique de `.github/workflows/android_ci.yml`.
- Vérifier que les textes d'attribution musique ([credits-audio.md](file:///d:/Work/Android/layered-jigsaw-android/doc/credits-audio.md)) sont repris dans la fiche Play Store si souhaité.
- **Sécurité / Confidentialité Play Console :** jeu 100 % hors-ligne, zéro collecte PII, `DiagnosticScreen` désactivé en `release`.
