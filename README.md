<p align="center">
  <img src="docs/banner.jpg" alt="BBS Crowd">
</p>

<p align="center">
  <b>Fill your BBS films with people who walk, chat and panic. No keyframing every single one.</b>
</p>

<p align="center">
  <a href="https://github.com/krohski2007/BBS-Crowd/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/krohski2007/BBS-Crowd/build.yml?branch=main&style=for-the-badge&label=build&color=10c9a4&labelColor=0b1416" alt="Build"></a>
  <img src="https://img.shields.io/badge/minecraft-1.20.1-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/loader-fabric-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Fabric">
  <a href="https://github.com/Wemppy4/bbs-fs"><img src="https://img.shields.io/badge/needs-BBS_FS_2.7-10c9a4?style=for-the-badge&labelColor=0b1416" alt="Needs BBS FS 2.7"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-10c9a4?style=for-the-badge&labelColor=0b1416" alt="MIT license"></a>
</p>

<p align="center">
  <b>English</b> · <a href="README.vi.md">Tiếng Việt</a>
  &nbsp;|&nbsp; <a href="#download">Download</a> · <a href="#quick-start">Quick start</a> · <a href="docs/GUIDE.md">Full guide</a> · <a href="https://github.com/krohski2007/BBS-Crowd/issues">Report a bug</a>
</p>

<p align="center">
  <img src="docs/media/street.webp" width="800" alt="A crowd walking and chatting in a street">
</p>

> [!WARNING]
> **This is a test version.** It works, but no real film has been made with it yet. Back up your films before you try it.

## What it does

