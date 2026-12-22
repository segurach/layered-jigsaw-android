# Bible d’Univers — Layered Jigsaw (*Carnet de Voyage*)

**Statut :** Direction actée — Prototype en cours d’affinage  
**Dernière mise à jour :** 2026-12-22

---

## 1. Identité Artistique

- **Style socle (Collection 1) :** **Aquarelle & Gouache** (*Carnet de Voyageur* — textures papier chaud, lumière douce, contours lisibles, aucune esthétique générique/photo stock).
- **Évolutivité :** le moteur est agnostique au style graphique ; d’autres collections thématiques (ex. *Estampe*, *Ligne claire*, *Clair-obscur*) pourront être publiées plus tard en parallèle ou en suites.
- **Thèmes visuels :**
  - **Clair :** *Papier Crème* (`#F9F7F2`)
  - **Sombre :** *Atelier de Nuit* (`#171512`) — support natif Android 16/17 sans inversion forcée des œuvres.

---

## 2. Structure de Progression (Piste A + Piste B combinées)

- **Carrousel principal (Piste B) :** chaque **carnet** représente un personnage, un voyage ou une époque distincte.
- **À l’intérieur d’un carnet (Piste A) :** un itinéraire narratif cohérent du départ à l’apothéose, ponctué de pages de souvenir animées (*Mode Musée*).
- **Format standard : 6 tableaux par carnet**
  - **Tableaux 1 à 4 — Itinéraire principal** : débloqués séquentiellement à partir de **1★ (Bronze)**.
  - **Tableau 5 — Tableau Caché** : débloqué en obtenant **≥ 2★ (Argent)** sur les tableaux 1 à 4.
  - **Tableau 6 — Souvenir d’Or** : débloqué en obtenant **3★ (Or)** sur les tableaux 1 à 5.

---

## 3. Pipeline de Production Validé

1. **Image Maître (`2:3`, 3 profondeurs franches)** : générée via **Nano Banana** (`tools/museum-source/`, ignoré par Git).
2. **Épluchage IA** : `master` → `no_front` → `back_only` par édition guidée.
3. **Extraction alpha propre (JDK 25)** : `tools/layer-extractor/build-level-layers.ps1` (`ExtractLayers.java` + `ffmpeg` → 3 WebP `768 px`, ~550 Ko / niveau + `themeColorHex` auto).
4. **Cinématique Mode Musée** : générée depuis l’image maître via **Google Flow** (4–5 s, caméra fixe, style aquarelle préservé, audio natif), compressée par `ffmpeg` en H.264 `720×1280` + AAC `96 kbps` (~1 Mo / niveau).

---

## 4. Pistes pour le 1er Carnet (*Le Voyageur du Train* — Automne Européen)

1. **Quai au crépuscule** *(POC validé ✅)* — départ sur le quai, train à vapeur vert/laiton, banc avec carnet et boussole.
2. **Compartiment de nuit** *(à définir)* — lampe de table, tasse de thé, vitre embuée sur la campagne nocturne.
3. **Port de pêche à l’aube** *(à définir)* — barques, brume dorée, mouettes et cordages au premier plan.
4. **Ruelles de la vieille ville** *(à définir)* — terrasse de café, façade en pierre chaude, vélo et linge suspendu.
5. **Tableau Caché (2★)** *(à définir)* — moment suspendu (ex. salon de thé / bibliothèque de gare secrète).
6. **Souvenir d’Or (3★)** *(à définir)* — panorama final au lever du soleil, boucle bouclée.
