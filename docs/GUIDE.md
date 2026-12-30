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

Add a replay to your film, press *Pick*, and look for the **Crowd** category. It has three crowds to start from:

| | |
|---|---|
| **Street** | NPCs walk along a route with three points |
| **Square** | NPCs wander around inside a box |
| **Audience** | NPCs stand around something and watch it |

The three differ only in their settings, so you can turn one into another later. The crowd moves with its replay, like any other form. Until you add models, everyone is a villager.

Press *Edit* to open the crowd. Its own tabs are the first three on the right.

## 2. Pick the models and their animations

<img align="right" src="media/models-en.webp" width="300" alt="The Models tab">

**Models** is the second tab.

- `+` adds a model, `-` removes the selected one
- *Pick* chooses any form you have in BBS
- *Frequency* is how often a model shows up compared to the others. With 3 and 1, the first one is three times as common
- *Scale* makes a model bigger or smaller

Every model has its own animation for each thing NPCs do:

| Action | Found by itself when it's called |
|---|---|
| `idle` | idle, stand, standing |
| `walk` | walk, walking, running |
| `run` | run, sprint, sprinting |
| `talk` | talk, talking, chat, speak |
| `panic` | panic, scared, flee |
| `watch` | watch, watching, cheer |

`animation.farmer.walk` counts as `walk`. For other names, select the action and pick an animation from the list. If a model has nothing for an action, it uses the closest one: `run` for panic, a faster `walk` for running, `idle` for chatting and watching.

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
| *At the end* | NPCs turn back, start again from the beginning, or go around in a loop |
| *Both directions* | NPCs go both ways, everyone on the right side |
| *Curved* | A smooth curve instead of straight lines |

*Start again* makes NPCs jump back to the first point, so keep both ends out of the shot.

**Areas** come in four kinds:

| | Area | What NPCs do |
|---|---|---|
| 🟩 | **Bounds** | Stay inside |
| 🟧 | **Forbidden area** | Walk around it |
| 🟨 | **Gathering area** | Come here and watch its middle while *Gather* is on |
| 🟥 | **Danger** | Run away from it while it's on |

Select an area to change its size. Danger has a *Radius* instead, which is how far away people notice it.

## 4. Set how they behave

<img align="right" src="media/crowd-en.webp" width="300" alt="The Crowd tab">

**Crowd** is the first tab.

| Setting | |
|---|---|
| *NPCs* | How many there are, up to 300 |
| *Walk along routes* | Click it to switch to wandering around or standing in place |
| *Seed* | Another number gives another crowd. The button picks one for you |
| *Run* 🔑 | Run instead of walking, and don't stop to chat |
| *Gather* 🔑 | Come to the closest gathering area |
| *Panic* 🔑 | Everyone runs around in panic |
| *Walking*, *Running* 🔑 | Speeds, in blocks per second |
| *Variation* | How different the pace of NPCs is |
| *Animation* 🔑 | Speed of all animations together |
| *Chattiness* 🔑 | How often they stop to chat. 0 is never |
| *Shortest*, *Longest* | How long a chat takes, in seconds |
| *Group size* | Most NPCs in one chat |
| *Breaks* 🔑 | How often they stop to look around |

🔑 can be keyframed, and so can *NPCs*.

Under **More** there are the distance between NPCs, how different their height is, the render distance, shadows, and *Follow the ground*.

If feet slide over the ground, change *Animation* until the steps match the walking speed.

<br clear="right">

## 5. Make things happen with keyframes

<img src="media/keyframes-en.webp" alt="Keyframes that set off a danger">

**The crowd:** select the replay and open the category with the person icon next to the timeline. Tracks such as *Panic*, *Gather* and *Run* are there.

**Points and areas:** select them under *Body parts*, or click them in the preview. Their tracks are in the category with the cube icon, and they can be moved with keyframes too.

An explosion, like in the picture:

1. Add **Danger** where it blows up and set its *Radius*
2. Select it under *Body parts* and open the category with the cube
3. On the `enabled` track, add a keyframe at 0 that is off, and one at the tick of the explosion that is on
4. Turn it off again later if people should calm down and walk on

The explosion itself isn't part of the addon. Add it with particles, blocks, or whatever you like to use.

> [!TIP]
> Film two crowds instead of one when they do different things, such as people in a street and people on a square. Give each its own replay.

## When something is off

| | |
|---|---|
| **The game doesn't start** | Check that you have BBS FS 2.7 for Minecraft 1.20.1, and no BBS CML next to it |
| **It's slow** | Lower *NPCs* or *Render distance*. Simple models help a lot |
| **NPCs only stand there, or slide without moving their legs** | The model has no animation with a name the addon knows. Pick one in the *Models* tab |
| **NPCs get stuck at a house** | They don't look for a way around. Move the route, or make it narrower |
| **NPCs float or sink in the form editor** | It shows a flat floor. Look at them in the film instead |
| **Lines and boxes are in the way** | They show only while the crowd is selected, and never in an exported video. `F8` hides them together with the gizmo |

Still stuck? [Open an issue](https://github.com/krohski2007/BBS-Crowd/issues/new/choose) and attach `latest.log`.