BBS Crowd is an addon for [BBS FS](https://github.com/Wemppy4/bbs-fs). A whole crowd, a road full of cars or a battle is **one replay** in your film: pick it, drag a few points around, and it comes to life. There are 34 of them to start from:

**Crowds**

<table>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/street.png" width="84" alt=""><br><b>Street</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/rush.png" width="84" alt=""><br><b>Rush hour</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/evening.png" width="84" alt=""><br><b>Evening street</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/square.png" width="84" alt=""><br><b>Square</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/fans.png" width="84" alt=""><br><b>Fans</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/audience.png" width="84" alt=""><br><b>Audience</b></td>
  </tr>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/hall.png" width="84" alt=""><br><b>Hallway</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/queue.png" width="84" alt=""><br><b>Queue</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/parade.png" width="84" alt=""><br><b>Parade</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/escape.png" width="84" alt=""><br><b>Escape</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/village.png" width="84" alt=""><br><b>Villagers</b></td>
  </tr>
</table>

**Traffic, fights and chases**

<table>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/road.png" width="84" alt=""><br><b>City street</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/jam.png" width="84" alt=""><br><b>Traffic jam</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/bikes.png" width="84" alt=""><br><b>Motorbikes</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/highway.png" width="84" alt=""><br><b>Highway</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/crossroads.png" width="84" alt=""><br><b>Crossroads</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/bus_stop.png" width="84" alt=""><br><b>Bus stop</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/accident.png" width="84" alt=""><br><b>Accident</b></td>
  </tr>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/battle.png" width="84" alt=""><br><b>Battlefield</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/brawl.png" width="84" alt=""><br><b>Brawl</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/duel.png" width="84" alt=""><br><b>Duel</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/shootout.png" width="84" alt=""><br><b>Shootout</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/chase.png" width="84" alt=""><br><b>Chase</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/pursuit.png" width="84" alt=""><br><b>Pursuit</b></td>
  </tr>
</table>

**Long ago**

<table>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/market.png" width="84" alt=""><br><b>Market</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/tavern.png" width="84" alt=""><br><b>Tavern</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/farm.png" width="84" alt=""><br><b>Farm animals</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/country.png" width="84" alt=""><br><b>Country road</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/cavalry.png" width="84" alt=""><br><b>Cavalry</b></td>
  </tr>
  <tr>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/monsters.png" width="84" alt=""><br><b>Goblins</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/boss.png" width="84" alt=""><br><b>Giant</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/magic.png" width="84" alt=""><br><b>Battle of magic</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/tavern_brawl.png" width="84" alt=""><br><b>Tavern brawl</b></td>
    <td align="center"><img src="src/main/resources/assets/bbscrowd/assets/textures/aftermath.png" width="84" alt=""><br><b>After the battle</b></td>
  </tr>
</table>

<table>
  <tr>
    <td width="50%"><img src="docs/media/cavalry.webp" alt="Cavalry"></td>
    <td width="50%"><img src="docs/media/boss.webp" alt="Giants"></td>
  </tr>
  <tr>
    <td align="center"><b>Cavalry</b><br>Riders charge right through, turn around and come back. Whoever falls off leaves a horse that runs on alone</td>
    <td align="center"><b>Giants</b><br>It roars, and then one blow sends everybody flying. Some of them get up again</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/magic.webp" alt="Magic"></td>
    <td width="50%"><img src="docs/media/market.webp" alt="Market"></td>
  </tr>
  <tr>
    <td align="center"><b>Magic</b><br>Fireballs, lightning, ice, shields, and the fallen get up again</td>
    <td align="center"><b>Market</b><br>People look at what is there, pay, and walk off with a basket</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/tavern.webp" alt="Tavern"></td>
    <td width="50%"><img src="docs/media/aftermath.webp" alt="After the battle"></td>
  </tr>
  <tr>
    <td align="center"><b>Tavern</b><br>They drink, talk and sing. One keyframe, and everybody raises their mug</td>
    <td align="center"><b>After the battle</b><br>Weapons in the ground, torn flags, fires and smoke. Keyframes let it grow</td>
  </tr>
</table>

<table>
  <tr>
    <td width="50%"><img src="docs/media/raid.webp" alt="The police"></td>
    <td width="50%"><img src="docs/media/brawl.webp" alt="Brawl"></td>
  </tr>
  <tr>
    <td align="center"><b>The police</b><br>Sirens on, every car parked its own way. Some give up, some run, and some are led away in handcuffs</td>
    <td align="center"><b>Brawl</b><br>They argue, shove, grab collars, throw each other out and run back in, in pairs all over the place</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/fear.webp" alt="Fear"></td>
    <td width="50%"><img src="docs/media/doors.webp" alt="Doors"></td>
  </tr>
  <tr>
    <td align="center"><b>Fear</b><br>Goes with a replay: wherever it walks, people put their hands up</td>
    <td align="center"><b>Doors</b><br>People open doors and walk out, and an empty hallway fills up</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/fans.webp" alt="Around the main character"></td>
    <td width="50%"><img src="docs/media/pursuit.webp" alt="Pursuit"></td>
  </tr>
  <tr>
    <td align="center"><b>Around the main character</b><br>Pick a replay: people step aside, turn their heads, come running, and hold up their phones</td>
    <td align="center"><b>Pursuit</b><br>The police go after a replay, or after someone of their own. Traffic pulls over, people jump aside</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/crossroads.webp" alt="Crossroads"></td>
    <td width="50%"><img src="docs/media/accident.webp" alt="Accident"></td>
  </tr>
  <tr>
    <td align="center"><b>Crossroads</b><br>The lights change, cars stop at the line, and people wait for their turn</td>
    <td align="center"><b>Accident</b><br>One car loses control, the next one runs into it, and the whole street stops to look</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/rain.webp" alt="Rain"></td>
    <td width="50%"><img src="docs/media/evening.webp" alt="Night"></td>
  </tr>
  <tr>
    <td align="center"><b>Rain</b><br>Some put up umbrellas, the others run for a roof</td>
    <td align="center"><b>Night</b><br>Headlights on the road, lit windows, and fewer people</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/battle.webp" alt="Battlefield"></td>
    <td width="50%"><img src="docs/media/shootout.webp" alt="Shootout"></td>
  </tr>
  <tr>
    <td align="center"><b>Battlefield</b><br>Both sides run at each other. Whoever wins goes for the next one, with archers behind them</td>
    <td align="center"><b>Shootout</b><br>They run for cover, lean out to shoot, and hide again. Walls of the world are cover, too</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/traffic.webp" alt="Traffic"></td>
    <td width="50%"><img src="docs/media/stop.webp" alt="Bus stop"></td>
  </tr>
  <tr>
    <td align="center"><b>Traffic</b><br>Vehicles keep their distance and stop for people, and people keep out of their way</td>
    <td align="center"><b>Bus stop</b><br>People wait, the bus stops, some get off and others get on</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/vanish.webp" alt="Vanish"></td>
    <td width="50%"><img src="docs/media/rush.webp" alt="Rush hour"></td>
  </tr>
  <tr>
    <td align="center"><b>Vanish</b><br>At the end of the road people dissolve pixel by pixel, and somebody new comes in</td>
    <td align="center"><b>Rush hour</b><br>Some are late and run. Bump into someone, and they stop and stare after you</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/audience.webp" alt="Audience"></td>
    <td width="50%"><img src="docs/media/hall.webp" alt="Hallway"></td>
  </tr>
  <tr>
    <td align="center"><b>Audience</b><br>They look at the point you move around, and whisper, clap or shrug</td>
    <td align="center"><b>Hallway</b><br>Groups chat along the walls of a hospital or an office while others walk by</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/queue.webp" alt="Queue"></td>
    <td width="50%"><img src="docs/media/parade.webp" alt="Parade"></td>
  </tr>
  <tr>
    <td align="center"><b>Queue</b><br>The first one is served, everyone else moves up</td>
    <td align="center"><b>Parade</b><br>Rows that march in step, around corners too</td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/media/gather.webp" alt="Gather"></td>
    <td width="50%"><img src="docs/media/panic.webp" alt="Panic"></td>
  </tr>
  <tr>
    <td align="center"><b>Gather</b><br>One keyframe brings the crowd to a stage, in even rings around it</td>
    <td align="center"><b>Panic</b><br>Set off a danger at the right moment and everyone runs for it</td>
  </tr>
</table>

- **Everyone looks different.** NPCs wear random skins out of one folder: the ones painted by the addon, your own files, or skins it downloads for you. Whether a skin is wide or slim is found out by itself
- **Everyone moves differently.** 165 animations with elbows and knees: they walk, stand, talk, react and fight in their own way, and turn their heads to who they talk to
- **Your own models** work too. NPCs wear any BBS form, and you choose its animations
- **Curved routes** through points you move with the gizmo or with keyframes. Several routes can cross, and NPCs turn off from one into another
- **Areas** to stay in, to keep out of (boxes or circles of any size), to gather at, to look at, to run away from, or to be afraid of. Each of them can go with a replay
- **They know who it's all about.** Pick a replay: crowds step aside, look, come running or run away, cars brake, and one side of a fight can go for it
- **Things in their hands.** Phones, coffee, handbags, briefcases, baskets and torches. Umbrellas when it rains
- **Crowds can mind each other.** People of one replay step around those of another, or stop to talk with them. It's off until you turn it on
- **Take out any NPC** with one click, as a replay of its own with keyframes to go on with
- **Spoken lines** above their heads, with your own text. You turn them on and off with one switch
- **They know the ground:** stand on blocks, climb steps, and find their way around houses and walls
- **The same crowd every time** you scrub or export. Another seed gives another crowd

The clips on this page were exported with BBS itself. The town is only there for the demo.

## Download

You need Minecraft **1.20.1**, Fabric, Fabric API and **BBS FS 2.7**. It doesn't work with BBS CML or the original BBS mod.

1. Open the [latest release](https://github.com/krohski2007/BBS-Crowd/releases/latest)
2. Download `bbs-crowd-….jar` under **Assets**
3. Put it into your `mods` folder

## Quick start

1. **Add a replay** to your film, press *Pick* and choose one under *Crowd*, *Traffic*, *Fight* or *Chase*
2. Press *Edit* and open the **Routes and areas** tab. Add points and areas, then click them in the preview to move them
3. For other people, open the **Models** tab: put skins into the folder, download some, or press `+` for your own models

<p align="center">
  <img src="docs/media/places-en.webp" width="800" alt="The Routes and areas tab">
</p>

**For an explosion:** press *Add danger*, turn off its *Enabled*, and keyframe `enabled` on when it blows up.

The [full guide](docs/GUIDE.md) goes through every setting, with pictures.

## Good to know

- A crowd is drawn all at once, which is a lot faster than that many replays, but every NPC is still a whole model. If it gets slow, lower *NPCs* or *Render distance*
- NPCs follow the ground only in a film. The form editor shows them on a flat floor
- NPCs find their way around things within about 25 blocks. For anything further, draw the route
- *Go by the sky* takes the time and the weather of the world as they are right now, for the whole film. For a night or a rain that starts in the middle of it, use the film's curves, or keyframe *Rain* and *Night*
- Skins from *Download random skins* are the latest public ones on [MineSkin](https://mineskin.org). Anyone can upload there, so look through the folder before you film
- It starts and runs together with Sodium and Iris. It was tested with Complementary Reimagined, but not with other shader packs

## For developers

<details>
<summary><b>Building it yourself</b></summary>

&nbsp;

You need Java 21, and BBS FS in your local Maven repository:

```
git clone -b 1.20.1 https://github.com/Wemppy4/bbs-fs
cd bbs-fs
./gradlew publishToMavenLocal
```

Then, in this repository:

| Command | What it does |
|---|---|
| `./gradlew build` | Builds the `.jar` into `build/libs` and tests the simulation |
| `./gradlew runSmoke` | Plays through the addon in the game and takes pictures |
| `./gradlew runSmoke -Pdemo` | Builds the town and films the clips on this page |
| `./gradlew runSmoke -Pbench` | Measures how long a frame takes with crowds of different sizes |
| `python3 tools/person.py` | Writes the animations of the random people again after you change them there, and in `tools/fight.py` |
| `python3 tools/props.py` | Builds the vehicles, the weapons, and everything else that is held or stands around |
| `python3 tools/fighters.py` | Paints the clothes of knights, gunmen, thieves and the police |

`runSmoke` needs the model made by `.github/scripts`, see [build.yml](.github/workflows/build.yml).

</details>

<details>
<summary><b>How it works</b></summary>

&nbsp;

- `sim` is the crowd, the traffic, the fight and the chase themselves, in plain Java. It goes tick by tick from a seed and keeps a checkpoint every 40 ticks, which is why a crowd is the same however you get to a tick
- `forms` is what gets saved into a film: all of them, with points, areas, flags and spots as their body parts
- `client` draws the NPCs, plays their animations, and adds the panels to the editor

</details>

## Credits

Made by [krohski](https://github.com/krohski2007), with code written by Claude. Built on [BBS FS](https://github.com/Wemppy4/bbs-fs) by Wemppy4 and the BBS mod by McHorse.

Released under the [MIT license](LICENSE).
