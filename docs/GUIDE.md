<p align="center"><img src="banner.jpg" alt="BBS Crowd"></p>

# Guide

**English** · [Tiếng Việt](GUIDE.vi.md) · [Back to the readme](../README.md)

1. [Add a crowd](#1-add-a-crowd)
2. [Pick the models and their animations](#2-pick-the-models-and-their-animations)
3. [Tell them where to go](#3-tell-them-where-to-go)
4. [Set how they behave](#4-set-how-they-behave)
5. [Make things happen with keyframes](#5-make-things-happen-with-keyframes)
6. [When something is off](#when-something-is-off)

## 1. Add a crowd

<img src="media/film-en.webp" alt="A crowd in the film editor">

Add a replay to your film, press *Pick*, and look for the **Crowd** category. It has eight crowds to start from:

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

Select an area to change its size, or to turn it into a circle with a *Diameter*. A point of attention and a danger have a *Range*, which is how far away people notice them.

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
| **Coming and going** | How often someone goes home and somebody new comes along 🔑, how they vanish, and how long that takes |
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

## When something is off

| | |
|---|---|
| **The game doesn't start** | Check that you have BBS FS 2.7 for Minecraft 1.20.1, and no BBS CML next to it |
| **It's slow** | Lower *NPCs* or *Render distance*. Simple models help a lot |
| **There is nobody left in the skin folder** | The addon paints new people the next time it looks into an empty folder |
| **NPCs only stand there, or slide without moving their legs** | The model has no animation with a name the addon knows. Pick one in the *Models* tab |
| **NPCs get stuck at a house** | They don't look for a way around. Move the route, or make it narrower |
| **NPCs float or sink in the form editor** | It shows a flat floor. Look at them in the film instead |
| **Lines and boxes are in the way** | They show only while the crowd is selected, and never in an exported video. `F8` hides them together with the gizmo |

Still stuck? [Open an issue](https://github.com/krohski2007/BBS-Crowd/issues/new/choose) and attach `latest.log`.
