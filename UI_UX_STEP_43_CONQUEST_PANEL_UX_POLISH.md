# UI/UX Step 43 — Conquest Panel UX Polish

Applied update:
- Added smooth AnimatedVisibility collapse/expand transitions for the Free Polygon Conquest panel.
- Replaced text Hide/Open controls with compact arrow controls.
- Kept rememberSaveable panel state, so collapse state is preserved across recompositions/configuration refreshes.
- Panel remains compact while map is used for territory capture.

Changed file:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
