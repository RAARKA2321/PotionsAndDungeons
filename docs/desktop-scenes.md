# Desktop scene transitions

The dark threshold, potion book, alchemy cellar, and star settings share `MenuSceneJourney`. The same camera position and feathered edges run forwards and backwards. The incoming scene stays full-width, and the feather disappears once either scene is settled so text and controls remain sharp.

For new cinematic destinations from the desktop home screen:

1. Add a `MenuScene` entry with its camera direction and travel duration.
2. Route the menu action to that entry and provide the destination's settled artwork and content. Do not replace the home screen with an early return, add a second camera, or independently cut between full-screen backdrops.
3. Use the host's dismiss callback. If an animation should begin only after arrival, use the supplied camera state as the potion book does.
4. Verify both directions, Escape before arrival, and the returning home controls. Keep Android on its existing paths unless a mobile redesign is requested.

For a new transition between two other cinematic locations, reuse the host with the current location as its outgoing content rather than adding an abrupt screen cut.

The `PREPARATION` route goes through the door to the one-table local setup. More detailed rules and the existing deck editor stay in a modal over the table. The table fades into the existing match entrance when the player starts a match.

Unlike the vertical routes, preparation approaches straight through the doorway. Its progress is divided into opening/approach, passage through the jamb, and the stationary table reveal. Keep the table invisible until the forward passage is complete.

The doorway lamp lights the threshold and floor before the camera moves. A warm wash covers the entire frame before the forward move. The camera passes through the lit volume, and the wash falls away to reveal the table only after it has cleared the jamb.

The `CARTOGRAPHY` route uses the same reversible camera. The desktop archive displays thumbnails and opens an editor on the same workbench. Import, export and board validation remain shared with the classic layout editor.
