# Third Impact

A Minecraft mod for **Forge 66 / Minecraft 26.3**. Bring Adam to a giant Lilith and watch the world turn into crosses.

Version 2.4 · Mod ID `blablabla` · Full documentation: [docs/index.html](docs/index.html) (download it and open it in a browser)

## Features

- **Adam within you:** use Adam to absorb it into your body.
- **Face to face ritual:** Lilith turns to you and bows, you rise to her chest and merge into her (7.5 seconds), then Third Impact begins with titles, music, levitation, lightning and a 64 block wave.
- **GeckoLib animations:** idle, walk, receive and impact for Lilith; ascend and merge for the player.
- **Giant Lilith:** about 11 blocks tall, 300 health, floats and writhes during Third Impact.
- **Animated crosses:** shockwave, light pillar, spinning rise and rotating halos.
- **World effects:** villagers and hostile mobs become crosses. The Ender Dragon and Wither are spared.
- **Sleep to recover:** sleeping ends the impact. Crosses and red ash stay for 7 in-game days.

## Install

1. Install Forge for Minecraft 26.3 (built against 66.1.14) and [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) 5.5.7 for Forge 26.3.
2. Open **Actions**, pick the latest successful run, download `third-impact` and unzip it.
3. Put the jar in your `mods` folder. Servers and players both need it.
4. Back up your world first.

## How to play

1. In Creative, take the **Lilith Spawn Egg** and **Adam**.
2. Spawn Lilith somewhere open.
3. Use Adam to absorb it.
4. Walk up to her, look at her, and right-click her.
5. Sleep to return to the normal world. Villagers do not come back.

| Item | Use |
| --- | --- |
| Adam | Absorbed into your body. Used up outside Creative. |
| Adam(cheat) | Switches Third Impact on or off instantly. |
| Lilith Spawn Egg | Spawns Lilith. |
| Cross Spawn Egg | Places a cross that never expires. |

There are no crafting recipes yet. Use `/give` in Survival.

## Build

Install JDK 25, then:

```sh
./gradlew build        # Windows: gradlew.bat build
```

The jar is written to `build/libs/`. GitHub Actions also builds every push and loads the mod in a headless test server.

## Status

It compiles and loads on a test server, but it has **not been play-tested**. Versions 26.4 and newer are not supported.
