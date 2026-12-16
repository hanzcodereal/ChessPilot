# ChessPilot

An Android overlay that watches a chess game on screen, reads the board and shows the best move from Stockfish.

Developer: Hanz Dev Official
Telegram: https://t.me/hanzdevoffc
Support: https://saweria.co/hanzreally

## Using it

1. Tap Overlay permission and switch on display over other apps
2. Tap Start and accept the screen capture prompt
3. Open the chess game so the whole board is visible, a small panel floats at the bottom
4. With the pieces in the start position, tap Learn once per piece set
5. Play, the board is found automatically and the best move updates by itself

Flip swaps the side at the bottom, Turn swaps whose move it is, Save writes what the app sees to Pictures/ChessPilot.

## Stockfish strength

Stockfish plays at full strength by default. The Elo button on the floating panel and the slider on the main screen change the same setting, from about 600 to 3190 Elo. The choice is remembered across launches.

## Protected screens

Screens that set FLAG_SECURE come back black to normal capture. On a rooted phone ChessPilot reads them through root. Without root they stay black and you can type the position into the app.

## Updates

The Check for updates row on the main screen looks at the latest GitHub release of this repository.

## Build

Run the Build ChessPilot Release workflow by hand from the Actions tab. It builds a signed release APK named ChessPilot-1.0.0-universal-release.apk and publishes it as release v1.0.0.
