# Applied Quartermaster

An addon for [Applied Energistics 2](https://github.com/AppliedEnergistics/Applied-Energistics-2) that puts your whole ME
network in your hands. The **ME Tablet** is a handheld tablet with an app for each part of your base, and four blocks give
your guide books, weapons, tools and farms a home on the network.

> **Status: beta.** Built for **All the Mods 11** (Minecraft 26.1.2, NeoForge). Every screenshot below is real: the mod's
> automated self-test took them in game. Feedback and bug reports are welcome in [Issues](../../issues).

![A small base: Farm Controller, AE2 controller, two ME Libraries with two merged ME Armories on top, and an ME Tool Rack](docs/screenshots/overview.png)

| Block or item | What it does |
| --- | --- |
| **ME Tablet** | Handheld tablet: opens your AE2 terminals, shows your network's devices and statistics, and has an app for each kind of storage block on your network |
| **ME Library** | Holds 8 guide books; read them from the tablet |
| **ME Armory** | Holds 8 weapons and mining tools |
| **ME Tool Rack** | Holds 8 utility tools (wrenches, memory cards, network tools…) |
| **ME Farm Controller** | One per farm; connects the farm's own cables to your network |
| **ME Redstone Plate** | Cable part that switches a machine on and off with redstone |

## Contents

1. [Getting started](#getting-started)
2. [The ME Tablet](#the-me-tablet)
3. [ME Library](#me-library)
4. [ME Armory and ME Tool Rack](#me-armory-and-me-tool-rack)
5. [Farm automation](#farm-automation)
6. [Recipes](#recipes)
7. [In-game guide](#in-game-guide)
8. [Troubleshooting](#troubleshooting)
9. [Other AE2 addons](#other-ae2-addons)
10. [Requirements, download and building](#requirements)

## Getting started

1. **Craft an ME Tablet** ([recipe](#recipes)).
2. **Link a wireless terminal** to your network the normal AE2 way: put an AE2 *Wireless Terminal* (or *Wireless
   Crafting Terminal*, or an AE2WTLib universal terminal) in a *Wireless Access Point*.
3. **Right-click the tablet.** It opens on its home screen. Open **Settings** and put the linked terminal in a module
   slot: an app with the terminal's icon appears on the home screen and in the dock.
4. **Place your storage blocks** (ME Library, ME Armory, ME Tool Rack, ME Farm Controller) on that network. As soon as one
   is on the network, its app lights up on the tablet.

The tablet reaches the network through a powered Wireless Access Point in range, exactly like the terminal itself. Add
Wireless Boosters to the tablet for more range (see [Upgrades and battery](#upgrades-and-battery)).

## The ME Tablet

### Holding it

With your off hand empty, you hold the tablet in **both hands**, like a map, and it tilts up as you look down at it. With
something in your off hand, you hold it in one hand. Other players see you holding it up to read. In inventories it keeps
its flat icon.

<p>
<img src="docs/screenshots/tablet_two_hands.png" alt="The tablet held in both hands in first person" width="560">
<img src="docs/screenshots/tablet_third_person.png" alt="The tablet held in third person" width="300">
</p>

### Opening it

- **Right-click:** opens the *pinned* app (see below). With nothing pinned, it opens the home screen.
- **Sneak + right-click:** always opens the home screen.
- **Open ME Tablet key:** opens the tablet from anywhere you carry it: your hand, your inventory or a Curios slot. It
  behaves like right-click (sneak for the home screen). It has no key by default, like AE2's terminal keys: set one
  under *Options → Controls → Key Binds → Applied Quartermaster*.
- **Quick swap tools key:** see [Tools app](#tools-app-loadouts-and-quick-swap).
- **Esc** closes the tablet. In an AE2 terminal opened from the tablet, **Esc goes back to the tablet** instead.

### Home screen and dock

The tablet is a dark panel in a frame of AE2's sky stone. The strip along the top shows whether it reaches your network,
the in-game day and time, the battery, and the **alerts bell**. The home screen shows three gauges (storage used,
energy, busy crafting CPUs; click one for Statistics) and one app for each part of your base. The **dock** at the
bottom switches between apps from anywhere, and **number keys 1 to 9** open the apps in the order they are numbered on
the home screen.

![The tablet's home screen](docs/screenshots/tablet_home.png)

| App | What it does |
| --- | --- |
| **Wireless Terminal** (one per module) | The network's items in the tablet's own grid: take, store and craft. AE2's own terminal is one click away |
| **Network** | Every device on the network, a 3D map of it, and network statistics |
| **Farms** | Switch farms and their redstone plates on and off |
| **Library**, **Armory** | What is stored in those blocks across the network |
| **Tools** | Loadouts (saved hotbars you equip in one click) and the Tool Racks |
| **Settings** | Terminal modules, range upgrades, battery and which alerts you get |

Apps whose block isn't on the network yet are dimmed. **Right-click** an app (on the home screen or in the dock) to
**pin** it: the tablet then opens straight on that app, and the app gets a purple bar. Right-click it again to unpin.

Storage apps, the Wireless Terminal and Settings show your hotbar as **Pockets** above the dock; **Show all** opens the rest of your
inventory. Move items both ways without closing the tablet.

### Alerts

The bell counts things that need you, and clicking it lists them. Click an alert to go where you fix it:

* a device with **no channel** or **no power** (farm blocks are left out: a farm being off is your choice),
* an item that **runs out** within two hours at the last hour's rate, or has run out,
* **energy** below 20%, and **full storage cells**,
* optionally, a **farm that loses its channel** (off by default).

Turn each kind on or off under **Alerts** in Settings. The choice is saved on the tablet.

The Network app's icon shows how many devices have a problem.

![The alerts list](docs/screenshots/tablet_alerts.png)

### Wearing it (Curios)

With [Curios API](https://modrinth.com/mod/curios) installed, the tablet fits in the **curio** slot, the same slot
AE2WTLib's terminals use. The mod adds one curio slot to players for it. Worn there, it does everything it does in your
hand: open it with the **Open ME Tablet** key, and its terminals and apps all work, with module changes saved back to the
worn tablet.

![The ME Tablet worn in the curio slot](docs/screenshots/tablet_curios.png)

### Settings

Open the **Settings** app (the gear).

![Settings: a Wireless Terminal module, two Wireless Boosters and the battery](docs/screenshots/tablet_modules.png)

- **Module slots (4):** each terminal you put here gets its own app. AE2's Wireless Terminal and Wireless Crafting
  Terminal open in the tablet's own grid (see [Wireless Terminal app](#wireless-terminal-app)); terminals from other
  addons open their own screen. Either way the **real AE2 terminal** is there, inside the tablet's frame: the **Tablet**
  button in its status bar (or Esc) takes you back. The terminal's settings, power and crafting grid are saved back
  into the module.
- **Pin:** click the small pin on a module to make its terminal the app that opens first.

#### Upgrades and battery

- **Upgrades (2 slots):** each AE2 **Wireless Booster** adds the access point's range again (up to 4 per slot), so two
  boosters triple it. With [AEInfinityBooster](https://modrinth.com/mod/aeinfinitybooster), its **Infinity Range
  Booster** removes the range limit in the access point's dimension, and its **Dimension Card** works from any dimension.
- **Battery:** the charge of your terminal module. Charge the terminal in an AE2 Charger as usual.

![The AE2 Wireless Terminal opened from the tablet, in the tablet's frame](docs/screenshots/terminal_from_tablet.png)

When the tablet can't reach the network (no module, terminal not linked, or out of range) its apps say so, with a
shortcut to Settings:

![Out of reach of the network](docs/screenshots/tablet_no_network.png)

### Wireless Terminal app

The terminal app uses the whole tablet screen: the network's items on the left, the item you picked on the right.

![The Wireless Terminal app crafting two Blocks of Iron on CPU 1](docs/screenshots/tablet_terminal.png)

* Items are listed most first. **Amount**, **Name** and **Mod** sort them; **Craftable** shows only items your
  patterns can make (those that are not stored say *Craft*). The search box filters by name, or by mod when you start
  with **@**. The header counts the item types.
* **Click** an item to see it on the right: how many are stored and which mod it is from, **Take 1** and **Take 64**
  (into your inventory), and, when a pattern makes it, an amount and **Craft**. The tablet works out the crafting plan
  with AE2 and starts it on a free crafting CPU, or tells you what is missing.
* **Shift-click** an item to take a stack, **right-click** to take one. Click the grid while holding an item, or
  shift-click items in your Pockets, to store them.
* **Crafting** lists your crafting CPUs: what each one is making, how far along it is and about how long is left.
* The button at the top right opens **AE2's own terminal** for everything else (fluids, pattern access, its settings).

The list shows up to 2,000 item types, most first; the rest are reached through search in AE2's terminal.

### Storage apps: Library, Armory and Tools

Each app shows everything stored in that kind of block across your whole network.

![The Armory app, Large view](docs/screenshots/tab_armory_large.png)

| Action | What happens |
| --- | --- |
| **Click** an item | Picks it up onto your cursor. If you are already holding an item, the two swap. |
| **Shift-click** an item | Moves it into your inventory. |
| **Click** a book (Library app) | Opens the book to read. Right-click picks it up instead. |
| **Shift-click** an item in your Pockets | Stores it in the first free spot on the network. |
| **Click an empty box** while holding an item | Stores the held item. |
| **Scroll** | Scrolls the list. |
| **Search** box | Filters by name. Right-click the box to clear it. |

Taking a tool with the tablet keeps its spot: the empty box is saved for it, and the tool goes back there when you store
it (see [Tools app](#tools-app-loadouts-and-quick-swap)). Only real free spots are drawn as boxes: two Armories holding 7 items show 9 empty boxes. The counter in the header
(`7 / 16`) shows used and total spots.

**Buttons in the app bar:**

- **Sort:** storage order, A–Z or Z–A.
- **Filter:** show or hide the free spots.
- **View size:** Large (big icons with names), Medium or Small (AE2 size). Each app remembers its own size.

<p>
<img src="docs/screenshots/tab_armory_medium.png" alt="Medium view" width="49%">
<img src="docs/screenshots/tab_armory_small.png" alt="Small view" width="49%">
</p>

### Tools app: loadouts and quick swap

The Tools app opens on **Loadouts**; **Rack** at the top switches to the Tool Racks' slots, like the other storage apps.

![The Tools app's Loadouts view, after equipping Mining](docs/screenshots/tools_loadouts.png)

* **Loadouts** are saved hotbars, kept on the tablet (up to 6). **New loadout from my hotbar** saves the hotbar you
  have now. Click a loadout to see its slots at the bottom; right-click it to rename it.
* **Equip** fills those hotbar slots: tools come from your ME Tool Racks and ME Armories, everything else (torches, food,
  blocks) from ME storage, topped up to the saved amount. Whatever was in those slots goes back home first. Slots the
  loadout leaves empty are not touched, and the tablet never moves itself. A tick marks slots that already match.
* **Save my hotbar** replaces the loadout with your hotbar now; **Delete** removes it (no items move).
* **On the rack** shows the tools on your Tool Racks and Armories. Click one to take it. A tool you took with the tablet
  leaves a dashed box behind ("with you"): its spot is kept, and it goes back there when you store it.
* **Return all** puts every tool you are carrying that has a kept spot back in it.

**Quick swap.** Set a key for **Quick swap tools** under *Options → Controls → Key Binds → Applied Quartermaster*. Hold
it, point at a tool from the racks and let go: the tool goes into your hand, and what you were holding goes home (back
to its spot, a rack that takes it, or ME storage). Your loadouts are under the ring too. It works wherever the tablet
reaches the network, without opening it.

![Quick swap](docs/screenshots/quick_swap.png)

### Farms app

See [Farm automation](#farm-automation).

### Network app: Devices

The **Network** app is always there while the tablet reaches a network. Its **Devices** view lists every AE2 device on
the network, grouped by kind, much like AE2's Network Status screen, but you can look inside each group and find the
blocks.

![The Network app's Devices view](docs/screenshots/tab_devices.png)

* Each kind shows its icon, how many there are, and a status light: green when all are working, red when any are
  offline (the count of offline ones is shown).
* Click a kind to list each device of it: its position (and dimension when not the Overworld), a state light
  (**Active**, **No channel**, **No power** or **Starting**), the channels it carries and its power use in AE/t.
  Hover a row for full details.

![One kind's devices](docs/screenshots/tab_devices_list.png)

* When some devices have a problem, a red chip in the app bar (**Show 2 problems**) lists only those; click it again
  to show all.
* Devices in another dimension can't be located from here: their **Copy position** button copies `x y z` to the
  clipboard instead.
* Click a row (or its **Locate** button) to find the device: the tablet tells you its distance and direction, and a
  beam of light rises from it for 10 seconds.
* The sort button orders the list by position, problems first or problems last (A–Z or Z–A for kinds).
  The search box filters by name or position. **<** goes back to the kinds.

![Locating a device](docs/screenshots/devices_locate.png)

### Network app: Map

**Map** draws the network in 3D: every block of it in your dimension, with the blocks' own icons and cables between
them, so you see your base's network as it is built.

![The Network app's Map view](docs/screenshots/network_map.png)

* **Drag** to move, **scroll** (or **-** and **+**) to zoom, **<** and **>** to turn it a quarter turn.
* Devices without a channel or power get a red mark. Hover a block for its name, position and state; **click** it to
  light it up in the world, like Locate.
* Large networks show the 4,000 blocks closest to the middle (the map says how many it leaves out).

### Network app: Statistics

Switch to **Statistics** at the top of the Network app.

![Network statistics with falling stock](docs/screenshots/network_statistics.png)

* **Storage used:** bytes used and free in the cells of your ME Drives and ME Chests.
* **Item types:** types stored and how many more the cells can take.
* **Items stored:** the total count, the number of cells and the fluids stored.
* **Energy:** stored AE, and whether the controller is online with how many channels are in use.
* **Items by mod:** which mods the stored items come from, largest first.
* **Falling stock:** items whose amount went down compared with **10 minutes**, **1 hour** or **1 day** ago: by how
  much, how many are left and roughly when they run out at that rate. Rows that run out within two hours are red.

The tablet starts noting a network's stock the first time it reaches it, then every 10 minutes (one pass over AE2's own
item list, kept in memory only, not saved). Until enough time has passed, the list says how far back it can compare.
The view updates every 5 seconds while open and costs nothing while closed.

## ME Library

Each ME Library holds **8 guide books** and uses **1 channel**. Libraries that touch pass the network along, so a row of
libraries needs only one cable (up to 8 on a normal cable). The shelves on the sides show how many books are inside, and
the lights glow only while the block has power and a channel.

![The Library app](docs/screenshots/tab_library.png)

- **Accepted:** guide books from any mod (Patchouli, Modonomicon, GuideME and others), written books and books and quills.
  Items whose name says book, guide, manual, journal, codex, lexicon and so on are accepted too.
- **Not accepted:** blank books, enchanted books and Apothic Enchanting's tomes.
- **Reading:** click a book in the Library app. Written books open right away; guide books open as if you had
  right-clicked them.
- **Right-click the block** to open its own 8 slots:

![The ME Library's own screen](docs/screenshots/library_block_screen.png)

Pack makers can add or block items with the item tags `appliedquartermaster:library_books` and
`appliedquartermaster:library_blocked`.

## ME Armory and ME Tool Rack

- **ME Armory:** 8 weapons and mining tools (swords, axes, pickaxes, shovels, hoes, bows, crossbows, tridents, maces,
  shields, and anything with a tool or weapon component).
- **ME Tool Rack:** 8 utility tools: wrenches, memory cards, network tools and any other single item that is not armour or
  food.
- Each uses **1 channel**. Place several **side by side or stacked, facing the same way**, and their frames merge into
  one cabinet.
- Blocks face you when you place them. Their lights glow only with power and a channel.

![The Tools app](docs/screenshots/tab_tools.png)

Pack makers can extend them with the item tags `appliedquartermaster:armory_items` and
`appliedquartermaster:tool_rack_items`.

## Farm automation

Switch your farms on and off from anywhere.

![A Farm Controller with its farm cable: the top plate is on and lights the lamp; the west plate is off (red ring)](docs/screenshots/farm_in_world.png)

### 1. Place an ME Farm Controller

Seen from the front (the switchboard face):

- the cyan **network ports** on the **back and left** connect to your main ME network and use **1 channel**;
- the red **farm port** on the **right** takes the farm's own cables.

Keep the farm's cables apart from your main network cables. Name the controller in an anvil (or from the tablet) to name
the farm. Right-click it with an empty hand to see the farm's status; sneak-right-click clears its icon.

### 2. Put ME Redstone Plates on the farm cables

Run cables from the farm port to your machines and place **ME Redstone Plates** on them, facing the block you want to
power, the same way you place a P2P tunnel. Up to 6 plates fit around one cable.

- **Green ring:** on. **Red ring:** off. **Dark:** the farm's controller is offline (no power or channel).
- When on, a plate powers the block it faces with a signal of **1 to 15**.
- **Right-click** a plate to switch it. **Sneak-right-click** changes its strength.

### 3. Control farms from the tablet

The **Farms** app lights up when a Farm Controller is on your network.

<p>
<img src="docs/screenshots/tab_automation_farms.png" alt="The farm list" width="49%">
<img src="docs/screenshots/tab_automation_plates.png" alt="Inside a farm: its plates" width="49%">
</p>

| Where | Action | What happens |
| --- | --- | --- |
| Farm list | Click a farm | Opens it to show its plates |
| Farm list | Click a farm's switch | Switches all its plates on or off |
| Inside a farm | Click a plate's switch | Switches it on or off |
| Inside a farm | Click the strength bar, or scroll over a plate | Sets its signal strength (1 to 15) |
| Inside a farm | Click the pencil | Renames the plate |
| Inside a farm | **All on** / **All off** | Switches every plate of the farm |
| Inside a farm | **<** | Goes back to the farm list |
| Anywhere | Right-click a farm or plate | Renames it |
| Anywhere | Click while holding any item | Uses that item as the icon (the item is not used up) |
| Anywhere | Sneak-right-click | Clears the icon |
| With JEI | Drag an item from JEI onto a farm or plate | Uses it as the icon |

Each farm has a **status light**: green when running, red when everything is off or the farm is offline. Plates without
their own icon show their light ring in its current colour. New plates are named after the side they face ("Top plate",
"West plate").

## Recipes

Everything is crafted from AE2 parts.

![Recipes for all six items, from the in-game guide](docs/screenshots/recipes.png)

| Item | Main ingredients |
| --- | --- |
| ME Tablet | Wireless receiver, logic and engineering processors, energy cell, quartz glass, iron |
| ME Library | Bookshelves, engineering processor, fluix glass cable, iron |
| ME Armory | Iron sword, shield, engineering processor, fluix glass cable, iron |
| ME Tool Rack | Certus quartz wrench, iron bars, engineering processor, fluix glass cable, iron |
| ME Farm Controller | Repeater, comparator, logic processor, fluix glass cable, iron |
| ME Redstone Plate (×2) | Fluix crystal, redstone torch, iron |

## In-game guide

The mod adds an **Applied Quartermaster** section to AE2's guide, with pages for the tablet, each block, farm automation
and all recipes. Hold **G** (the guide key) over any of the mod's items to jump to its page.

![The Applied Quartermaster section in AE2's guide](docs/screenshots/guide_index.png)

## Troubleshooting

| What you see | Fix |
| --- | --- |
| *No terminal module* | Put a wireless terminal in a module slot in Settings. |
| *Terminal not linked* | Link the terminal in a Wireless Access Point, then put it back in the tablet. |
| *Out of range* | Get closer to a powered Wireless Access Point, or add Wireless Boosters to the tablet. |
| *No ME Library (Armory, Tool Rack, Farm Controller) on this network* | Place one on the network the terminal is linked to. |
| A block's lights are off | The block has no power or no channel. A normal cable carries 8 channels. |
| Plates are dark | The Farm Controller is offline: check that its network port has power and a channel. |

## Other AE2 addons

Applied Quartermaster doesn't need any other addon, and doesn't change how they work. Where they meet the tablet:

- **Terminals:** any wireless terminal built on AE2's goes in a module slot and opens its own screen from the tablet,
  including AE2WTLib's (pattern access, pattern encoding, universal) and AdvancedAE's Wireless Quantum Crafter Terminal.
- **Curios:** wear the tablet in the curio slot and open it with the Open ME Tablet key (see
  [Wearing it](#wearing-it-curios)).
- **Range upgrades:** AE2's Wireless Booster, and AEInfinityBooster's Infinity Range Booster and Dimension Card.
- **Network app:** every addon machine on the network shows up with its own icon, state, channels and power.
  Multiblock parts (crafting units, AdvancedAE's quantum computer) appear once the multiblock is built, as in AE2.
- **Storage blocks:** addon weapons and tools go in the ME Armory, and addon tools (for example the ME Placement Tools)
  in the ME Tool Rack.

Tested in the game with the NeoForge 26.1.2 builds of these addons, each on its own and all together:

| Addon | Tested version | What was checked |
| --- | --- | --- |
| AE2 Wireless Terminals (AE2WTLib) | 26.1.1-beta | Its terminals in module slots; the Pattern Access Terminal opens from the tablet and Esc returns to it |
| AdvancedAE | 26.1.7 | Its wireless terminal in a module slot; its machines in the Network app |
| AEInfinityBooster | 26.1.2-1.0.0.57 | Both cards fit the upgrade slots and set unlimited range (same dimension, or any dimension) |
| AE2 Lightning Tech | 1.0.1alpha | Its machines in the Network app; its tool in the Tool Rack |
| AE2 Crystal Science | 26.1.2-1.1.12 | Its machines in the Network app; its swords and tools in the Armory |
| ME Placement Tool | 2.1.3-beta1 | Its three tools in the Tool Rack |
| Bigger AE2 | 26.1.2.1 | Loads alongside; no overlap |
| AE2 OMNI Cells | 1.1.7 | Loads alongside; no overlap |
| AE2 Import Export Card | 26.1.2-2.3.1 | Loads alongside; no overlap |
| AE2 Toggleable View Cell | 26.1-1.0.1 | Loads alongside; no overlap |
| Myotus Lib | 26.1.2-26.0.0 | Loads alongside; no overlap |

AE2 Lightning Tech shows a "Warning while loading mods" screen at start-up about its own code; click
**Proceed to main menu** and it works normally. That warning comes from Lightning Tech, not this mod.

### For modpack makers

Which items fit where is set by item tags, so other addons can be added with a datapack or KubeJS:

| Tag | Used for |
| --- | --- |
| `appliedquartermaster:tablet_range_boosters` | Upgrade slot: each one adds the access point's range again |
| `appliedquartermaster:tablet_infinite_range` | Upgrade slot: no range limit in the access point's dimension |
| `appliedquartermaster:tablet_any_dimension` | Upgrade slot: no range limit, from any dimension |
| `appliedquartermaster:library_books` / `library_blocked` | Extra books for the ME Library, or books it must refuse |
| `appliedquartermaster:armory_items` | Extra items for the ME Armory |
| `appliedquartermaster:tool_rack_items` | Extra items for the ME Tool Rack |

## Requirements

| | Version |
| --- | --- |
| Minecraft | 26.1.2 |
| NeoForge | 26.1.2.107 or newer |
| Applied Energistics 2 | 26.1.8-alpha or newer |
| AE2 Wireless Terminals (AE2WTLib) | Optional: more wireless terminals for the module slots |
| AEInfinityBooster | Optional: unlimited range and cross-dimension cards for the upgrade slots |
| Curios API | Optional: wear the tablet in a curio slot (15.0.0+26.1.2 or newer) |
| JEI | Optional: drag items onto farms and plates to set their icons |

## Download

Every push builds the mod on GitHub: open the **Actions** tab, pick the latest run and download the
`appliedquartermaster-jar` file. Tagged versions (for example `v0.1.0`) appear under **Releases** with the jar attached.

## Building it yourself

You need **Java 25**.

```
git clone https://github.com/MoosaSharwaan/Applied_Quartermaster.git
cd Applied_Quartermaster
./gradlew build        # Windows: gradlew.bat build
```

The jar appears in `build/libs/`. Put it in your mods folder next to AE2.

### Development self-test

`./gradlew runSelftest` starts the game, builds a small test network in the singleplayer world `aqtest` (create it
first; a superflat world works best) and opens every tablet app (at GUI scales 4, 3 and 2) and guide page. It checks storing, taking, recipes and
redstone output, saves screenshots to `run/screenshots/aq_*.png` and quits. It is switched off in normal play. The
screenshots in this README come from it.

### Performance benchmark

`./gradlew runPerftest` builds small (64-block) and huge (4,096-block) networks out of AE2, AdvancedAE (if installed)
and Applied Quartermaster blocks, plus 50 farms with 300 Redstone Plates, and measures the server's tick time with each.
Then it opens the tablet on a huge network in every app, including Statistics with one of every item in the game
stored, and measures the time spent refreshing it. Results are logged as
`PERF` lines.

Last results: the mod's blocks cost the same as AE2's own blocks (no measurable difference, even at 4,096 blocks), and
the plates and farm controllers cost nothing measurable. With the tablet open on a 4,100-device network, its refresh
takes about 3 ms once a second, in any app. Statistics on a network holding all 1,876 items in the game take about 2 ms
every 5 seconds, only while that view is open; the stock note taken every 10 minutes takes about 0.5 ms. On that network,
holding every item, the Wireless Terminal app averages about 2.6 ms per refresh (a full pass over the items every
2 seconds), the Map about 2.4 ms and Tools under 1 ms.

## Credits and licence

Code and art by MoosaSharwaan. Early design mockups are kept in [`docs/design`](docs/design).
Licensed under the [GNU LGPL v3](LICENSE), the same licence as AE2.
