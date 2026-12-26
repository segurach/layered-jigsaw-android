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

## 3. Bloquants Avant Publication Google Play — ✅ Tous Soldés

1. **✅ Icône adaptative (`res/mipmap-anydpi-v26/ic_launcher*.xml` + `AndroidManifest.xml`) :**
   - Icône vectorielle 3 couches parchemin / or / ardoise + fond papier + calque monochrome Android 13+ branchée (`android:icon` + `android:roundIcon`).
2. **✅ `applicationId` aligné sur la charte Kryss Studio :**
   - `com.kryssdev.layeredjigsaw` (`versionName = "1.0.0"`, `versionCode = 1`) avec `applicationIdSuffix = ".dev"` et `versionNameSuffix = "-dev"` en debug.
3. **✅ Splash Screen & Jingle officiel Kryss Studio :**
   - `KryssStudioSplashOverlay` (`#121418`, Coq-`K` `ic_kryss_studio_emblem.webp`, `KRYSS STUDIO` / `PRÉSENTE`, balayage lumineux, *tap-to-skip*, jingle `sfx_kryss_studio.ogg` joué une fois au démarrage à froid) raccordé sur `Theme.SplashScreen` (`@color/kryss_anthracite` + `@drawable/splash_empty_icon`) sans flash.

---

## 4. Dette Technique & Opportunités (Suivi)

### A. Découpages effectués & restants (Règle 8)
- **✅ Déjà découpés :** `MuseumVideoPlayer.kt` extrait de `MuseumScreen.kt` ; `PuzzleBoardGestures.kt` extrait de `PuzzleBoardCanvas.kt`.
- **Restant (non bloquant) :** `PuzzleViewModel.kt` (`629`), `PuzzleScreen.kt` (`468`), `PuzzleBoardCanvas.kt` (`368`), `PuzzleHud.kt` (`301`).

### B. Avertissement de dépréciation
- **✅ Corrigé :** `DiagnosticScreen.kt` migré de `LocalClipboardManager` vers `LocalClipboard` + `ClipEntry`.

### C. Contenu & Finition Produit
- Finaliser les **5 tableaux Japon restants** (Nikko, Kyoto, Nara, Osaka, Kamakura) selon [suivi-carnet-japon.md](file:///d:/Work/Android/layered-jigsaw-android/doc/suivi-carnet-japon.md).
- Brancher les vrais IDs **AdMob Rewarded** (`AdMobRewardedAdServiceStub`) uniquement quand les blocs d'annonces Play Console sont créés (aucun interstitiel mid-action).
- Configurer la signature release via secrets GitHub Actions (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) pour activer la signature automatique de `.github/workflows/android_ci.yml`.
- Vérifier que les textes d'attribution musique ([credits-audio.md](file:///d:/Work/Android/layered-jigsaw-android/doc/credits-audio.md)) sont repris dans la fiche Play Store si souhaité.
- **Sécurité / Confidentialité Play Console :** jeu 100 % hors-ligne, zéro collecte PII, `DiagnosticScreen` désactivé en `release`.
