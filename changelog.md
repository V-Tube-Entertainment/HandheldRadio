## 4.6.0.0

### Added
- Weather and environmental interference. Rain and thunderstorms degrade transmissions, with AM suffering the full penalty and FM shrugging most of it off.
- Sky clearance and altitude affect range: an antenna under open sky transmits further the higher it sits, while one roofed over or buried is penalised.
- Relay towers, which receive on a frequency and rebroadcast at full strength so chained towers extend range.
- Working upgrade modules. Range and clarity modules can now be fitted to radios at the Radiosmithing Station, which gained three module bays and a control for choosing which kind of upgrade a module becomes.
- Rechargeable batteries for handheld transceivers. Charge is spent while transmitting and scales with how much is actually being said. Battery modules raise capacity, solar modules recharge in daylight, and redstone dust in a Radiosmithing Station bay tops a set up.
- An audio loader block that broadcasts a music disc over a frequency.
- Dish arrays: a controller surrounded by a 3x3, 5x5 or 7x7 square of dish panels becomes one large dish that both receives and transmits, with enormous reach where it points and almost none anywhere else.
- Create contraptions can carry dish arrays while they stay on the air. The aim follows the movement, wires stay connected, and the array holds together without glue.
- With Create installed, dish arrays are made from its parts, can be picked up with its wrench, and show their details through Engineer's Goggles.
- Tracking bearings, which turn and tilt a dish array to follow another radio, a place or a distress beacon. They make up for the vehicle they are on turning beneath them.
- A signal meter that shows the strength, distance and losses of a signal, and links tracking bearings to their target.
- Receivers, dish arrays and tracking bearings give their signal strength to comparators, and with Create also to display links along with their frequency.
- Cipher keys. A locked radio is only understood by radios locked with the same key, and is static to everyone else.
- Distress beacons, which repeat a call for help while they are switched on.
- Announcers, which record a message and play it over their wires when powered or when a train arrives at the Create station beside them.
- Intercoms, which connect everyone aboard the same train, ship or contraption and nobody else.

### Changed
- New textures and models for every block, item and menu except the Spuddie Talkie, in the style of Create: cast brass, copper and zinc frames, dark wood, and amber displays.
- A new logo, which now also shows in the mod list.
- A transmission now reaches every receiver at the strength meant for it. Each one used to get what was left of the signal after it had reached the one before, so those further down the list heard less than they should have.
- Renamed the mod from Simple Radio to Handheld Radio. The mod id is now `handheldradio` and the Java package is `com.envarcade.handheldradio`. Blocks, items and configs from worlds that used the `simpleradio` id do not carry over, and resource packs, datapacks and addons need updating to the new id.

### Removed
- Fabric support, for now. Create is not available there for this version of Minecraft.

### Compatibility
- Create: Cosmonautics. Radios reach between the overworld, the moon and ships in space, and the real distance between them decides how well. Ordinary radios are too weak for the moon, but dish arrays pointed at the sky on both ends get there. Other dimensions, like the Nether, stay out of reach unless `crossDimensional` is turned on.
- Etched. Records can now be identified and broadcast over a frequency, and streamed back on the receiving end. This was previously stubbed out.
- Create: Loconautics. Its train cars are Sable sub-levels, so radios on trains work the way they do on any other vehicle.

### Fixed
- Voices were slowed down over handheld radios, which received everything twice. The same happened to a voice that arrived both directly and through a relay, and to several people sharing a microphone.
- Hearing yourself over the radio, from someone else's radio, a speaker or a second radio of your own.
- Only one of the radios in the same inventory could pick up what was said.
- Voices could break up when the server hesitated for a moment.
- Relay towers only passed a signal on as far as what was left of it would have reached, rather than at full strength.
- On a dedicated server, players were not told which items are catalysts, so powered blocks looked as if they had none.
- Radios that were the only one on their frequency went deaf when they became part of a vehicle, until they were retuned or reloaded.
- Microphones and carried radios on a Sable, Create Aeronautics or Create: Loconautics vehicle did not pick up voices or sounds made aboard it.
- Wires stayed behind when a vehicle left, and disconnected once that area unloaded.
- Assembling a vehicle with a disc in an audio loader dropped a second copy of the disc.
- Removing the catalyst from an audio loader did not stop the disc it was broadcasting.
- Blocks beside or beneath an audio loader were see-through.
- Opening a Radiosmithing Station that held a radio straight from a hopper or machine disconnected the player.
- Radios on Sable and Create Aeronautics sub-levels. Antenna scanning, sound playback, activity updates and wire routing all read the projected position where they needed the block's real one, which broke ranges and could silence blocks entirely on an assembled vehicle.
- Handheld radios carried on a sub-level reported their raw plot-grid position instead of a world one.
- Speaker audio channels were created half a block off before the first tick corrected them.
