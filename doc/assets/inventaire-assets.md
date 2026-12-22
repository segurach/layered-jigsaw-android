# Inventaire & Audit des Assets — Layered Jigsaw

Source d'origine : dépôt Godot `d:\Work\Android\layered-Jigsaw`.
Objectif : ne migrer que les assets utiles, optimisés et calibrés pour un AAB Android léger et rapide.

---

## 1. Assets de Puzzles (Niveaux)

| Niveau | Couche | Fichier source (Godot) | Poids actuel | Action recommandée |
| :--- | :--- | :--- | ---: | :--- |
| **Niveau 1 — Ma passion** (*L'Artiste*) | L1 (Back) | `Assets/UI/Puzzles/layer_01_1.png` | 629 Ko | Convertir en WebP (qualité 90) |
| | L2 (Middle) | `Assets/UI/Puzzles/layer_01_2.png` | 382 Ko | Convertir en WebP lossless/alpha |
| | L3 (Front) | `Assets/UI/Puzzles/layer_01_3.png` | 304 Ko | Convertir en WebP lossless/alpha |
| | Portrait | `Assets/Videos/thumb01.jpg` | 146 Ko | Conserver / WebP |
| **Niveau 2 — Souvenir de Plage** (*L'Artiste*) | L1 (Back) | `Assets/UI/Puzzles/layer_02_1.jpg` | 191 Ko | Conserver / WebP |
| | L2 (Middle) | `Assets/UI/Puzzles/layer_02_2.png` | 553 Ko | Convertir en WebP alpha |
| | L3 (Front) | `Assets/UI/Puzzles/layer_02_3.png` | 257 Ko | Convertir en WebP alpha |
| **Niveaux 3 à 7** | — | Clones de Niveau 2 dans Godot | — | À remplacer par de vrais visuels (ou garder en placeholder JSON pour tester la progression) |
| **Tests** (`Assets/UI/Puzzles/test/*`) | — | 12 fichiers (~31 Mo) | ~31 Mo | **Ne PAS migrer** (reliquats de tests) |

---

## 2. Vidéos (Mode Musée)

> [!IMPORTANT]
> Sur Android natif (Media3 / ExoPlayer), on abandonne les `.ogv` (Theora, lourds et décodés CPU) au profit des `.mp4` (H.264/HEVC, décodage matériel natif).

| Niveau | Fichier source | Poids actuel | Action recommandée |
| :--- | :--- | ---: | :--- |
| Niveau 1 | `img/video/perso01level01.mp4` | 2,3 Mo | Migrer dans `res/raw/` ou `assets/videos/` (optimiser bitrate H.264 720p si besoin) |
| Niveau 2 | `img/video/perso01level02.mp4` | 12,0 Mo | **Réencoder en H.264 720p (~2–3 Mo)** avant intégration pour garder l'AAB léger |
| Fichiers `.ogv` | `Assets/Videos/*.ogv` (~8,5 Mo) | 8,5 Mo | **Ne PAS migrer** |

---

## 3. Audio (Musique & SFX)

| Rôle | Fichier source (`Assets/Audio/`) | Action |
| :--- | :--- | :--- |
| Musique L1 (Base) | `ambient-pads-loop-01-427398.mp3` | Migrer (OGG/MP3 léger) |
| Musique L2 (Nature) | `nature-waterfall-and-bird-sound-435108.mp3` | Migrer |
| Musique L3 (Piano/Ambiance) | `pianos-by-jtwayne-7-174717.mp3` | Migrer |
| SFX Grab / Drop / Snap | `happy-pop-1-185286.mp3`, `happy-pop-2-185287.mp3`, `happy-pop-3-185288.mp3` | Migrer vers `res/raw/` (`SoundPool`) |
| SFX Cloche Zen / UI / Victoire | `ping-43757.mp3`, `pure-meditation-tone-450975.mp3`, `playing-the-piano-sound-effect-359265.mp3` | Migrer vers `res/raw/` |

---

## 4. Icônes & UI — ALERTE POIDS

> [!WARNING]
> Les icônes PNG actuelles pèsent entre **190 Ko et 2,7 Mo chacune** (plus de 10 Mo pour 8 icônes de 54px !) et les 6 fichiers `Gemini_Generated_Image_*.png` pèsent **33 Mo** au total.

- **Ne PAS copier les PNG bruts** dans `res/drawable/`.
- Remplacer les icônes HUD (`aim`, `close`, `ghost`, `lock`, `menu`, `play`, `retry`, `zoom`) par des **VectorDrawable XML (`ImageVector` / Material Symbols ou SVG nettoyés en `currentColor`)** → poids total < 15 Ko, netteté parfaite sur tous les DPI.
- Conserver `Assets/UI/logo.png` (redimensionner pour icônes adaptatives Android `mdpi`→`xxxhdpi` + splash icon) et `Assets/UI/star.webp`.
- **Exclure** tout le dossier `img/` (sauf les 2 `.mp4` sources) et `apk/`.
