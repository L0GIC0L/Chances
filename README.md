# Chances

A Material You (Material 3 Expressive-style) Android app for leaving things to luck, built for the
Pixel Fold: outer screen, inner screen and tabletop posture.

**Download:** grab `chances-(version).apk` from the [latest release](../../releases/latest).

| | | |
|---|---|---|
| ![Gallery](docs/phone-gallery.webp) | ![Coin mid-toss](docs/phone-coin-mid.webp) | ![Dice tumbling](docs/phone-dice-mid.webp) |
| ![Wheel](docs/phone-wheel-mid.webp) | ![Straws](docs/phone-straws-done.webp) | ![Oracle](docs/phone-oracle-done.webp) |

![Unfolded](docs/unfolded-wheel.webp)

## Tools

| Tool | What happens |
|---|---|
| **Coin Toss** | A gold coin with a real edge is thrown into the air, spins end over end in 3D, lands with a squash. Tracks heads, tails and streaks. |
| **Dice** | d4 – d20, up to 12 dice. For everything else there is the way players write it: `2d6+d8+3` mixes dice and adds a bonus, `4d6kh3` keeps the best 3 of 4, `2d20kl1` the worst of two. Rolls can be saved under a name. Dice tumble while morphing through expressive shapes, then settle one after another. Shake the phone to roll. Shows the exact odds of the total. |
| **Draw Straws** | Striped paper straws are shuffled in a fist; each player pulls one. The short one glows. |
| **Wheel** | Drag or fling it. Every peg ticks the pointer (with haptics) and the rim lights chase while it spins. Up to 24 entries, slices up to five times as big, lists that can be saved, and knock-out. |
| **Cards** | A burgundy-and-gilt deck. Cards fly off the deck and flip in 3D; earlier draws fan out below. Up to ten in one draw, with jokers if you like. |
| **Number** | Odometer reels that stop left to right. Any range, optional "no repeats" raffle mode. |
| **Oracle** | Ask a yes-or-no question; the sphere shakes, the liquid churns and an answer surfaces. Shake to ask. Oracles of your own give the answers you write for them. |
| **Rock Paper Scissors** | You versus chance, with the "Rock… Paper… Scissors… Shoot!" pump and a running score. |
| **Decide** | A spotlight races across your options and slows to a stop, or shuffles them into a random order. It shares the wheel's saved lists and knock-out. |
| **Teams** | Deals a list of names into two to six fair teams, one name at a time, and says how likely any two were to end up together. |

Every result springs into a card with its probability ("1 in 6 · 16.7%"), fires a burst of shape confetti
behind/around the result, and is saved to **History**. History, lists and what stands in every tool are kept when the app is closed.
What comes next is in the [roadmap](ROADMAP.md).

Touch and hold the app's icon to flip, roll, spin or draw a number at once. The Quick Settings tile **Flip a coin** flips
without opening the app, and those flips are not kept in the history.

## Design

- Material You colors throughout: from the wallpaper on Android 12 and later, or from eleven accents and any hue of
  your own. Each tool takes one of the theme's three color families.
- The "ink & champagne" navy and gold, with a jewel tone for each tool (gold, sapphire, terracotta, emerald, burgundy,
  teal, amethyst, saffron, plum), is a choice in Settings.
- Settings, with a search and live previews: light, dark or pure black, four palettes, three levels of contrast, four
  corner sizes, springs that bounce or glide, their speed, and **Reduce motion**.
- Shapes come from `androidx.graphics:graphics-shapes` (rounded polygons and morphs), the same
  primitive behind Material 3 Expressive shapes.
- Adaptive layout: `NavigationSuiteScaffold` (bottom bar folded, rail unfolded) and
  `NavigableListDetailPaneScaffold` (tool list and tool side by side when unfolded).
- Tabletop posture: when the Fold is half-opened, the animation sits above the hinge and the controls below. History and
  Settings split at the hinge too, also when it is held like a book.
- No orientation lock, no letterboxing; state lives in a `ViewModel`, so folding/unfolding keeps it.

## Building

Requires JDK 21 and the Android SDK with `platforms;android-37.2`.

```bash
./gradlew assembleRelease          # app/build/outputs/apk/release/app-release.apk
./gradlew testDebugUnitTest        # Robolectric screenshot tests → screenshots/*.png
```

GitHub Actions builds the APK on every push (artifact `Chances-apk`). These test builds are signed with
`signing/chances.keystore`, a key committed on purpose with the public debug passwords so that local and CI builds
can update each other. Releases have a private key, so a test build has to be uninstalled before a release is installed.

### Releasing

Raise `versionCode` and `versionName` in `app/build.gradle.kts` and write what is new to
`fastlane/metadata/android/en-US/changelogs/(versionCode).txt`. Once that is merged into `main`, the workflow Release
tests, builds, signs and publishes it. Changes that leave the version alone release nothing. The secret `RELEASE_KEY`
holds the signing key in Base64. Without it, or with another key than the latest release has, nothing is published.
