# Backlog — Layered Jigsaw (Android Natif Kotlin / Compose)

Ce backlog suit la **séquence en 6 phases** (`cadre-projet-ia`) et respecte le format déterministe (Règle Globale 7).

---

## Phase 1 : Cadrage des Spécifications & Assets de Référence

* [x] **Tâche 1.1 : Constitution technique, specs fonctionnelles et inventaire des assets**
  * **Fichiers concernés :** [AGENTS.md](file:///d:/Work/Android/layered-jigsaw-android/AGENTS.md), [gameplay-et-architecture.md](file:///d:/Work/Android/layered-jigsaw-android/doc/specs/gameplay-et-architecture.md), [inventaire-assets.md](file:///d:/Work/Android/layered-jigsaw-android/doc/assets/inventaire-assets.md), [etat-du-projet.md](file:///d:/Work/Android/layered-jigsaw-android/doc/etat-du-projet.md)
  * **Objectif :** Poser la gouvernance du projet Android natif, formaliser toutes les mécaniques de *Layered Jigsaw*, auditer les assets Godot à migrer/optimiser et initialiser le suivi vivant.
  * **Prompt Antigravity :**
    > "Crée le dépôt `layered-jigsaw-android` avec `AGENTS.md`, les spécifications fonctionnelles/architecturales dans `doc/specs/`, l'inventaire des assets avec plan d'optimisation dans `doc/assets/`, le backlog déterministe `backlog.md` et le tableau de bord `doc/etat-du-projet.md`."

---

## Phase 2 : Armure IA, Squelette Gradle, Splash Screen, Logging & i18n

* [x] **Tâche 2.1 : Initialisation Gradle Kotlin DSL, Version Catalog, Lint/Detekt et variantes de build**
  * **Fichiers concernés :** [settings.gradle.kts](file:///d:/Work/Android/layered-jigsaw-android/settings.gradle.kts), [build.gradle.kts](file:///d:/Work/Android/layered-jigsaw-android/build.gradle.kts), [app/build.gradle.kts](file:///d:/Work/Android/layered-jigsaw-android/app/build.gradle.kts), [gradle/libs.versions.toml](file:///d:/Work/Android/layered-jigsaw-android/gradle/libs.versions.toml)
  * **Objectif :** Créer un projet Android Gradle compilable (`minSdk 26`, `targetSdk 35`, `compileSdk 35`) avec Jetpack Compose Material 3, Version Catalog centralisé, variantes `debug` / `staging` / `release` (signing via variables d'environnement), `ktlint`, `detekt` et `JUnit5 + Truth + Coroutines Test`.
  * **Prompt Antigravity :**
    > "Initialise le projet Android Kotlin DSL dans `d:\Work\Android\layered-jigsaw-android` avec `gradle/libs.versions.toml`, `minSdk = 26`, `targetSdk = 35`, Jetpack Compose BOM Material 3, `lifecycle-runtime-compose`, `core-splashscreen`, `datastore-preferences`, `media3-exoplayer`, `timber`, `ktlint`, `detekt`, et `JUnit5/MockK/Truth`. Configure les buildTypes `debug` (`.debug`), `staging` (`.staging`) et `release` (R8 + signingConfig via variables d'environnement). Vérifie que `./gradlew assembleDebug testDebugUnitTest` passe."

* [x] **Tâche 2.2 : Thème Papier Crème, Boot Splash fluide (Règle 6) et i18n (`strings.xml` FR/EN)**
  * **Fichiers concernés :** [Theme.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/ui/theme/Theme.kt), [MainActivity.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/MainActivity.kt), [themes.xml](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/res/values/themes.xml), [strings.xml](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/res/values/strings.xml)
  * **Objectif :** Mettre en place l'identité visuelle papier crème (`#F9F7F2`), configurer `androidx.core:core-splashscreen` sans flash blanc/noir avec fondu sortant de 300ms, et poser les catalogues de chaînes FR + EN (`values-en/strings.xml`).
  * **Prompt Antigravity :**
    > "Implémente le thème Material 3 `LayeredJigsawTheme` (fond `#F9F7F2`, surface papier, accent ardoise `#3F3F3F`, typographie Serif/Sans-Serif) et configure `installSplashScreen()` dans `MainActivity` avec `windowSplashScreenBackground = #F9F7F2` et fondu sortant fluide. Crée `values/strings.xml` (FR) et `values-en/strings.xml` (EN) pour tous les libellés d'interface."

* [x] **Tâche 2.3 : Système de logs persistants & Visualiseur de Diagnostic embarqué (Règle 1)**
  * **Fichiers concernés :** [FileLoggingTree.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/logging/FileLoggingTree.kt), [DiagnosticScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/logging/DiagnosticScreen.kt), [file_paths.xml](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/res/xml/file_paths.xml)
  * **Objectif :** Écrire les logs Timber dans `filesDir/logs/` avec rotation (max 1 Mo, 3 fichiers) et exposer un écran Compose `DiagnosticScreen` (lecture, copie presse-papiers, partage `FileProvider`), actif uniquement en `debug` et `staging`.
  * **Prompt Antigravity :**
    > "Implémente `FileLoggingTree` (format `[ISO-8601] [LEVEL] [TAG] message`, rotation à 1 Mo sur 3 fichiers dans `filesDir/logs/`) branché dans `LayeredJigsawApp` uniquement hors `release`. Ajoute `DiagnosticScreen` (Compose < 180 lignes) avec console monospace défilante, bouton Copier et bouton Partager via `FileProvider`, plus tests unitaires de rotation de fichiers."

---

## Phase 3 : Couche Domaine Pure, RNG Seedé, Validation & Persistance

* [x] **Tâche 3.1 : Modèles de domaine purs & Générateur de puzzle déterministe seedé (Règle 3)**
  * **Fichiers concernés :** [PuzzleModels.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/domain/model/PuzzleModels.kt), [GeneratePuzzleUseCase.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/domain/usecase/GeneratePuzzleUseCase.kt), [GeneratePuzzleUseCaseTest.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/test/java/com/layeredjigsaw/app/domain/usecase/GeneratePuzzleUseCaseTest.kt)
  * **Objectif :** Modéliser `DifficultyRank` (3×3, 5×5, 8×8), `PuzzlePiece`, `LayerId`, `GridCoord`, `PieceCluster` en Kotlin pur (0 import `android.*`) et générer les pièces actives (alpha-skipping) + deck mélangé avec `kotlin.random.Random(seed)`.
  * **Prompt Antigravity :**
    > "Crée les modèles immuables du domaine et `GeneratePuzzleUseCase(seed: Long)` en Kotlin pur : calcul de la grille selon `DifficultyRank`, filtrage des cellules vides via une abstraction `AlphaMask`, calcul des bordures externes et mélange déterministe du deck via `Random(seed)`. Écris la suite de tests unitaires JUnit5 vérifiant la reproductibilité exacte à graine identique."

* [x] **Tâche 3.2 : Logique pure de Snap, Clustering et Validation de couche**
  * **Fichiers concernés :** [SnapAndClusterUseCase.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/domain/usecase/SnapAndClusterUseCase.kt), [SnapAndClusterUseCaseTest.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/test/java/com/layeredjigsaw/app/domain/usecase/SnapAndClusterUseCaseTest.kt)
  * **Objectif :** Implémenter en logique pure le snap sur cible, la fusion de groupes voisins (`Manhattan == 1`, seuil 10 % de la largeur de pièce), la mise à jour du périmètre et la détection de fin de couche / victoire.
  * **Prompt Antigravity :**
    > "Implémente `SnapAndClusterUseCase` et `ValidateLayerCompletionUseCase` en Kotlin pur : snap individuel et par cluster, fusion transitive de clusters voisins, verrouillage des pièces atteignant leur cible et détection de fin de couche. Couvre tous les cas limites avec des tests unitaires JUnit5."

* [x] **Tâche 3.3 : Règles de progression hiérarchique, Catalogue JSON validé & Persistance DataStore**
  * **Fichiers concernés :** [ComputeUnlockStatusUseCase.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/domain/usecase/ComputeUnlockStatusUseCase.kt), [LevelCatalogParser.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/data/catalog/LevelCatalogParser.kt), [DataStoreProgressRepository.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/data/persistence/DataStoreProgressRepository.kt)
  * **Objectif :** Implémenter les règles de déblocage (niveaux 1–5 ≥ 1★, niveau 6 ≥ 2★ sur 1–5, niveau 7 = 3★ sur 1–6), les `PendingRewards`, la lecture/validation stricte du catalogue JSON et la sauvegarde de progression + session DataStore.
  * **Prompt Antigravity :**
    > "Implémente `ComputeUnlockStatusUseCase` (avec tests JUnit5 exhaustifs sur les niveaux 1–7 et `PendingRewards`), le parseur strict `LevelCatalogParser` (normalisation avec valeurs par défaut saines, zéro cast aveugle) et les dépôts DataStore pour la progression et la session en cours."

* [x] **Tâche 3.4 : Migration optimisée des assets (images WebP, audio, vidéos `.mp4` et VectorDrawables)**
  * **Fichiers concernés :** [levels_catalog.json](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/assets/levels_catalog.json), `app/src/main/assets/puzzles/`, `app/src/main/res/raw/`, `app/src/main/res/drawable/`
  * **Objectif :** Copier et optimiser uniquement les assets utiles depuis `d:\Work\Android\layered-Jigsaw` (WebP pour les couches de niveaux 1 & 2, `.mp4` optimisés, audio MP3/OGG, icônes vectorielles XML < 15 Ko au total).
  * **Prompt Antigravity :**
    > "Migre les couches des niveaux 1 et 2, les sons de `Assets/Audio/` et les vidéos `.mp4` dans le projet Android, crée les VectorDrawables XML des icônes HUD (menu, retry, ghost, aim, zoom, lock, play, close) et génère `assets/levels_catalog.json`."

---

## Phase 4 : Assemblage Atomique de l'Interface (MVI + Compose)

* [x] **Tâche 4.1 : Écran Sélection de Personnages (Carrousel Slide & Scroll + Halo)**
  * **Fichiers concernés :** [CharacterSelectorScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/characters/CharacterSelectorScreen.kt), [CharacterCard.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/characters/CharacterCard.kt), [CharacterSelectorViewModel.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/characters/CharacterSelectorViewModel.kt)
  * **Objectif :** Construire le hub carrousel (`HorizontalPager`) avec mise à l'échelle au focus, progression en étoiles, halo doux et ergonomie Slide & Scroll (Règle 2).
  * **Prompt Antigravity :**
    > "Implémente l'écran `CharacterSelectorScreen` en MVI strict (`UiState`/`UiIntent`/`UiEvent`), découpé en composables atomiques (< 180 lignes), avec `HorizontalPager`, effet d'échelle au centre, `collectAsStateWithLifecycle()`, et accès caché au `DiagnosticScreen` en `debug`/`staging`."

* [x] **Tâche 4.2 : Écran Galerie de Niveaux & Popup de Sélection de Rang**
  * **Fichiers concernés :** [GalleryScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/gallery/GalleryScreen.kt), [LevelTile.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/gallery/LevelTile.kt), [LevelDetailSheet.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/gallery/LevelDetailSheet.kt), [GalleryViewModel.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/gallery/GalleryViewModel.kt)
  * **Objectif :** Afficher la grille de niveaux (1–7) avec états verrouillé/débloqué, animations d'étoiles en cascade (`PendingRewards`), feuille modale de choix de rang (Bronze/Argent/Or) et bouton Mode Musée pour les niveaux terminés.
  * **Prompt Antigravity :**
    > "Implémente `GalleryScreen`, `LevelTile` (compatible Slide & Scroll via `.clickable`), `LevelDetailSheet` (ModalBottomSheet Material 3 pour choisir Bronze/Argent/Or ou revoir le Mode Musée) et `GalleryViewModel` avec gestion des animations `PendingRewards`."

* [x] **Tâche 4.3 : Plateau de Puzzle 2D (`Canvas` Compose), Caméra Pinch/Pan & Decks**
  * **Fichiers concernés :** [PuzzleScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleScreen.kt), [PuzzleBoardCanvas.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleBoardCanvas.kt), [CameraTransformState.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/CameraTransformState.kt), [DeckRail.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/DeckRail.kt), [PuzzleHud.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleHud.kt), [PuzzleViewModel.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/puzzle/PuzzleViewModel.kt)
  * **Objectif :** Implémenter le plateau interactif 3 couches sur `Canvas` Compose : pan 1 doigt, pinch-to-zoom 2 doigts, drag de pièce/cluster avec ombre portée, particules de snap, pile de 3 decks, aides (Ghost, Aim Assist, Auto-Zoom) et auto-save debounced.
  * **Prompt Antigravity :**
    > "Implémente l'écran `PuzzleScreen` découpé en modules atomiques (< 200 lignes chacun) : `CameraTransformState`, `PuzzleBoardCanvas` (rendu des 3 couches, grille, pièces, clusters, ghost, particules), `DeckRail` (3 decks verrouillables), `PuzzleHud` (boutons auto-hide + lock) et `PuzzleViewModel` MVI connecté aux Use Cases du domaine."

* [x] **Tâche 4.4 : Moteur Audio Adaptatif 3 Couches & Écran Mode Musée (Media3 ExoPlayer)**
  * **Fichiers concernés :** [AdaptiveAudioEngine.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/audio/AdaptiveAudioEngine.kt), [MuseumScreen.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/presentation/museum/MuseumScreen.kt)
  * **Objectif :** Jouer les 3 couches musicales en fondu progressif, les SFX (`SoundPool` avec pitch seedé) et la cinématique vidéo `.mp4` en boucle via Media3 `ExoPlayer` avec nettoyage strict dans `DisposableEffect` (Règle 4).
  * **Prompt Antigravity :**
    > "Implémente `AdaptiveAudioEngine` (`SoundPool` pour grab/drop/snap/bell/ui/victory + lecture synchronisée 3 couches musicales avec crossfade) et `MuseumScreen` utilisant `androidx.media3.exoplayer.ExoPlayer` (boucle `.mp4`, récit narratif, actions Niveau suivant / Galerie) avec libération complète dans `DisposableEffect` et pause sur `Lifecycle.Event.ON_PAUSE`."

---

## Phase 5 : Performance, Monétisation (AdMob) & CI/CD Play Store

* [x] **Tâche 5.1 : Cache Bitmap, décodage hors-UI & Effets AGSL API 33+ avec fallback API 26–32**
  * **Fichiers concernés :** [PuzzleBitmapCache.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/data/bitmap/PuzzleBitmapCache.kt), [AssetPuzzleLayerLoader.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/data/bitmap/AssetPuzzleLayerLoader.kt), [BackdropEffects.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/ui/effects/BackdropEffects.kt)
  * **Objectif :** Décoder/découper les textures de puzzle en arrière-plan (`Dispatchers.Default`), recycler proprement les bitmaps et encapsuler les effets de flou/rayons (`RenderEffect`/AGSL sur API 33+, fallback propre sur API 26–32).
  * **Prompt Antigravity :**
    > "Implémente `PuzzleBitmapCache` (LRU cache + décodage `Dispatchers.Default` + annulation coroutine) et `BackdropEffects` avec branchement `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU`."

* [x] **Tâche 5.2 : Abstraction Pubs Récompensées (AdMob) & Pipeline GitHub Actions**
  * **Fichiers concernés :** [RewardedAdService.kt](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/java/com/layeredjigsaw/app/core/ads/RewardedAdService.kt), [android_ci.yml](file:///d:/Work/Android/layered-jigsaw-android/.github/workflows/android_ci.yml)
  * **Objectif :** Brancher une interface `RewardedAdService` (`FakeRewardedAdService` en debug/tests, implémentation AdMob pour staging/release) et configurer la CI GitHub Actions (ktlint + detekt + tests unitaires + build AAB signé).
  * **Prompt Antigravity :**
    > "Crée `RewardedAdService` avec implémentation fake en debug et stub/adapter AdMob injectable pour la recharge d'aides (Ghost / Aim Assist). Ajoute `.github/workflows/android_ci.yml` exécutant `ktlintCheck`, `detekt`, `testDebugUnitTest` et `bundleRelease`."

---

## Phase 6 : Auto-Audit Critique & Préparation Release Play Store

* [x] **Tâche 6.1 : Auto-audit final, tests UI Compose et checklist Play Store**
  * **Fichiers concernés :** [revue-code-2026-12-26.md](file:///d:/Work/Android/layered-jigsaw-android/doc/audit/revue-code-2026-12-26.md)
  * **Objectif :** Auditer l'ensemble de la base de code (taille des fichiers, fuites mémoire, couverture de tests, poids de l'AAB, icônes adaptatives, conformité Play Store) et solder les anomalies éventuelles avant publication.
  * **Prompt Antigravity :**
    > "Réalise un auto-audit complet du dépôt `layered-jigsaw-android` dans `doc/audit/`, vérifie la conformité aux 8 règles globales, exécute toute la suite de validation (`ktlintCheck`, `detekt`, `lintDebug`, `testDebugUnitTest`, `bundleRelease`) et vérifie le poids final de l'AAB."
