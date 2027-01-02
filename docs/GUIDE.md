<p align="center"><img src="banner.jpg" alt="BBS Crowd"></p>

# Guide

**English** · [Tiếng Việt](GUIDE.vi.md) · [Back to the readme](../README.md)

1. [Add a crowd](#1-add-a-crowd)
2. [Pick the models and their animations](#2-pick-the-models-and-their-animations)
3. [Tell them where to go](#3-tell-them-where-to-go)
4. [Set how they behave](#4-set-how-they-behave)
5. [Make things happen with keyframes](#5-make-things-happen-with-keyframes)
6. [Traffic](#6-traffic)
7. [Fights](#7-fights)
8. [Chases](#8-chases)
9. [The main character, rain and night](#9-the-main-character-rain-and-night)
10. [Take out one NPC](#10-take-out-one-npc)
11. [Long ago](#11-long-ago)
12. [When something is off](#when-something-is-off)

## 1. Add a crowd

<img src="media/film-en.webp" alt="A crowd in the film editor">

Add a replay to your film, press *Pick*, and look for the **Crowd** category. It has eleven crowds to start from:

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/street.png" width="56" alt=""> | **Street** | NPCs walk along a route, stop to chat, and vanish at the end of it |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/rush.png" width="56" alt=""> | **Rush hour** | Some are late, run, and bump into the others |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/square.png" width="56" alt=""> | **Square** | NPCs wander around inside an area, chat, and go home after a while |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/audience.png" width="56" alt=""> | **Audience** | NPCs stand in place, look at a point of attention, and talk about it |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/hall.png" width="56" alt=""> | **Hallway** | Groups chat along the walls of a curved hallway while others walk by |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/queue.png" width="56" alt=""> | **Queue** | NPCs wait in line. The first one is served and leaves |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/parade.png" width="56" alt=""> | **Parade** | Rows of NPCs march in step along a route |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/escape.png" width="56" alt=""> | **Escape** | A street that something terrible happens to: it already has a danger in it |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/village.png" width="56" alt=""> | **Villagers** | Villagers of all trades and a few children, ready to use |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/evening.png" width="56" alt=""> | **Evening street** | A street that knows about night and rain, with things in people's hands |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/fans.png" width="56" alt=""> | **Fans** | A crowd that surrounds a replay |

They differ only in their settings, so you can turn one into another later. The crowd moves with its replay, like any other form.

Press *Edit* to open the crowd. Its own tabs are the first three on the right.

## 2. Pick the models and their animations

<img align="right" src="media/models-en.webp" width="300" alt="The Models tab">

**Models** is the second tab. Until you add a model, everyone wears a random skin.

**The skin folder** is `config/bbs/assets/crowd_skins`, with `wide` and `slim` inside. *Open the folder* takes you there.

- Put your own skins into any of these folders. Whether they are wide or slim is found out by itself
- *Download random skins* gets 24 of the latest public skins from [MineSkin](https://mineskin.org). Anyone can upload there, so look at them before you film
- *Get skins of players* asks for names and gets what they wear right now
- *Paint 20 more people* makes up new ones, without the internet
- Delete the files you don't like

**Your own models:** `+` adds one, `-` removes the selected one, and *Pick* chooses any form you have in BBS.

- *Skin* gives everyone with this model another skin from the folder: any, wide only, or slim only. It's for models that use player skins
- *Frequency* is how often a model shows up compared to the others. With 3 and 1, the first one is three times as common
- *Scale* makes a model bigger or smaller

Every model has its own animation for each thing NPCs do:

| Action | Found by itself when it's called |
|---|---|
| `idle` | idle, stand, standing |
| `walk` | walk, walking, running |
| `run` | run, sprint, sprinting |
| `talk` | talk, talking, chat, speak |
| `walk_talk` | walk_talk, walk_talking, talk_walk |
| `panic` | panic, scared, flee |
| `watch` | watch, watching |
| `react` | react, cheer, clap, wave, laugh |

`animation.farmer.walk` counts as `walk`. For other names, select the action and pick an animation from the list. If a model has nothing for an action, it uses the closest one: `run` for panic, a faster `walk` for running, `idle` for chatting and watching.

**Several takes:** when a model has `talk`, `talk_2`, `talk_3` and so on, every NPC picks one of them. It works for all actions.

*Speed* and *Fade* below the list belong to the selected action. **Use for all models** copies everything to the other models, which saves time when they share the same animations.

<br clear="right">

## 3. Tell them where to go

<img src="media/places-en.webp" alt="The Routes and areas tab">

**Routes and areas** is the third tab. Everything you add here is a body part of the crowd, so it shows up in the list on the left. Click it in the preview, or in the list, and move it with the gizmo.

**Routes** go through their points in the order of the list.

| Setting | |
|---|---|
| *Add a point* | Adds a point to the selected route |
| *Add another route* | Starts a new one. NPCs are spread over all routes |
| *Width* | How wide the way is, in blocks |
| *At the end* | NPCs vanish, turn back, start again from the beginning, or go around in a loop |
| *Direction* | Both ways, with everyone on the right side, or only one way |
| *Turning off* | How likely NPCs go on along another route where two of them cross |
| *Curved* | A smooth curve instead of straight lines |

*Start again* makes NPCs jump back to the first point, so keep both ends out of the shot. With *Vanish* you can film them.

Select a single point and set **Stopping here** to make some people stop there and look to the side, like at a shop window.

**Areas** come in these kinds:

| | Area | What NPCs do |
|---|---|---|
| 👁 | **Point of attention** | Look at it, but don't come closer. Move it with keyframes, and their eyes follow |
| 🟨 | **Gathering area** | Come here, stand in even rings and watch its middle while *Gather* is on |
| 🟧 | **Forbidden circle or box** | Walk around it |
| 🟩 | **Bounds** | Stay inside |
| 🟥 | **Danger** | Run away from it while it's on |
| 🟪 | **Fear** | Put their hands up, get on their knees, back off or run. They get over it a while after |

Select an area to change its size, or to turn it into a circle with a *Diameter*. A point of attention and a danger have a *Range*, which is how far away people notice them.

**Every area can go with a replay:** select it, press *Follows* and pick one. Wherever a robber goes, the people around put their hands up, for example. The *Surrender* 🔑 button below decides whether *some of them* do, each in their own way, or *all of them*.

### Doors

<img src="media/doors.webp" alt="The doors of a hallway open, and people come out">

NPCs open doors and walk out of them, go home through them, too, and appear and disappear only behind them.

- *Finds doors along the way* looks for the doors on both sides of the route. The *Hallway* preset has it on
- *Add a door* puts a marker in front of any door, or anywhere without one, such as the end of an alley. Turn off *Opens the door* to keep it shut

Wooden doors, iron doors, double doors and fence gates all work. They only open on the screen, and no block of your world changes. Without doors, people come from both ends of the way.

To fill an empty hallway, keyframe *How busy* 🔑 under *Coming and going*: 0 is nobody, 1 is everyone. They come and leave in groups, and never all at once.

## 4. Set how they behave

<img align="right" src="media/crowd-en.webp" width="300" alt="The Crowd tab">

**Crowd** is the first tab.

| Setting | |
|---|---|
| *NPCs* 🔑 | How many there are, up to 300 |
| *Walk along routes* | Click it to switch: wander around, stand in place, wait in line, march in rows, or chat in a hallway |
| *Seed* | Another number gives another crowd. The button picks one for you |
| *Other crowds* | Ignore the crowds of other replays, step around them, or talk to them too. Turn it on for those crowds as well |
| *Run* 🔑 | Run instead of walking, and don't stop to chat |
| *Gather* 🔑 | Come to the closest gathering area |
| *Panic* 🔑 | Everyone runs around in panic |

🔑 can be keyframed.

<br clear="right">

Below that are sections. You only see the ones that matter for what this crowd does.

| Section | |
|---|---|
| **Spoken lines** | *Show the lines* turns the text above their heads on and off. Write your own under *What they say*, with `\|` between them |
| **In a hurry, and with friends** | How many are late and run 🔑, whether they dodge or bump into the others, and how many walk in twos and talk on the way |
| **Chatting** | Turn it off and nobody stops to chat. Or set how often 🔑, how long, how many in a group, and how often they stop to look around 🔑 |
| **Hallway** | Which wall the groups stand at, how many walk by, and how many wait alone |
| **Queue** | Seconds until the first one is done. 0 is a line that doesn't move |
| **Parade** | How many march next to each other, and how far apart the rows are |
| **Speed** | Walking 🔑 and running 🔑 in blocks per second, how different people are, and the speed of all animations 🔑 |
| **Remarks** | How often people who watch or wait whisper to a neighbour, clap, point or shrug 🔑 |
| **Coming and going** | *How busy* 🔑 it is from 0 to 1, how often someone goes home and somebody new comes along 🔑, how they vanish, and how long that takes |
| **More** | The distance between NPCs, how different their height is, the render distance, shadows, and *Follow the ground* |

**Vanishing** goes *pixel by pixel* unless you change it. *Get see-through* is smoother, but may look wrong with shaders.

The steps of the random people match how fast they walk. If the feet of your own model slide, change *Animation*.

## 5. Make things happen with keyframes

<img src="media/keyframes-en.webp" alt="Keyframes that set off a danger">

**The crowd:** select the replay and open the category with the person icon next to the timeline. Tracks such as *Panic*, *Gather* and *Run* are there.

**Points and areas:** select them under *Body parts*, or click them in the preview. Their tracks are in the category with the cube icon, and they can be moved with keyframes too.

An explosion, like in the picture:

1. Take *Escape*, or add **Danger** where it blows up, and set its *Range*
2. Select it under *Body parts* and open the category with the cube
3. On the `enabled` track, add a keyframe at 0 that is off, and one at the tick of the explosion that is on
4. Turn it off again later if people should calm down and walk on

The explosion itself isn't part of the addon. Add it with particles, blocks, or whatever you like to use.

> [!TIP]
> Use two crowds when people do different things, such as a street next to a square, and give each its own replay. Set *Other crowds* in both of them so that they don't walk through each other.

## 6. Traffic

<img src="media/traffic.webp" alt="Cars in a street, with people on both sides">

Traffic is a form of its own, in the **Traffic** category right below *Crowd*:

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/road.png" width="56" alt=""> | **City street** | Both directions, vehicles of all kinds |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/jam.png" width="56" alt=""> | **Traffic jam** | Bumper to bumper, a little at a time |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/bikes.png" width="56" alt=""> | **Motorbikes** | Nearly nothing but motorbikes with riders |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/highway.png" width="56" alt=""> | **Highway** | Four lanes, and fast |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/crossroads.png" width="56" alt=""> | **Crossroads** | Two roads with lights and stripes |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/bus_stop.png" width="56" alt=""> | **Bus stop** | People wait, get on and get off |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/accident.png" width="56" alt=""> | **Accident** | The next car loses control, and the one behind runs into it |

Pick one and drag the points of the road. That's all: vehicles keep their distance, slow down in corners, show their brake lights, and dissolve at the end of the road.

<img align="right" src="media/traffic-en.webp" width="300" alt="The Traffic panel">

| Setting | |
|---|---|
| *Vehicles* 🔑, *Speed* 🔑 | When the road is full, the rest waits until there is room |
| *Stop everyone* 🔑 | Everyone brakes and waits, like at a red light |
| *Minds the others* | Vehicles stop for people of a crowd, and people step aside and wait at the curb. The crowd needs *Other crowds* turned on |
| *Road* | One or both ways, on the right or on the left, the number of lanes, and a loop instead of an end |
| *Add a road* | The second one crosses the first one. Whoever comes first drives first |
| *Traffic lights* | Lights and stripes wherever two roads cross. *Green for* is in seconds |
| *Stops for* | Pick a replay: cars brake when it steps onto the road |
| *What drives on it* | How common each kind is. 0 for none at all |

**Your own vehicles:** add any BBS model in the *Own vehicles* tab, and write down how long and wide it is. Bones with `wheel` in their name turn, and those with `front` as well steer.

<br clear="right">

### Crosswalks, stops and accidents

Three buttons under *Lights, stops and accidents* add a marker to the road. Drag it to where you want it:

| | |
|---|---|
| **Crosswalk** | With a light, cars and people go by the light. Without one they take turns |
| **Stop** | Put it next to the road, on the side of those who should stop. Buses and taxis always do, cars only if you want them to |
| **Accident** 🔑 | Put it on a lane and keyframe `enabled`: when it turns on, the next car loses control, and when it turns off, the wrecks are gone. People of a crowd jump back, and then they stand and look |

For people to wait at the lights and to watch, turn on *Minds the others* here, and *Other crowds* in the crowd.

## 7. Fights

<img src="media/battle.webp" alt="Two armies run at each other">

The **Fight** category has four of them:

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/battle.png" width="56" alt=""> | **Battlefield** | Two armies with swords, shields, axes, hammers and spears, and archers behind them. Whoever wins goes for the next one |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/brawl.png" width="56" alt=""> | **Brawl** | They argue, shove, punch, kick, grab each other's collars, throw each other out, fall and get up again |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/duel.png" width="56" alt=""> | **Duel** | One against one |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/shootout.png" width="56" alt=""> | **Shootout** | Both sides run for cover, lean out to shoot, and hide again |

Each side has a flag. Drag the two flags to where the sides start, and the fight is ready.

<img align="right" src="media/fight-en.webp" width="300" alt="The Fight panel">

| Setting | |
|---|---|
| *Ends* | Which side wins, whoever is better, or never |
| *Fighting* 🔑 | While it's off, both sides stand in line and wait |
| *Retreat* 🔑 | That side turns around and runs |
| *People* 🔑 | For each side, up to 150 |
| *Weapon*, *Clothes*, *Colour* | For each side, too |
| *How deadly* 🔑 | How fast people fall |
| *The fallen stay for* | How many seconds until they dissolve. 0 for good |
| *Already fighting for* | The film starts in the middle of the fight |
| *Things to hide behind* | For shootouts. Walls and blocks of the world are used all by themselves |
| *Minds the others* | People of the crowds watch a brawl, and run from anything with weapons |

**Everyone against one:** under *The main character*, pick a replay and the side that goes for it. Three at a time attack, the others stand around. How the replay takes it is up to your keyframes. Set the other side to 0 people for a whole gang against one.

**Spread out** (brawls only): they split up into pairs, or two against one, and people get thrown out and run back in. Turn it off for one big heap. The moves are mixed all by themselves, so there is nothing to set.

<img src="media/raid.webp" alt="The police ends a brawl">

<img align="right" src="media/police-en.webp" width="300" alt="The sections The police, and Fear and surrender">

**The police:** raise *How likely* 🔑. 0 is never, 1 is always, and in between it depends on the *Seed*. A keyframe that goes up to 1 brings them right then. Some give up, some run, some resist. They get handcuffed, and a few are led to the cars.

- *Add a road for the police*: the cars drive along these points and park around the fight. Without one they look for an open way themselves
- Where no car gets to, such as indoors, they come on foot. *Add a door* to have them come through it

**Fear areas** work in every fight, too: whoever is inside gives up or runs.

Another *Seed* is another fight. For models of your own, add them in the *Models* tab and choose whose they are. The addon looks for animations called `attack`, `block`, `dodge`, `hurt`, `death`, `ready`, `aim` and `fire`; without one for falling, the whole body tips over.

<br clear="right">

## 8. Chases

<img src="media/pursuit.webp" alt="Police cars at night">

The **Chase** category has a *Chase* on foot and a *Pursuit* by car. There are two ways to use them:

- **After a replay of yours.** Pick it under *Who runs away*. The police go exactly the way it has gone, through the same doors and alleys, so they never get stuck
- **After someone of their own.** Leave *Who runs away* empty, and drag the points of the way

| Setting | |
|---|---|
| *Running* 🔑 | While it's off, everyone waits |
| *Caught* 🔑 | The police surround them with their guns out, and those in the cars get out |
| *Speed* 🔑, *How far behind* 🔑 | How fast it goes, and how close they get |
| *On foot*, *Police cars* | How many there are of each |
| *Parks all over the place* | How the cars stop once they caught someone. 0 is in line, 1 is any way they came to a halt: all around in the open, across the lanes in a street, and one behind the other in an alley |
| *At the end* | They get away and start over, or they are caught at the last point |
| *Minds the others* | People jump aside and watch, other traffic pulls over. The others need it turned on as well |

<img src="media/roundup.webp" alt="Police cars parked all over the place">

## 9. The main character, rain and night

<img src="media/fans.webp" alt="A crowd around somebody">

**The main character.** In the *Crowd* panel, open *The main character* and pick a replay, or *Everyone who is played*. People step aside and turn their heads. *Surround them* 🔑 and *Run from them* 🔑 can be keyframed, so a whole street can go about its business and then come running just when you want it to.

**In their hands.** This section sets how many carry something, and whether it's from today or from long ago. Those with a phone hold it up when there is something to see.

**Rain and night.** The new presets look at the sky by themselves:

- *Rain*: some put up umbrellas, the others run, or wait below a roof. Cars slow down and turn on their lights
- *Night*: fewer people are out, cars have headlights, and *Lit windows* lights up the glass of the houses around without changing a block

*Go by the sky* takes the time and the weather of the world as they are right now, for the whole film. If the film has curves for the sun or the weather, it goes by those at every tick. Otherwise, keyframe *Rain* 🔑 and *Night* 🔑.

Nothing changes in films from older versions: all of this is off until you turn it on. Crowds and brawls from before 0.5 have a *Use the new behavior* button.

## 10. Take out one NPC

When you want to animate someone in a crowd or in a fight by hand:

1. Select that replay, and press **Take out an NPC** in its properties
2. Click the one you want. There is a frame around whoever is below the mouse

That one becomes a replay of its own, with keyframes for its way, its head and its animations, and isn't drawn in the group anymore. The others still walk around it. *Bring back NPCs* in the *More* section undoes that.

## 11. Long ago

Everything from before there were phones is in a section of its own, **Long ago**. They are crowds, roads and fights like the others, so all you know already works here, too.

| | | |
|---|---|---|
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/market.png" width="56" alt=""> | **Market** | Six stalls with people who sell, and a crowd that stops by to buy |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/tavern.png" width="56" alt=""> | **Tavern** | Tables, a bar, a barrel to stand at and somebody who plays the lute |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/farm.png" width="56" alt=""> | **Farm animals** | Chickens, sheep, cows, pigs, a goat, a cat and a dog walk around |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/country.png" width="56" alt=""> | **Country road** | Riders, carts and carriages instead of cars |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/cavalry.png" width="56" alt=""> | **Cavalry** | Knights on horses against knights on foot |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/monsters.png" width="56" alt=""> | **Goblins** | Goblins against knights |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/boss.png" width="56" alt=""> | **Giant** | Twenty knights against something as big as a house |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/magic.png" width="56" alt=""> | **Battle of magic** | Two sides with a few wizards each |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/tavern_brawl.png" width="56" alt=""> | **Tavern brawl** | A brawl in which bottles, mugs and stools fly |
| <img src="../src/main/resources/assets/bbscrowd/assets/textures/aftermath.png" width="56" alt=""> | **After the battle** | What is left of a battle, without anybody in it |

<img src="media/market.webp" width="640" alt="Market">

### Stalls, tables and campfires

Any crowd can have them: open **Routes and areas** and look for *Stalls and tables*. Whoever sells or sits there comes with it, and isn't part of the *Number of NPCs*. The arrow on the ground is the front.

| | |
|---|---|
| **Stall** | Fruit, bread, fish, cloth, pots, weapons or potions. People of the crowd stop by, look, pay and take it with them |
| **Table** | Six people who talk and drink, and raise their mugs now and then |
| **Barrel** | Three people stand around it |
| **Bar** | Somebody pours for whoever comes, and wipes the counter in between. *Waiters* go to the tables around it: guests wave, they take the order, wait for it at the bar, and bring it on a tray |
| **Campfire** | Eight people around a fire |
| **Musician** | Plays the lute |

*Seats taken* says how many of them are there. They run from danger, put their hands up in a fear area, and go back to their seats when it's over. When there is a brawl next to them, they watch. *Cheers!* 🔑 makes everyone raise their mug at the same time. *Drinking* 🔑 is how much they drink and toast instead of talking.

*Clothes* in the first tab is for the whole crowd: *long ago*, or your skin folder. Models of your own still come first.

### Riders, wizards and giants

They are in the settings of each side of a battle, under *Horses, magic, giants*:

| Setting | |
|---|---|
| *On horses* | How many of them charge on horses, from 0 to 1. Spears are good against them |
| *Wizards* | How many of them use magic, from 0 to 1. They stay in the back, like archers |
| *Magic* | Everything, or only fire, ice, lightning, or healing and shields |
| *Giants* | The first ones of this side are as big as a house |
| *Giant* | Which one: three ogres and three golems |
| *Clothes* | Villagers, wizards, goblins, orcs and skeletons besides the ones you know |

Who wins is still up to you. A giant on the side that wins can't be beaten, and one on the side that loses falls sooner or later.

### After the battle

*Ruins* 🔑 is in the section *Battle*. At 0 there is nothing, at 1 the whole field is full of it. Keyframes from 0 to 1 let it appear bit by bit while they fight.

## When something is off

| | |
|---|---|
| **The game doesn't start** | Check that you have BBS FS 2.7 for Minecraft 1.20.1, and no BBS CML next to it |
| **It's slow** | Lower *NPCs* or *Render distance*. Models made of nothing but cubes, without *welds* at elbows and knees, are the fastest, as the whole crowd is drawn together |
| **There is nobody left in the skin folder** | The addon paints new people the next time it looks into an empty folder |
| **NPCs only stand there, or slide without moving their legs** | The model has no animation with a name the addon knows. Pick one in the *Models* tab |
| **NPCs get stuck at a house** | They look for a way around within about 25 blocks. If they are still stuck, there is no gap that is a block wide, so move the route |
| **NPCs float or sink in the form editor** | It shows a flat floor. Look at them in the film instead |
| **Lines and boxes are in the way** | They show only while the crowd is selected, and never in an exported video. `F8` hides them together with the gizmo |

Still stuck? [Open an issue](https://github.com/krohski2007/BBS-Crowd/issues/new/choose) and attach `latest.log`.
