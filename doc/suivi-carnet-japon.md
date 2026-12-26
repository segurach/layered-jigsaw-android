# Suivi de Production — Carnet 1 : Voyage au Japon

**Dernière mise à jour :** 2026-12-26 (18 h 55 CET)  
**Objectif :** Reprendre en un coup d'œil la finalisation des 6 tableaux *Voyage au Japon* (peeling Nano Banana, extraction JDK 25, vidéos Google Flow `9:16` / `8 s`, intégration `levels_catalog.json`).  
**Référence artistique :** [carnet-voyage-japon.md](file:///d:/Work/Android/layered-jigsaw-android/doc/specs/carnet-voyage-japon.md) · [bible-univers-carnet-de-voyage.md](file:///d:/Work/Android/layered-jigsaw-android/doc/specs/bible-univers-carnet-de-voyage.md)

---

## 1. État Global des 6 Tableaux

| # | Lieu | Master (`tools/museum-source/`) | `no_front` | `back_only` | WebP extraits (`assets/puzzles/japan/`) | Vidéo Flow (`9:16`, `8 s`) | Catalogue & App |
| :-: | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| 1 | **Tokyo** (*Asakusa & Skytree*) | ✅ `japan_01_tokyo_master.jpg` | ✅ | ✅ | ✅ (`374,5 Ko`, `MAE 2,44`) | ✅ `japan_01_tokyo.mp4` (`1,21 Mo`) | ✅ Commit `d07a79c` & installé Pixel |
| 2 | **Nikko** (*Le Pont Sacré*) | ✅ `japan_02_nikko_master.jpg` | ✅ Validé | ⏳ Bloqué 429 | ⬜ | ✅ `japan_02_nikko.mp4` (`1,50 Mo`) | ⬜ |
| 3 | **Kyoto** (*Musée de la Geisha*) | ✅ `japan_03_kyoto_master.jpg` | ⏳ Bloqué 429 | ⬜ | ⬜ | ✅ `japan_03_kyoto.mp4` (`1,19 Mo`) | ⬜ |
| 4 | **Nara** (*Matin doré avec les daims*) | ✅ `japan_04_nara_master.jpg` | ✅ Validé | ⬜ | ⬜ | ✅ `japan_04_nara.mp4` (`1,78 Mo`) | ⬜ |
| 5 | **Osaka** (*Soirée Street Food*) | ✅ `japan_05_osaka_master.jpg` | ⬜ | ⬜ | ⬜ | ✅ `japan_05_osaka.mp4` (`1,37 Mo`) | ⬜ |
| 6 | **Kamakura** (*Le Petit Train de la Mer*) | ✅ `japan_06_kamakura_master.jpg` | ⏳ Bloqué 429 | ⬜ | ⬜ | ✅ `japan_06_kamakura.mp4` (`1,58 Mo`) | ⬜ |

> [!NOTE]
> **Quota Nano Banana (`HTTP 429 RESOURCE_EXHAUSTED`) :** atteint le `2026-12-26` à `18 h 45 CET` (`17:45Z`). Reset annoncé dans **~4 h 29** (soit vers **23 h 15 CET** le `2026-12-26`).  
> Les fichiers `*_no_front` déjà validés se trouvent dans le dossier d'artefacts de session :
> - Nikko `no_front` : `C:/Users/User/.gemini/antigravity/brain/01ed7dc3-7cbb-4137-a689-72d518ddd174/nikko_no_front_1798307078265.jpg`
> - Nara `no_front` : `C:/Users/User/.gemini/antigravity/brain/01ed7dc3-7cbb-4137-a689-72d518ddd174/nara_no_front_1798307122088.jpg`

---

## 2. Rappel des Paramètres Google Flow (Pour les 5 vidéos restantes)

- **Projet Flow :** `https://flow.google.com/project/0f4f5e11-6f64-48fd-81e8-6958ae6d17a0`
- **Réglages obligatoires avant génération :**
  - Mode : **`Vidéo` → `Images`** (`Début` = `tools/museum-source/japan_0X_*_master.jpg`)
  - Format : **`9:16` (Portrait)** · Modèle : **`Omni 1.2 Flash`** · Qualité : **`720p`** · Durée : **`8 s`** · Quantité : **`x1`** *(24 crédits)*
  - Caméra **strictement fixe** (`Static locked tripod camera`), zéro texte/calligraphie ajoutés.
- **Dépôt des vidéos brutes :** déposer les `.mp4` téléchargés dans `tools/museum-source/` (jamais directement dans `app/src/main/assets/`).

---

## 3. Plan de Reprise (Ce Soir, Dès Reset Quota)

> [!TIP]
> Pour éviter de re-taper le `429`, lancer les appels Nano Banana **séquentiellement** (1 tableau à la fois) plutôt qu'en parallèle.

* [ ] **Étape 1 — Peeling `back_only` de Nikko**
  * **Source :** `nikko_no_front_1798307078265.jpg`
  * **Consigne :** retirer uniquement le pont vermillon *Shinkyō* et ses piliers de support ; reconstituer la rivière émeraude, les rochers et la rive de pierre derrière.
* [ ] **Étape 2 — Peeling `back_only` de Nara**
  * **Source :** `nara_no_front_1798307122088.jpg`
  * **Consigne :** retirer uniquement les deux daims *shika* et leurs ombres ; révéler l'herbe moussue et les feuilles dorées de ginkgo.
* [ ] **Étape 3 — Peeling `no_front` puis `back_only` de Kyoto**
  * **Source :** [japan_03_kyoto_master.jpg](file:///d:/Work/Android/layered-jigsaw-android/tools/museum-source/japan_03_kyoto_master.jpg)
  * **`no_front` :** retirer le paravent doré à gauche + le plateau en bas à droite (tasse matcha, éventail, vase/camélia).
  * **`back_only` :** retirer la geisha + l'ombrelle *wagasa* + ombres portées ; garder tatamis, portes *shōji* et jardin zen.
* [ ] **Étape 4 — Peeling `no_front` puis `back_only` d'Osaka**
  * **Source :** [japan_05_osaka_master.jpg](file:///d:/Work/Android/layered-jigsaw-android/tools/museum-source/japan_05_osaka_master.jpg)
  * **`no_front` :** retirer la lanterne ronde en haut à gauche, la frange d'auvent rayée en haut à droite, et le rebord de comptoir avant avec barquette de takoyaki, baguettes et verre de thé glacé.
  * **`back_only` :** retirer le stand *yatai* en bois (chef, lanternes du stand, plaque, tabourets, voyageur de dos) ; reconstituer la ruelle pavée nocturne et les façades sous les guirlandes d'ampoules.
* [ ] **Étape 5 — Peeling `no_front` puis `back_only` de Kamakura**
  * **Source :** [japan_06_kamakura_master.jpg](file:///d:/Work/Android/layered-jigsaw-android/tools/museum-source/japan_06_kamakura_master.jpg)
  * **`no_front` :** retirer la branche fleurie en haut à droite + les hortensias bleus/mauves au premier plan en bas.
  * **`back_only` :** retirer le petit train vert/crème *Enoden* (et la barrière du passage à niveau si voulu) ; garder océan, voie ferrée, île d'Enoshima et nuages.
* [ ] **Étape 6 — Extraction des 3 couches WebP (JDK 25 + ffmpeg)**
  * **Commande de référence** (utiliser les seuils affinés de Tokyo pour éviter les trous sur les objets sombres) :
    ```powershell
    .\tools\layer-extractor\build-level-layers.ps1 `
      -Master "<master.jpg>" -NoFront "<no_front.jpg>" -BackOnly "<back_only.jpg>" `
      -OutDir "app\src\main\assets\puzzles\japan" -Prefix "<nom>" `
      -TargetWidth 768 -Threshold 13.0 -Feather 10.0 -MinRegionPx 220
    ```
  * **Contrôle obligatoire :** inspecter visuellement **chaque** `*_middle.webp`, `*_front.webp` et `*_preview_composite.png` avant de passer au suivant (vérifier absence de trous par coïncidence de couleur et absence de fantômes).
* [x] **Étape 7 — Compression & intégration des vidéos Flow**
  * Les 5 vidéos (`japan_02_nikko.mp4` → `japan_06_kamakura.mp4`, toutes `720×1280` 24 fps, `8,04 s`, H.264/AAC) sont compressées via `ffmpeg` (`crf 25`, `preset slow`, AAC `96k`, `+faststart`) dans `app/src/main/assets/videos/` (`8,44 Mo` au total pour les 6 vidéos du carnet !). Reste à les référencer dans `levels_catalog.json` en même temps que les WebP à l'étape 8.
* [ ] **Étape 8 — Catalogue, tests, commit & installation Pixel**
  * Brancher `japan_2_nikko`, `japan_3_kyoto`, `japan_4_nara`, `japan_5_osaka` (`isSecret: true`), `japan_6_kamakura` (`isSecret: true`) dans [levels_catalog.json](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/assets/levels_catalog.json).
  * Lancer `.\gradlew.bat ktlintCheck detekt lintDebug assembleDebug testDebugUnitTest`.
  * Commit propre + réinstallation sur le Pixel (`28131FDH3009XM`).

---

## 4. Notes & Points de Vigilance

- **Tokyo (`japan_01_tokyo.mp4`) :** à ~5,5 s, Flow a ajouté de faux traits calligraphiques sur les lanternes rouges initialement vierges en les faisant bouger (acceptable pour le POC, à surveiller sur les prochaines vidéos grâce à `keep all lanterns completely blank`).
- **Fallback Musée sans vidéo :** tant qu'un tableau n'a pas encore sa vidéo Flow, `MuseumViewModel` affiche `backLayerAsset` en fallback (envisager `masterPreviewAsset` si besoin d'afficher le tableau complet avant vidéo).
- **Audio musical (✅ remplacé) :** les 3 pistes stressantes `music_layer_*.mp3` ont été remplacées par 2 pistes Pixabay **100 % sans Content ID** (`music_menu_espresso_brown.ogg` pour Menu/Galerie et `music_japan_koto.ogg` pour le Carnet Japon, normalisées `-18 LUFS`). Voir [credits-audio.md](file:///d:/Work/Android/layered-jigsaw-android/doc/credits-audio.md).
