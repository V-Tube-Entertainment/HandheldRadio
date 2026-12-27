<div align="center" style="text-align:center;"><img style="width:50%;" src="https://github.com/user-attachments/assets/074c208f-b8d8-472a-97d7-bf026d5638f9"></div>
<br><br>

<div align="center" style="text-align:center;">
<a href="https://www.patreon.com/codinglitch"><img alt="Patreon Badge" src="https://github.com/user-attachments/assets/03a71fc7-a02a-4425-b0bf-5a16a252cfcc"></a>&nbsp;&nbsp;&nbsp;&nbsp;
<a href="https://ko-fi.com/codinglitch"><img alt="Ko-fi Badge" src="https://github.com/user-attachments/assets/9776503f-d44b-4237-a2d7-d0d8670cb5fa"></a>&nbsp;&nbsp;&nbsp;&nbsp;
<a href="https://discord.gg/8zDE5ZTqCj"><img alt="Discord Badge" src="https://github.com/user-attachments/assets/f7e24fc0-101f-41f1-b489-42873aa45e42"></a>
</div>
<br>
<div align="center" style="text-align:center;">
<a href="https://www.gnu.org/licenses/gpl-3.0.en.html"><img alt="Static Badge" src="https://img.shields.io/badge/License-GPLv3-darkred?style=flat-square&labelColor=222222"></a>
<a href="https://github.com/CodinGlitch/SimpleRadio"><img alt="Github Badge" src="https://img.shields.io/badge/SimpleRadio-222222?style=flat-square&logo=github"></a>
</div>

---

# Handheld Radio

