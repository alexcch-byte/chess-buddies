# Chess Buddies

A chess, checkers and Go teaching game for kids, for Android tablets and phones. It's written in Kotlin with Jetpack Compose.

**[Download the APK](https://alexcch-byte.github.io/chess-buddies/)** to install it on an Android or Fire tablet without the Play Store.

Sir Hops, a friendly knight, walks children through short interactive lessons and then coaches them through practice matches against five animal opponents. Pick **Chess**, **Checkers** or **Go** at the top of the home screen. Each game has its own lessons, practice matches, two-player mode and Play Nearby, and chess and Go have puzzles too.

## Features

- **28 lessons with 96 challenges:** 21 chess lessons and 7 checkers lessons, including chess strategy (see [Lessons](#lessons)).
- **Go lessons:** 11 lessons with 33 challenges teach how Go works, from placing a stone to capturing, atari, the ko rule, eyes and territory (see [Go lessons](#go-lessons)).
- **38 Go puzzles** in eight sets: capture the stone, save your own, make two eyes, kill the group (see [Go puzzles](#go-puzzles)).
- **Go practice matches** on a 5x5, 7x7 or 9x9 board: the two gentlest animals play Capture Go, the other three play a full game that is counted at the end (see [Go practice matches](#go-practice-matches)).
- **66 chess puzzles** in eleven sets, from "find the checkmate" to forks, pins, skewers and saving your own pieces (see [Chess puzzles](#chess-puzzles)).
- **Practice matches** against five computer opponents, from very gentle to quite strong (see [Opponents](#opponents)). Chess can also start from a **practice position**: eight set-up games such as winning with a Queen against a lone King, or playing on when you start a Rook ahead (see [Practice positions](#practice-positions)).
- **Play a Friend:** two players share one screen, with a **Flip board** button in chess and checkers. In Go the two players first pick the board (5x5, 7x7 or 9x9) and Capture Go or a full game, then take turns as Black and White (see [Go practice matches](#go-practice-matches)).
- **Play Nearby:** two tablets, one game, over home Wi-Fi or Bluetooth, for chess, checkers and Go (see [Play Nearby](#play-nearby-two-tablets)). The browser version has it too, paired with an invite link (see [in the browser](#play-nearby-in-the-browser)).
- **Coaching from Sir Hops:**
  - Explains in plain words why a move isn't allowed, for example "Knights move in an L shape" or "You have to jump when you can!".
  - Warns right after a risky move and offers to take it back.
  - Points out a checkmate in one move, an unprotected enemy piece, or an available double jump.
  - Warns when the opponent threatens checkmate.
  - Shares short tips during the game.
- **Helpers:**
  - Dots show where a piece can move.
  - Red danger rings mark your pieces that can be captured.
  - A **Hint** button shows a green arrow.
  - **Undo** takes back moves.
- **Stars and trophies:** each challenge earns 1 to 3 stars. Wins are counted per opponent and per game.
- **Full rules for both games** (see [Rules](#rules)).
- **Synthesized sounds:** made in code, so the app ships with no audio files.
- **Spoken lessons:** Sir Hops reads every lesson instruction, hint, mistake and bit of praise out loud, using the device's own text-to-speech voice (no recordings). The app asks for a British male voice and takes the nearest one the device has (the browser picks by voice name, since it can't tell who is a man). A 🔊 button next to his speech bubble says the line again. Turn it off in Settings.
- **Original artwork:** the chess pieces and checkers are vector shapes drawn in code.
- **Layout:** works in landscape and portrait.

## How to play

| Action | Chess | Checkers |
|--------|-------|----------|
| Move | Tap a piece, then tap a square. Or drag it. | Tap a checker, then tap a square. Or drag it. |
| See possible moves | Dots on empty squares, rings on captures | Dots on the next landing squares |
| Multi-jump | — | Tap each landing square in turn, or tap the last one straight away |
| Castle | Move the King two squares, or tap the King then the Rook | — |
| Promote / crown | A picker asks for Queen, Rook, Bishop or Knight | Automatic on the far row |

Buttons during a match:

- **Hint:** shows a suggested move as a green arrow.
- **Undo:** takes back your last move, plus the computer's reply.
- **New game:** starts again (after a confirmation).
- **Flip board:** turns the board around. This button appears in chess and checkers two-player mode only (a Go board looks the same from both sides).

After a risky move, the coach shows **Take it back** and **Keep my move**.

## Play Nearby (two tablets)

**Play Nearby** on the home screen lets two children play one game on two tablets. It works the way the Gus & Leo detective game pairs its two tablets: no accounts, no servers, nothing leaves the room.

1. Pick **Wi-Fi** (both tablets on the same network) or **Bluetooth** (tablets close together).
2. One child taps **Start a game** and picks White or Black (Red or Black in checkers, Black or White in Go). In Go the host also picks the board (5x5, 7x7 or 9x9) and the game: **Capture Go** (first to capture 3 stones) or a **Full game** that both players pass to end. The tablet shows a cheerful animal, like the 🦊, and **4 pictures**.
3. The other child taps **Join a game**, taps the matching game (Wi-Fi) or the other tablet's name (Bluetooth), then taps the **same 4 pictures**. That is the whole pairing.
4. The game starts. Each tablet shows its own player at the bottom. Moves appear on the other tablet straight away, and the usual rules, sounds and coach messages apply.
5. **Play again** asks the friend; if they say yes the colours swap. Leaving asks first and tells the friend.

How it works:

- **Wi-Fi:** the host shouts a small UDP broadcast beacon once a second (game, version, port, a random id; nothing about the pictures). The joining tablet lists the games it hears, then connects over TCP with newline-separated text messages. A grown-up can type the host's number (shown small on the host's screen) if a router blocks broadcasts.
- **Bluetooth:** the host listens on an RFCOMM service (secure and insecure at once, because Android's automatic pairing is too quick for a child to accept). The joiner lists paired and nearby tablets. On Android 11 and older, Bluetooth scanning needs the Location permission.
- **Picture code:** the code never goes over the air. The host sends a random number and the guest answers with a hash of that number plus the 4 pictures. Five wrong tries within a minute switch joining off for 30 seconds. The order the pictures are tapped in does not matter.
- **In the game:** each tablet keeps its own copy of the game and the two swap moves, numbered. A heartbeat every second notices a dropped tablet within 5 seconds; the board waits ("Waiting for your friend…") and the guest reconnects on its own. After a reconnect both tablets swap their full move lists and the one that is behind catches up (if the lists disagree, the host's wins). A move that arrives out of order makes the tablet ask for the whole list.
- The game is named in the beacon and in the handshake as text: `chess`, `checkers`, `go:7:full` or `go:5:capture:3` (board size, game, captures to win), so the joining tablet builds the same board and rules without being asked. A Go move is a point number, or `p` for a pass, and both tablets count a finished full game the same way (see [Go practice matches](#go-practice-matches)). The protocol version is 2, so an older copy of the app shows up as a game with a different version.
- There is no Undo, Hint or Flip board in a nearby game, and wins are not counted against the computer opponents.
- The browser version has Play Nearby too, but pairs differently (below), so a tablet running the app and a browser can't play each other.

### Play Nearby in the browser

A web page can't scan the Wi-Fi or use Bluetooth, so two browsers pair by swapping two short codes (a grown-up helps), then talk directly using a WebRTC data channel. No game data goes through a server.

1. One player opens **Play Nearby**, picks their colour and taps **Start a game**. The page shows an **invite** as a QR code and as a link.
2. The friend scans the QR code (with a phone's camera app, or **Scan the invite** in the page) or opens the link. It lands straight on joining and shows a **reply**, also as a QR code and as text.
3. The host taps **Scan their reply** (or pastes the reply text) and the game starts. With the camera buttons nobody has to type or paste anything.

- By default both devices must be on the same Wi-Fi and nothing is contacted. **My friend is far away** also asks Google's public STUN service for each device's internet address (the moves still go straight between the two devices); it can't get through every home router.
- The codes (`docs/play/js/nearby/signal.js`) are `CB2` + invite/reply + same-Wi-Fi/far-away + payload. The payload is the few facts a data-channel description really holds (ICE user name and password, the DTLS fingerprint, the addresses) packed as bytes, and the standard SDP text is rebuilt on the other side. That is about 150 letters, so an invite link is about 210 and the QR code is 49 modules wide, which a tablet camera can read. A description with anything the short form can't carry falls back to the longer `CB1` form (the whole SDP, deflated, about 650 letters), which is still understood. Codes can be pasted with other text around them.
- **QR codes:** `docs/play/js/ui/qr.js` is a QR generator written from the standard (byte mode, versions 1 to 40, all four error-correction levels). Its output was decoded with OpenCV for every version and level, and `web-tests/qr-scan.test.mjs` reads it back with jsQR too (rotated, noisy and small). The invite QR holds the link, so any phone camera app can open it.
- **Scanning in the page** (`docs/play/js/ui/qr-scan.js`) uses the device camera and the open-source [jsQR](https://github.com/cozmo/jsQR) 1.4.0 reader (Apache-2.0, vendored in `docs/play/js/vendor/`, loaded only when someone taps Scan; see its README for the checksum). The camera needs a secure page (https or localhost) and the user's permission, switches off when the scanner closes, and nothing is recorded or sent anywhere. The Scan buttons are hidden when the browser has no camera API.
- The game rules are the app's `NearbySession` ported to JavaScript (`docs/play/js/nearby/session.js`): same handshake, heartbeat, move numbering, catch-up and play-again swap. Two differences: there is no picture code (the invite is the secret), and a quiet connection just pauses the game and resumes by itself. If the connection closes for good (the friend's tab was closed, say), the game ends and you invite again; there is no automatic reconnect.
- Not checked on real devices yet: the connection has been tried between two tabs of one browser, and the scanning with a fake camera stream (a canvas showing the other tab's code), not across two devices on a real network or with a real tablet camera. A Fire tablet camera reading a code off another tablet's screen is the thing most worth trying.

## Lessons

Each lesson starts with a few intro pages from Sir Hops, then a set of challenges.

### Chess (21 lessons, 74 challenges)

| # | Lesson | What kids learn | Challenges |
|---|--------|-----------------|-----------:|
| 1 | The Rook | Straight lines; capturing | 4 |
| 2 | The Bishop | Diagonals; a bishop stays on its color | 4 |
| 3 | The Queen | Rook and bishop moves together | 3 |
| 4 | The King | One step at a time; a king can't step into danger | 3 |
| 5 | The Knight | The L-shaped jump | 4 |
| 6 | The Pawn | Forward moves, the first double step, diagonal captures | 4 |
| 7 | Capturing | Piece values; unprotected pieces | 5 |
| 8 | Pawn Promotion | Reaching the last row | 4 |
| 9 | Check! | Giving check; escaping by moving, blocking or capturing | 6 |
| 10 | Checkmate | Back-rank, queen, two-rook and smothered mates, Scholar's Mate | 6 |
| 11 | Castling | Kingside, queenside, and no castling through check | 3 |
| 12 | En Passant | The special pawn capture | 2 |
| 13 | Stalemate | Finding mate without stalemating | 2 |
| 14 | Forks | Knight, pawn, royal and queen forks | 4 |
| 15 | Control the Center | Fight for d4, e4, d5 and e5; Knights belong near the middle | 4 |
| 16 | Develop Your Pieces | Bring Knights and Bishops out early; Queen and pawns can wait | 3 |
| 17 | Keep Your King Safe | Castle early, on either side | 3 |
| 18 | Look Before You Move | Spot hanging pieces; move, protect or capture the attacker | 3 |
| 19 | Smart Trades | Swap pieces when you're ahead | 2 |
| 20 | Rooks Love Open Files | Open files, the seventh row, waking up a sleepy Rook | 3 |
| 21 | Endgame Plans | Walk the King to the center; push the passed pawn | 2 |

### Checkers (7 lessons, 22 challenges)

| # | Lesson | What kids learn | Challenges |
|---|--------|-----------------|-----------:|
| 1 | How Checkers Move | Diagonal steps forward on dark squares | 3 |
| 2 | Jumping | Capturing by jumping; choosing a safe jump | 3 |
| 3 | Double Jumps | Double and triple jumps; picking the biggest jump | 4 |
| 4 | Crown a King | Getting crowned; kings move and jump backward | 4 |
| 5 | You Must Jump! | The forced-jump rule; two-for-one traps | 3 |
| 6 | Stay Safe | Edges and neighbors protect your checkers | 2 |
| 7 | Winning the Game | Capturing the last checkers, or trapping them | 3 |

### Challenge types

- **Collect the stars.** Move to every star. Only your pieces move.
- **Capture them all.** Some challenges forbid landing where an enemy piece could capture you.
- **One-move puzzles.**
  - Chess: checkmate, give check, escape check, best capture, castle, en passant, fork, and strategy puzzles (**find the best move**, where several sensible moves can be right).
  - Checkers: jump a set number of checkers, find a safe move, win.
- **Set a trap.** This is a two-step checkers puzzle. First you offer a checker, then Black is forced to jump, and then you jump two of Black's checkers.

After a wrong answer, the board shows what goes wrong (for example, the opponent capturing your piece) and then resets so the child can try again.

### Stars

| Challenge | ⭐⭐⭐ | ⭐⭐ | ⭐ |
|-----------|-------|-----|----|
| Multi-move (stars, captures, crowning) | Done in the fewest moves possible | Up to 2 moves more | More than that |
| One-move puzzle | Solved on the first try | Second try | Later tries |

Using a hint caps the result at 2 stars. The best possible move count is worked out automatically for each challenge and shown as **Best**. Stars are saved on the device, and the best result per challenge is kept.

## Go lessons

Pick **Go** at the top of the home screen. Go is played on a grid, and the stones go on the crossings. The lessons use small boards (5x5, 7x7 and 9x9), so a child can see the whole idea at once, and they always play Black. Every board is drawn in code, and the rules (liberties, captures, the no-suicide rule and ko) are checked by a small rules engine.

| Unit | Lesson | What kids learn | Challenges |
|------|--------|-----------------|-----------:|
| Meet the Board | Stones and Points | Stones go on the crossings; star points | 3 |
| | Liberties | Tap every liberty: middle, edge, corner, groups, enemy stones | 5 |
| Capturing | Capturing Stones | Fill the last liberty | 4 |
| | Atari! | One liberty left; put a stone in atari | 3 |
| | Capturing Groups | A group lives and dies together; two groups with one last liberty | 3 |
| | Run Away! | Extend, or capture the attacker, to save a stone | 3 |
| The Rules | No Suicide! | Try the forbidden move; the capture exception | 3 |
| | The Ko Rule | Start a ko; try to retake at once | 2 |
| Winning the Game | Two Eyes Live | Make two eyes; take the key point to stop them | 3 |
| | Territory | Count Black's and White's territory | 2 |
| | Spot the Atari | Find every stone in atari, of either colour | 2 |

Challenges are tapped one point at a time: place stones on the stars, tap the points the rules call for (liberties, territory, stones in atari), or make one move. A move the rules forbid is explained and doesn't cost a star, and in two lessons (No Suicide and Ko) trying the forbidden move *is* the challenge. A wrong move is shown, and then White captures any stone it can before the board starts over. Go puzzles, practice matches and Play Nearby are below.

## Go puzzles

The **Go Puzzles** card on the home screen (Go only) opens 38 puzzles in eight sets. They use the lesson screens, so Sir Hops reads the question out loud, a wrong answer is shown and the board resets, and each puzzle earns up to 3 stars (counted apart from the lesson stars). You play Black and it's your move.

| Unit | Sets (puzzles) |
|------|----------------|
| Capturing | Capture in One (6), Atari! (5), Double Trouble (4) |
| Defending | Save Your Stones (5), Stay Connected (4) |
| Traps and Eyes | Nets (5), Make Two Eyes (5), Kill the Group (4) |

The puzzles are drawn as pictures in `docs/play/js/lessons/go-puzzles.js`. `web-tests/go-check.mjs "<picture>"` shows what each move does, `web-tests/go-puzzles.test.mjs` checks every answer with the rules engine, and the Kotlin copy (`go/GoPuzzleCatalog.kt`) is generated from that file and compared by a test.

## Go practice matches

Pick **Go** on the home screen, then a **practice match**, an opponent, a board size (5x5, 7x7 or 9x9) and a colour. Each animal plays the kind of game that suits it:

| Opponent | Game | How it plays |
|----------|------|--------------|
| 🐰 Bubbles | **Capture Go**: first to capture 1 stone | Almost random; takes a stone now and then |
| 🐱 Kiki | **Capture Go**: first to capture 3 stones | Takes stones, sometimes saves her own, otherwise careful |
| 🦊 Felix | **Full game** | Takes stones, saves his own, makes ataris, plays near the action |
| 🦉 Professor Owl | **Full game** | Tries each sensible move by playing a few hundred quick random games |
| 🐉 Drake | **Full game** | The same, with thousands of quick games per move |

In a **full game** both players can pass; two passes in a row end it, and so does a very long game (3 moves per point). The game is counted with **area scoring** (stones plus the points only your colour touches). White gets **komi** for going second (0.5 on 5x5, 4.5 on 7x7, 5.5 on 9x9). Stones that are clearly dead are found by playing 200 random games from the final position, are taken off, and are drawn faded; small squares mark who owns each point. The same game always gets the same count, so two tablets playing each other agree.

- Sir Hops warns when a stone is in atari, cheers captures and, in a game against a computer opponent, offers to take back a move that left a stone in atari.
- **Hint** (a green marker), **Undo**, **Pass** (full game only) and **New game** are on the board. A win is saved per opponent, like the chess and checkers wins.
- **Play a Friend** (two players, one screen) plays the same game with Black and White taking turns, no animal and no Hint. Undo takes back one move at a time, the coach talks about the colours ("White's turn!", "Careful, Black! Your stones on a1 are in atari") and the result names the winner by colour. No wins are saved. The words live in `go/GoFriend.kt` and `controllers/match-go.js`, and the tests check they match.
- `GoFast` (`go/GoFast.kt`, `go/go-fast.js`) is a quick mutable board for the playouts; `GoPosition` is the reference rules engine, and the tests replay move lists and random numbers between the Kotlin and JavaScript versions to prove both play and count the same.

## Chess puzzles

The **Chess Puzzles** card on the home screen (chess only) opens 66 puzzles in eleven sets. In every puzzle you are White and it's your move. They use the same screens as the lessons, so Sir Hops reads the question out loud, a wrong answer shows what goes wrong and resets the board, and each puzzle earns up to 3 stars. Puzzle stars are counted apart from the lesson stars.

| Unit | Set | Puzzles | What it teaches |
|------|-----|--------:|-----------------|
| Checkmate in One | Mate in One: Warm-Up | 6 | Queen, Rook, back-rank, ladder, Scholar's and smothered mates |
| | Mate in One: Teamwork | 6 | Two pieces working together: guarding the checking piece and covering escape squares |
| Checkmate in Two | Mate in Two: First Steps | 6 | Checks that force one reply, a Queen sacrifice, the ladder |
| | Mate in Two: Quiet Moves | 6 | A quiet move that makes a mate nobody can stop |
| Win Material | Free Pieces | 6 | Take the piece nothing protects |
| | Forks | 6 | Knight, Bishop and Queen forks |
| | Pins | 6 | Freeze an enemy piece to the King or Queen, then win it |
| | Skewers | 6 | Check the King, then take the piece behind it |
| | Discovered Attacks | 6 | Move one piece to unleash another with check |
| Defend! | Save Your Piece | 6 | Move, protect or capture the attacker |
| | Stop the Checkmate | 6 | Make room for the King, block, guard or capture the attacker |

A checkmate in two has two steps: the first move has to force checkmate, Black answers (always its toughest defence), and then the child gives checkmate. Every answer in the catalog was worked out by a search and is checked again by the tests, in Kotlin and in JavaScript. A mate in two accepts every first move that forces checkmate, and the other puzzles accept every move that ties for the best score in a search of material. A search can't see everything, so a move that wins by a long plan may still be marked wrong.

## Practice positions

On the **Practice Match** screen, chess has a **What do you want to play?** section. Besides the usual game, you can start from a set-up position and play it out against any of the five animals. You always play White and move first, and winning one marks it with a ✅.

| Group | Position | Practises |
|-------|----------|-----------|
| Checkmate practice | Queen Checkmate, Rook Checkmate, Two Rooks | The three basic checkmates against a lone King (and avoiding stalemate) |
| Playing with extra pieces | Up a Queen, Up a Rook, Up a Knight | Using a lead: develop, castle and trade pieces |
| Opening practice | Italian Game, Queen's Pawn | Taking part in a classic opening |

## Opponents

| Opponent | Style | Chess search | Checkers search |
|----------|-------|--------------|-----------------|
| 🐰 Bubbles the Bunny | Hops around and makes lots of mistakes | 70% random moves | 60% random moves |
| 🐱 Kiki the Kitten | Grabs pieces but forgets to look out | 1 move ahead, with mistakes | 2 moves ahead, with mistakes |
| 🦊 Felix the Fox | Spots captures and simple tricks | 2 moves ahead | 4 moves ahead |
| 🦉 Professor Owl | Thinks ahead; a real test | 3 moves ahead | 6 moves ahead |
| 🐉 Drake the Dragon | The forest champion | Up to 6 moves, 2.5 seconds | Up to 14 moves, 2.2 seconds |

"Moves ahead" counts each side's turn separately. Searches also follow every capture to the end, so the bots don't leave pieces hanging just past their horizon. The weaker bots add random noise to their choices so they make kid-sized mistakes. Each bot waits at least about 0.7 seconds before moving, so children can see the reply happen.

## Rules

**Chess** uses the full rules: castling, en passant, promotion, check, checkmate and stalemate. A game is also a draw by insufficient material, the 50-move rule, or threefold repetition.

**Checkers** uses American / English draughts rules on an 8 × 8 board:

- Red moves first.
- Jumps are compulsory, and a multi-jump must be finished.
- A man that reaches the far row is crowned, and that ends its turn.
- Kings move and jump one square in any direction.
- You win when the opponent has no checkers or no legal moves.
- A game is a draw after 40 moves each with no jump and no man moving, or after threefold repetition.

## Settings

| Setting | What it does |
|---------|--------------|
| Sounds | Clicks, dings and short tunes |
| Read lessons aloud | Sir Hops says each lesson instruction out loud (the 🔊 button still works when this is off) |
| Show possible moves | Move dots on the board |
| Coach tips | Risky-move warnings, hints about chances, and tips |
| Danger alerts | Red rings on your pieces that can be captured (matches against the computer) |
| Board letters and numbers | a–h and 1–8 around the board |
| Board colors | Meadow, Ocean, Candy or Wood |
| Reset progress | Clears all stars and wins (asks first) |

## Requirements

- Android 7.0 (API 24) or newer.
- Tested on an Amazon Fire HD 8 (Android 11) in landscape. Portrait layouts are supported too.
- Play Nearby asks for network and Bluetooth permissions (`INTERNET` for local Wi-Fi sockets, Wi-Fi state, multicast, and the Bluetooth permissions; Location on Android 11 and older for Bluetooth scanning). It only talks to the other tablet on the local network or over Bluetooth, and never to an internet server.
- Building needs Android Studio, or JDK 17+ with the Android SDK. The project uses Android Gradle Plugin 9.0.1, Kotlin 2.3.20 and Gradle 9.1.0.

## Building

Open the project in Android Studio, or build from the command line:

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Installing on a Fire tablet

1. On the tablet, open **Settings → Device Options → About Fire Tablet** and tap **Serial Number** seven times to turn on Developer Options.
2. In **Settings → Device Options → Developer Options**, turn on **Enable ADB**.
3. Connect the tablet over USB and accept the debugging prompt.
4. Install the APK:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Tests

```bash
./gradlew :app:testDebugUnitTest
```

The unit tests check:

- **Chess move generator:** compared against standard perft counts for the start position, Kiwipete and three other well-known test positions.
- **Checkers move generator:** compared against the published counts from the opening position, up to depth 6.
- **Lessons:** every challenge in both games starts from a legal position and can be solved. Every puzzle has at least one wrong answer, unless only one move is legal.
- **Go:** the rules of liberties, captures, suicide, ko, territory and eyes, and that every Go lesson and puzzle starts from a legal picture, has the answers the rules say, and isn't solved by most moves.
- **Go matches:** Capture Go and full-game outcomes, passing, area scoring with komi, dead-stone guessing, every bot plays only legal moves and the strong ones take a stone in atari, and that the Kotlin and JavaScript versions agree move for move (random numbers and all). Two Go games stay in step over a real connection, through the same glue the match screen uses.
- **Chess puzzles and practice positions:** every puzzle's answers are worked out again by a search of material (a checkmate in two must force mate against every reply), and the practice positions are legal with White to move.
- **Chess bots:** every bot plays only legal moves, the stronger bots find mate-in-one and grab a hanging queen, and the search wins a king-and-queen endgame.
- **Checkers bots:** every bot plays only legal moves, the search finds the double jump, and it beats a random player.
- **Coach helpers:** hanging pieces, mate threats, and explanations of illegal moves.
- **Play Nearby:** two sessions talking over real sockets on the test computer: joining, wrong and locked-out picture codes, version mismatch, a full game, dropouts and reconnecting, catching up after a lost move, playing again and leaving. The beacon, the picture-code proof and the catch-up rule have their own tests. Bluetooth and the screens need real tablets and are not covered.

## Adding puzzles

Puzzles live in `lessons/PuzzleCatalog.kt` (and `docs/play/js/lessons/puzzles.js` for the web). Each is a position with White to move, the words, and the answers. To find the answers for a new position, run `node web-tests/puzzle-check.mjs "<fen>"`. It lists every checkmate in one, every first move that forces a checkmate in two, and the moves a search rates best. Copy those into both catalogs, then run `./gradlew :app:testDebugUnitTest` and `node --test web-tests/puzzles.test.mjs`. The tests fail if the answers don't match. Practice positions are in `lessons/PracticePositions.kt` and `docs/play/js/lessons/positions.js`.

## Adding lessons

- **Go** lessons live in `docs/play/js/lessons/go-lessons.js`. Draw each board as a picture (`X` Black, `O` White, `.` empty, `k` the point ko forbids), name the points like `c3`, and run `node --test web-tests/go-lessons.test.mjs`: it checks the answers with the rules engine. The Android copy (`go/GoLessonCatalog.kt`) has to say the same, and a test compares the two.

- **Chess** challenges live in `lessons/LessonCatalog.kt`. Each challenge is a FEN position, an instruction and a `Goal`. It can also have an opening move for the opponent (`setupMove`) and a custom message for wrong answers. Strategy puzzles use `Goal.PlayMove`, which lists every accepted move in UCI form (for example `moves("e2e4", "d2d4")`).
- **Checkers** challenges live in `checkers/CheckersLessons.kt`. Positions are built with `setup(red = "c3 e3", black = "d4")`, and every square must be a dark square.

Run the tests after adding a challenge. They catch impossible or illegal setups, and the star targets are worked out automatically.

The web version has its own copy of the lessons in `docs/play/js/lessons/`. When you add or change a lesson, change both, so the app and the web page stay the same.

## Web version

Chess Buddies also runs in a browser: <https://alexcch-byte.github.io/chess-buddies/play/>. It is plain HTML, CSS and JavaScript modules in `docs/play/`, with no build step, and it is a faithful port of the app's rules, bots, coach and lessons. Progress is saved in the browser's local storage and nothing is uploaded.

```bash
python -m http.server 8765 --directory docs   # then open http://localhost:8765/play/
node --test web-tests/*.test.mjs
```

The Node tests port the app's tests (move-generation counts, bot behaviour, and that every lesson is solvable), so the two versions are held to the same standard. `nearby.test.mjs` runs the web Play Nearby session over in-memory links (a port of the app's session tests), checks the invite codes, and plays whole chess, checkers and Go games through the real controllers on both sides. The WebRTC connection itself needs a real browser and isn't covered there.

## Project layout

```
app/src/main/java/com/example/chess/
  engine/         Chess rules, notation, evaluation, alpha-beta AI, coach helpers
  checkers/       Checkers rules, AI, coach helpers, checkers lessons
  go/             Go rules, lessons, puzzles, game records and scoring (GoGame), the quick playout board (GoFast), the opponents (GoBots)
  lessons/        Chess lesson model, goals, solver and catalog; the puzzle ladder; practice positions
  data/           Saved progress and settings, game selection
  audio/          Synthesized sound effects and the text-to-speech narrator
  net/            Play Nearby: Wi-Fi beacon, Bluetooth, picture code, the two-tablet session
  ui/board/       Chess and checkers boards, shared drawing, piece and checker artwork
  ui/screens/     Home, lesson map, lessons, practice setup, matches, settings
  ui/components/  Buttons, the coach bubble, stars, confetti and dialogs
app/src/test/     Unit tests for both engines, the bots and every lesson
```
