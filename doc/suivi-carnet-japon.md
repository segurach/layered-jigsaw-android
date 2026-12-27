# Suivi de Production — Carnet 1 : Voyage au Japon

**Dernière mise à jour :** 2026-12-27 (07 h 56 CET)  
**Statut :** ✅ **100 % COMPLET** — Les 6 tableaux (18 couches WebP + 6 vidéos Google Flow `9:16` / `8 s` + 18 textes narratifs Bronze/Argent/Or) sont validés et branchés dans [levels_catalog.json](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/assets/levels_catalog.json) !  
**Référence artistique :** [carnet-voyage-japon.md](file:///d:/Work/Android/layered-jigsaw-android/doc/specs/carnet-voyage-japon.md) · [bible-univers-carnet-de-voyage.md](file:///d:/Work/Android/layered-jigsaw-android/doc/specs/bible-univers-carnet-de-voyage.md)

---

## 1. État Final des 6 Tableaux

| # | Lieu | Master (`tools/museum-source/`) | `no_front` | `back_only` | WebP extraits (`assets/puzzles/japan/`) | Vidéo Flow (`9:16`, `8 s`) | Catalogue & App |
| :-: | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| 1 | **Tokyo** (*Asakusa & Skytree*) | ✅ `japan_01_tokyo_master.jpg` | ✅ | ✅ | ✅ `374,5 Ko` (`MAE 2,44`) | ✅ `japan_01_tokyo.mp4` (`1,21 Mo`) | ✅ Intégré |
| 2 | **Nikko** (*Le Pont Sacré*) | ✅ `japan_02_nikko_master.jpg` | ✅ | ✅ | ✅ `508,8 Ko` (`MAE 2,17`) | ✅ `japan_02_nikko.mp4` (`1,50 Mo`) | ✅ Intégré |
| 3 | **Kyoto** (*Musée de la Geisha*) | ✅ `japan_03_kyoto_master.jpg` | ✅ | ✅ | ✅ `417,8 Ko` (`MAE 2,20`) | ✅ `japan_03_kyoto.mp4` (`1,19 Mo`) | ✅ Intégré |
| 4 | **Nara** (*Matin doré avec les daims*) | ✅ `japan_04_nara_master.jpg` | ✅ | ✅ | ✅ `498,4 Ko` (`MAE 2,59`) | ✅ `japan_04_nara.mp4` (`1,78 Mo`) | ✅ Intégré |
| 5 | **Osaka** (*Soirée Street Food*, 2★ 1–4) | ✅ `japan_05_osaka_master.jpg` | ✅ | ✅ | ✅ `551,6 Ko` (`MAE 1,83`) | ✅ `japan_05_osaka.mp4` (`1,37 Mo`) | ✅ Intégré |
| 6 | **Kamakura** (*Le Petit Train de la Mer*, 3★ 1–5) | ✅ `japan_06_kamakura_master.jpg` | ✅ | ✅ | ✅ `465,3 Ko` (`MAE 3,46`) | ✅ `japan_06_kamakura.mp4` (`1,58 Mo`) | ✅ Intégré |

**Poids total Carnet 1 :** `2,82 Mo` (18 couches WebP `768×1152`) + `8,44 Mo` (6 vidéos `720×1280` 24 fps `8 s` H.264/AAC) = **`11,26 Mo` pour l'univers complet !**

---

## 2. Checklist Complète — ✅ Toutes Étapes Validées

* [x] **Étape 1 — Peeling `back_only` de Nikko** (`MAE 2,17 / 255`)
* [x] **Étape 2 — Peeling `back_only` de Nara** (`MAE 2,59 / 255`)
* [x] **Étape 3 — Peeling `no_front` + `back_only` de Kyoto** (`MAE 2,20 / 255`)
* [x] **Étape 4 — Peeling `no_front` + `back_only` d'Osaka** (`MAE 1,83 / 255`)
* [x] **Étape 5 — Peeling `no_front` + `back_only` de Kamakura** (`MAE 3,46 / 255`)
* [x] **Étape 6 — Extraction JDK 25 + inspection visuelle 100 % des `middle.webp` & `front.webp`**
* [x] **Étape 7 — Compression & intégration des 6 vidéos Flow (`crf 25`, AAC `96k`, `+faststart`)**
* [x] **Étape 8 — Intégration dans `levels_catalog.json` (récits Bronze/Argent/Or), validation complète, commit & installation Pixel**

---

## 3. Notes & Crédits

- **Audio musical :** 100 % Pixabay sans Content ID (`music_menu_espresso_brown.ogg` & `music_japan_koto.ogg`, normalisées `-18 LUFS`, ducking à `0.20` en Mode Musée). Voir [credits-audio.md](file:///d:/Work/Android/layered-jigsaw-android/doc/credits-audio.md).
- **Récits personnels :** chaque tableau embarque 3 textes distincts (`I · II · III`) modifiables à tout moment dans [levels_catalog.json](file:///d:/Work/Android/layered-jigsaw-android/app/src/main/assets/levels_catalog.json).
