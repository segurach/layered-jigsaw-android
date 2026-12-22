# Spécifications Fonctionnelles & Architecture — Layered Jigsaw (Android Natif)

## 1. Concept & Vision Produit

**Layered Jigsaw** est un jeu de puzzle 2D **cosy et narratif** sur Android : chaque tableau (souvenir d'un personnage) est décomposé en **3 couches empilées** :
1. **Couche 1 (Arrière-plan / Back)** : décor de fond.
2. **Couche 2 (Plan intermédiaire / Middle)** : éléments centraux avec transparence alpha.
3. **Couche 3 (Premier plan / Front)** : détails et sujets de devant avec transparence alpha.

Une fois les 3 couches assemblées, le tableau s'anime en **Mode Musée** (cinemagraph vidéo `.mp4` + récit narratif + récompenses d'étoiles).

---

## 2. Spécifications Fonctionnelles

### 2.1 Progression & Contenu
- **Personnages (Chapitres) :** sélection via un carrousel horizontal (`CharacterSelector`) avec halo lumineux, portrait et progression globale (étoiles gagnées / total).
  - Personnage 1 initial : **L'Artiste** (7 niveaux dont 2 secrets).
- **Niveaux (6 tableaux par carnet) :**
  - **Tableaux 1 à 4 (Itinéraire principal) :** Tableau 1 toujours débloqué ; Tableau `N` débloqué dès que le Tableau `N-1` a ≥ 1 étoile (Bronze).
  - **Tableau 5 (Tableau Caché) :** débloqué si les tableaux 1 à 4 ont tous ≥ 2 étoiles (Argent).
  - **Tableau 6 (Bonus Doré) :** débloqué si les tableaux 1 à 5 ont tous 3 étoiles (Or).
- **Rangs de difficulté par niveau :**
  - **Rang 1 — Bronze :** grille `3 × 3` (max 9 pièces / couche).
  - **Rang 2 — Argent :** grille `5 × 5` (max 25 pièces / couche).
  - **Rang 3 — Or :** grille `8 × 8` (max 64 pièces / couche).
- **Récompenses en attente (`PendingRewards`) :** les étoiles nouvellement gagnées déclenchent des animations d'apparition en cascade et la révélation des niveaux nouvellement débloqués au retour dans la galerie.

### 2.2 Gameplay du Puzzle
- **Découpage intelligent (Alpha-Skipping) :** les cellules d'une couche dont la proportion de pixels opaques (`alpha > 0.1`) est inférieure à `0.1%` ne génèrent pas de pièce à poser (la grille visuelle reste propre).
- **Decks par couche :** 3 piles (Decks) alignées sur le bord droit ; seule la couche active est déverrouillée. Les pièces d'un deck sont mélangées via un **RNG déterministe seedé**.
- **Caméra 2D interactive :**
  - Drag 1 doigt hors pièce = Pan.
  - Pinch 2 doigts = Zoom fluide (`0.25x` à `2.5x`, borné).
  - Drag sur une pièce = déplacement de la pièce (ou de son cluster entier) avec ombre portée et légère mise à l'échelle (`1.05x` si pièce isolée).
- **Snap & Clustering :**
  - **Snap grille :** si relâchée sous le seuil de distance de sa position cible, la pièce (et son cluster) se verrouille avec feedback haptique, son de snap et particules dorées.
  - **Clustering (fusion de voisines) :** si deux pièces libres adjacentes sur la grille (`Manhattan distance == 1`) sont rapprochées à moins de `10%` de la largeur d'une pièce, elles fusionnent en un cluster déplaçable d'un bloc (bordures internes masquées, contour externe conservé).
- **Sauvegarde de session en cours :** positions des pièces, clusters formés, couche courante, rang et charges d'aides sont persistés automatiquement (debounced) pour reprendre une partie interrompue.

### 2.3 Aides & Monétisation (Play Store Ready)
- **Ghost (Image fantôme) :** 3 charges par niveau ; révèle temporairement la couche en transparence derrière la grille.
- **Aim Assist (Guide de visée) :** 3 charges par niveau ; indique l'emplacement cible de la pièce sélectionnée.
- **Auto-Zoom :** option activable pour centrer la caméra sur la zone cible lors d'un drag.
- **Recharge par publicité récompensée (AdMob Rewarded) :** quand une aide atteint 0 charge, possibilité de regarder une pub récompensée pour recharger (abstraite derrière une interface `RewardedAdService` testable avec un fake en debug).

### 2.4 Audio Adaptatif & Mode Musée
- **Musique adaptative 3 couches :** Couche 1 démarre au début du niveau ; Couche 2 entre en fondu à la couche 2 ; Couche 3 entre en fondu à la couche 3.
- **SFX :** grab, drop, snap, cloche zen (fin de couche), ouverture UI, victoire (avec légère variation de pitch seedée).
- **Mode Musée (Victoire) :** fondu de la musique, lecture en boucle de la vidéo `.mp4` (`ExoPlayer` / Media3), affichage du texte narratif du souvenir, accès au niveau suivant ou retour galerie. Possibilité de revoir le Mode Musée depuis la galerie pour un niveau terminé.

---

## 3. Direction Artistique

- **Palette socle :** Papier crème chaud `#F9F7F2` (boot splash + fond par défaut), ardoise `#3F3F3F` pour les icônes neutres, accent dynamique par niveau (`themeColor` + `uiColor`).
- **Typographie :** Police Serif élégante pour les titres et récits narratifs, Sans-Serif lisible pour les contrôles.
- **Effets visuels (API 26–35) :**
  - API 33+ : flou d'arrière-plan (`RenderEffect` / AGSL) et rayons lumineux doux.
  - API 26–32 : fallback propre par dégradés radiaux, opacité et vignettes Compose (sans crash ni dégradation visuelle).

---

## 4. Architecture Cible (Clean Architecture + MVI)

```text
app/src/main/java/com/layeredjigsaw/app/
├── core/
│   ├── logging/          # Timber + FileLoggingTree (rotation 1Mo) + DiagnosticScreen
│   ├── audio/            # AdaptiveAudioEngine (3 couches + SoundPool)
│   ├── ads/              # RewardedAdService (interface + FakeDebug + AdMob)
│   ├── dispatchers/      # DispatcherProvider (injectable pour tests)
│   └── ui/theme/         # Material 3 Theme, palette papier crème, typographie
├── domain/               # Kotlin pur (0 import android.*)
│   ├── model/            # LevelDefinition, PuzzlePiece, PieceCluster, DifficultyRank, SessionState
│   ├── repository/       # LevelRepository, ProgressRepository, SessionRepository
│   └── usecase/          # GeneratePuzzleUseCase (seedé), SnapAndClusterUseCase, UnlockRulesUseCase
├── data/
│   ├── catalog/          # AssetLevelCatalog + normalisation stricte JSON -> Domain
│   ├── persistence/      # DataStoreProgressRepository, DataStoreSessionRepository
│   └── mapper/           # Mappers purs avec valeurs par défaut saines
└── presentation/
    ├── navigation/       # NavHost Compose (Characters -> Gallery -> Puzzle -> Museum -> Diagnostic)
    ├── characters/       # CharacterSelectorScreen + ViewModel + MVI Contract
    ├── gallery/          # GalleryScreen + LevelDetailSheet + ViewModel + MVI Contract
    ├── puzzle/           # PuzzleScreen + PuzzleCanvas + CameraController + DeckPanel + HUD + VM
    └── museum/           # MuseumScreen (Media3 ExoPlayer) + ViewModel
```