Handheld Radio is a fork of [Simple Radio](https://github.com/CodinGlitch/SimpleRadio) by CodinGlitch, licensed under the GNU GPLv3. The links and badges on this page lead to the original project.

## Overview

This mod is a plugin of Simple Voice Chat which adds radio communication over frequencies you can use to communicate with your friends while far away!

## Features
❌ - Unimplemented
✅ - Implemented
❓ - In Progress

| Status | Feature                                                                                                |
|--------|--------------------------------------------------------------------------------------------------------|
| ✅      | Radio item that transmits voice packets                                                                |
| ✅      | Compile audio from nearby players as well                                                              |
| ✅      | Additive transceiving                                                                                  |
| ✅      | Radio block that can listen to frequencies and output audio from it                                    |
| ✅      | Microphone block that transmits audio of every player nearby                                           |
| ✅      | Packet transmission over frequencies instead of groups                                                 |
| ✅      | Radiosmithing Station where the player can customize a radio                                           |
| ✅      | FM and AM transmission with benefits to each one                                                       |
| ✅      | Dynamic audio filters for audio over radio, wherein audio gets less intelligible as it nears the range |
| ❓      | Fully customizable config compatible with cloth config, etc.                                           |
| ✅      | Rechargable battery for transceivers                                                                   |
| ✅      | Radio upgrades that can increase range, improve audio quality, etc.                                    |
| ✅      | Transmitter block that transmits audio in conjunction with an antenna                                  |
| ✅      | Receiver block that can receive audio transmitted by transmitters, requires a speaker                  |
| ✅      | Speaker block that can receive and play audio in conjunction with an receiver                          |
| ✅      | Antennae that can increase transmitting/receiving range of a block                                     |
| ✅      | Weather and environmental interference                                                                 |
| ✅      | Altitude influences interference amount                                                                |
| ✅      | Relay towers                                                                                           |
| ✅      | Audio loader that broadcasts music discs over a frequency                                              |
| ✅      | Tracking bearings, signal meters and signal strength on Create display boards                          |
| ✅      | Cipher keys, distress beacons, station announcers and intercoms                                        |
| ✅      | Multiblock dish arrays that keep working while Create turns them                                       |
| ✅      | Radio between worlds and ships in space with Create: Cosmonautics                                      |
| ❌      | Transmission mapping                                                                                   |

<br>

## Dish arrays

Surround a **Dish Array Controller** with a flat 3x3, 5x5 or 7x7 square of **Dish Panels** and they join into one large dish that receives and transmits in the direction it points. Larger arrays reach further through a narrower beam. The controller needs a catalyst; sneak and right-click it with an empty hand to see its status. Wires connect to the controller, for speakers and microphones alike.

With Create installed, an array moves as one piece without glue and stays on the air while it does, with its wires attached. To aim one, put it on a Mechanical Bearing. By default a bearing puts its structure back down, at a right angle, when it stops. Set it to *Only place when Anchor Destroyed* to have the array hold any angle you stop it at.

A **Tracking Bearing** aims for you. Power it like any other bearing, and it turns the array and tilts its dishes until they face the target, then stays on it while either end moves, whether that is a train, a ship or the other array. Click a radio with a **Signal Meter** to link it, or sneak and click any block to remember that place, then use the meter on the bearing. A bearing without a target turns to the nearest distress beacon calling on the array's frequency.

Arrays are then also made from Create's own parts (copper sheets, andesite alloy, brass casing and electron tubes), can be picked up with a wrench, and show their size, frequency, power and beam width through Engineer's Goggles.

With Create: Cosmonautics, radios also reach other worlds and ships in space, and the real distance between them decides how well. The moon is too far for ordinary radios: use a dish array on both ends, each pointed straight up. Ships in orbit are closer. A Tracking Bearing linked to a radio on another world or ship points up by itself.

<br>

See the [roadmap](https://github.com/CodinGlitch/SimpleRadio/wiki/Roadmap) to find out each features' progress and development priority!

Check the [wiki](https://github.com/CodinGlitch/SimpleRadio/wiki) for more information on the features of the mod!

## Signals and channels

- **Signal Meter**: hold it to see how strong the best signal on its frequency is where you stand, and what is costing it strength. Receivers, dish arrays and tracking bearings also give their signal to comparators, and to Create's display links along with their frequency.
- **Cipher Key**: use a blank key once to cut it. Use it on a radio, or with a handheld radio in your other hand, to lock that radio, and again to unlock it. Only radios locked with the same key understand each other; everyone else hears static. Hold a blank key in your other hand to copy one. Relays pass locked signals on without needing the key.
- **Distress Beacon**: calls SOS on its frequency for as long as it is switched on, by hand or by redstone.
- **Announcer**: right-click to record a message, and again to finish. It plays over its wires, to speakers or to a transmitter, when it gets a redstone signal or when a train pulls into the Create station next to it. Sneak and right-click to try it out. Breaking it erases the message.
- **Intercom**: connects everyone aboard one train, ship or contraption, without a frequency for others to listen in on. Right-click one to switch its microphone on.

## Supported Versions and Mod Loaders

Handheld Radio is for **NeoForge** on Minecraft **1.21.1**. Fabric is not supported for now, as Create is not available there for this version.

<br>

# Related Projects
| Project                                                                                                                                                              | Description                                                                                                                                                                                                          |
|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| ![Simple Create Radios](https://raw.githubusercontent.com/CodinGlitch/SimpleRadio/7e77ba5c8be7256d7e168b9937e9d4df77bb5793/.related/simple_create_radios/icon.png)   | [**Simple Create Radios**](https://modrinth.com/resourcepack/simple-create-radios) [2.0-3.0]<br/>This amazing resource pack aims to make the blocks and items fit aesthetically with the Create mod!                 |
| ![Simple Radio Redone](https://raw.githubusercontent.com/CodinGlitch/SimpleRadio/7e77ba5c8be7256d7e168b9937e9d4df77bb5793/.related/simple_radio_redone/icon.png)     | [**Simple Radio Redone**](https://modrinth.com/resourcepack/simple-radio-redone) [2.0]<br/>Another resource pack which remakes the textures of the mod to give it a fresh look while maintaining the original style! |
| ![Simple Radio Reworked](https://raw.githubusercontent.com/CodinGlitch/SimpleRadio/7e77ba5c8be7256d7e168b9937e9d4df77bb5793/.related/simple_radio_reworked/icon.png) | [**Simple Radio Reworked**](https://modrinth.com/resourcepack/simple-radio-reworked) [2.0]<br/>This resource pack gives a fresh view on the blocks and items to make them look more vanilla-friendly!                |
| ![Simple Frequency](https://raw.githubusercontent.com/CodinGlitch/SimpleRadio/7e77ba5c8be7256d7e168b9937e9d4df77bb5793/.related/simple_frequency/icon.png)           | [**Simple Frequency**](https://modrinth.com/datapack/simple-frequency) [2.0-3.0]<br/>This datapack adds the ability to change the frequency and modulation of various Simple Radio items by using a simple command!  |