# AGENTS.md — Constitution Technique (Layered Jigsaw Android)

Ce document est la **constitution technique** du projet **Layered Jigsaw** (Android natif, Kotlin + Jetpack Compose). Tout agent IA ou développeur intervenant sur ce dépôt doit appliquer ces règles sans exception.

---

## 1. Stack & Cibles

- **Langage :** Kotlin (strict, zéro `!!` non justifié, zéro cast aveugle `as`).
- **UI :** Jetpack Compose + Material Design 3 + `Canvas` Compose pour le plateau de puzzle 2D.
- **Architecture :** Clean Architecture (`domain` / `data` / `presentation`) + MVI strict (`UiState`, `UiIntent`, `UiEvent`).
- **SDK Android :** `minSdk = 26` (Android 8.0+), `targetSdk = 36`, `compileSdk = 36`.
- **Vidéo (Mode Musée) :** AndroidX Media3 (`ExoPlayer`) avec `.mp4` natif (décodage matériel).
- **Audio adaptatif :** `SoundPool` (SFX courts avec variation de pitch) + `ExoPlayer` / `MediaPlayer` synchronisés pour les 3 couches musicales.
- **Persistance :** Jetpack DataStore (Preferences / Proto) ou Room avec validation stricte aux frontières.
- **DI :** Hilt ou injection par constructeur pure (selon module).
- **Build :** Gradle Kotlin DSL (`.gradle.kts`) + Version Catalog (`gradle/libs.versions.toml`), variantes `debug`, `staging`, `release` (AAB signé via variables d'environnement).

---

## 2. Séparation des Couches (Clean Architecture + MVI)

1. **`domain/` (Kotlin pur — AUCUN import `android.*`) :**
   - Entités immuables (`LevelDefinition`, `PuzzlePiece`, `PieceCluster`, `LayerState`, `LevelProgress`, `DifficultyRank`).
   - Use Cases purs (`GeneratePuzzleUseCase`, `SnapPieceUseCase`, `MergeClustersUseCase`, `ComputeUnlockStatusUseCase`, `ValidateLayerCompletionUseCase`).
   - Interfaces de repositories (`LevelRepository`, `ProgressRepository`, `SessionRepository`).
   - **Couverture de tests unitaires JUnit5 obligatoire sur 100 % de la logique pure.**
2. **`data/` :**
   - Implémentations des repositories, chargement des catalogues JSON/assets, sauvegarde DataStore/Room.
   - **Validation aux frontières :** toute donnée brute (JSON, DataStore, préférences) passe par une fonction pure de normalisation/validation typée avant d'entrer dans le domaine.
3. **`presentation/` :**
   - Écrans Compose atomiques (**150–200 lignes max par fichier**).
   - `ViewModel` MVI exposant `StateFlow<UiState>` et `Flow<UiEvent>` (`Channel`), recevant `handleIntent(UiIntent)`.
   - Collecte obligatoire via `collectAsStateWithLifecycle()`.
   - Aucune logique métier lourde dans les composables, aucun détail cosmétique dans le domaine.

---

## 3. Garde-Fous Non Négociables (Règles Globales)

1. **Logging & Diagnostic Embarqué (Règle 1) :**
   - Timber + `FileLoggingTree` écrivant dans `filesDir/logs/` avec rotation (max 1 Mo, 3 fichiers).
   - Écran `DiagnosticScreen` (accessible en `debug`/`staging` via triple-tap sur la version) avec lecture temps réel, copie presse-papiers et partage `FileProvider`.
   - Aucune donnée sensible/PII dans les logs ; désactivé en `release`.
2. **Ergonomie Tactile "Slide & Scroll" (Règle 2) :**
   - Les cartes/boutons dans les carrousels et grilles (`LazyRow`, `LazyVerticalGrid`, `HorizontalPager`) utilisent `.clickable` / `.combinedClickable` standards pour ne jamais bloquer le scroll parent.
3. **Déterminisme par Graine (Règle 3) :**
   - Tout mélange de deck, dispersion de pièces ou variation procédurale injecte un `kotlin.random.Random(seed)` dédié (jamais de `Random.Default` global).
4. **Gestion Mémoire & Cycle de Vie (Règle 4) :**
   - Coroutines uniquement dans `viewModelScope` ou `rememberCoroutineScope`.
   - `DisposableEffect` obligatoire pour libérer `ExoPlayer`, `SoundPool`, listeners et ressources bitmap hors écran.
   - Zéro référence `Context`/`Activity` dans les `ViewModel`.
5. **Boot Splash & Identité Visuelle (Règle 6) :**
   - API `androidx.core:core-splashscreen` avec `windowSplashScreenBackground` raccordé exactement à la couleur crème papier (`#F9F7F2`) du premier écran Compose + fondu sortant fluide.
6. **Internationalisation (i18n) :**
   - **Interdiction absolue** de coder des libellés visibles en dur dans Compose : tout texte utilisateur vit dans `res/values/strings.xml` (FR par défaut + `values-en/strings.xml`).
7. **Tolérance Zéro Bricolage & Interdiction des Monolithes (Règle 8) :**
   - Max 150–200 lignes par fichier/composable/service.
   - Effets visuels avancés : `RuntimeShader` (AGSL) encapsulé derrière une détection `Build.VERSION.SDK_INT >= 33` avec fallback Canvas/Compose propre sur API 26–32.

---

## 4. Séquence de Travail & Checklist Avant Livraison

Le projet suit la séquence en 6 phases du cadre `cadre-projet-ia` (voir `doc/etat-du-projet.md` et `backlog.md`).

Aucune tâche n'est considérée terminée sans validation complète :
- [ ] Formatage & lint vierges (`./gradlew ktlintCheck detekt lintDebug`).
- [ ] Compilation stricte sans erreur (`./gradlew assembleDebug`).
- [ ] Tests unitaires 100 % passants (`./gradlew testDebugUnitTest`).
- [ ] Aucun texte UI en dur, aucun `println` ou log de debug orphelin.
- [ ] `backlog.md` et `doc/etat-du-projet.md` mis à jour.
