# Bestiary Advisor (Fabric, Minecraft 26.1.2)

A minimal, display-only mod for Hypixel SkyBlock. It tells you which bestiary mob will finish its **next tier** fastest, on a small panel on your screen:

```
Next: Ghost (Dwarven Mines)
Tier 15 - 2,500 kills - ~83 min [Hyperion]
```

## How it works

1. **Live (tab list):** turn on the Bestiary widget in your tab list (`/widgets`). The mod reads the widget's lines (like `Ghost 14: 7,500/10,000`) and your kill counts update on the panel as you grind. The server keeps the tab list current whether or not you are holding Tab, so no key press is needed. Only mobs in the mod's list are picked up, and `MAX` or abbreviated counts (`7.5k`) are skipped.
2. **Menu (still works):** open your bestiary menu (`/be`) and the location sub-menus to load kill counts for mobs the widget isn't showing.
   Progress is saved to `config/bestiaryadvisor_progress.json` (written every 30 seconds, and on disconnect or quit).
3. It works out kills left to each mob's next tier, divides by an estimated kills-per-hour, and shows the quickest one.
4. In **Mod Menu**, open Bestiary Advisor's settings and flip **I have a Hyperion**. With it on, each mob's speed is multiplied by a per-mob splash-damage factor, so packed mobs (graveyard, Spider's Den, Crimson Isle) jump up the list.

It never sends packets, clicks or automates anything. It only reads text the server shows you.

## Get the mod jar (the file players drop in `mods`)

Pick one:

- **GitHub (no installs):** push this folder to a GitHub repo. The included workflow builds it automatically. Open the **Actions** tab, click the latest run, and download the `bestiary-advisor-jar` artifact. The jar inside is ready to use.
- **Your own PC:** install Java 25 and Gradle 9.4+, then run `./build.sh` (Mac/Linux) or `build.bat` (Windows). The jar appears in `dist/`.

Players need Fabric Loader and Fabric API for 26.1.2 installed. Mod Menu is optional, but they need it to reach the settings screen.

Note: Minecraft mods are not run with `java -jar`. The launcher loads the jar from the `mods` folder.

## Build (details)

Needs Java 25 and Gradle 9.4+.

```
gradle wrapper --gradle-version 9.4.0   # once, if gradlew is missing
./gradlew build
```

Put `build/libs/bestiary-advisor-1.0.0.jar` in your `mods` folder with Fabric API. Mod Menu is optional but needed for the settings screen; without it, edit `config/bestiaryadvisor.json` (`"hasHyperion": true`).

## Data you can tune

`config/bestiaryadvisor_mobs.json` is created on first launch. Each mob has:

- `bracket` and `maxTier`: from the community wiki. Check them against your in-game menu if anything looks off.
- `killsPerHour`: **my rough estimate** of a mid-game player's speed without a Hyperion.
- `hyperionMultiplier`: **my rough estimate** of how much a Hyperion speeds that mob up (1.0 = no help).

Edit these to match how you actually grind, and delete a mob's entry to stop it being suggested. The built-in list covers combat grinding from the Hub through the End and Crimson Isle (no dungeons, fishing, or event mobs).

## Known limits

- The menu reader expects each mob item to have a lore line like `Kills: 1,234`. If Hypixel words it differently, the HUD will keep saying "open /be once". The parsing is in `LoreParser.java`.
- The tab widget's exact wording isn't documented anywhere I could reach, so `TabParser.java` accepts `Name [tier]: kills/next` and ignores anything else. If your widget looks different, change the regex there.
- The widget only lists the mobs you're currently tracking, so use the menu to load the rest.
- The panel only shows on servers whose address contains "hypixel".
