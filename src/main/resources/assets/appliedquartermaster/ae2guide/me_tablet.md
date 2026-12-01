---
navigation:
  parent: applied_quartermaster.md
  title: ME Tablet
  icon: appliedquartermaster:me_tablet
  position: 10
item_ids:
- appliedquartermaster:me_tablet
---

# ME Tablet

<ItemImage id="appliedquartermaster:me_tablet" scale="4" />

The ME Tablet runs your network from anywhere in range. It works like a small tablet: right-click to open it on its
**home screen**, click an app (or press its number key) to open it, and use the dock at the bottom to switch apps.
The strip on top shows whether the network is reached, the in-game day and time, the battery, and a **bell** that
lists alerts: devices without a channel or power, items running out, low energy and full cells. The home screen also
shows storage, energy and crafting at a glance.

## Apps

* **Wireless Terminal**: the network's items in the tablet's own grid (see below). The button at the top right opens
  the real AE2 terminal inside the tablet's frame; press **Esc** or the **Tablet** button at its top to come back.
  Terminals from other addons open their own screen straight away.
* **Network**: every AE2 device on the network by kind, a 3D **Map**, and a **Statistics** view (see below).
* **Farms**: every Farm Controller with an on/off switch; open one to switch each redstone plate and set its strength.
* **Library**, **Armory** and **Tools**: appear while their block is on the linked network. Tools has **loadouts**.
* **Settings**: terminal modules, range upgrades, the battery and which alerts the bell shows.

Apps that are not there yet are shown dimmed on the home screen. Right-click an app (on the home screen or in the
dock) to pin it: the tablet then opens straight on that app. Sneak and right-click to open the home screen instead.

## Modules

Open **Settings** and put a wireless terminal in a module slot: an <ItemLink id="ae2:wireless_terminal" />, a
<ItemLink id="ae2:wireless_crafting_terminal" />, or a wireless terminal from another addon (AE2WTLib's, AdvancedAE's
and others).

The tablet reaches the network the terminal module is linked to, through a powered
<ItemLink id="ae2:wireless_access_point" /> in range. Link the terminal first, as you normally would. Out of range,
the tablet says so and offers a shortcut to Settings.

The two upgrade slots take range upgrades: each <ItemLink id="ae2:wireless_booster" /> adds the access point's range
again. With AEInfinityBooster installed, its Infinity Range Booster removes the range limit in the access point's
dimension and its Dimension Card works from any dimension.

## Wireless Terminal

Every item on the network, most first. Sort by amount, name or mod, show only **Craftable** items, and search by name
(start with **@** to search by mod). Click an item to see it on the right: take 1 or a stack, or pick an amount and
**Craft** it with your patterns and crafting CPUs. Below that you see what each CPU is crafting and how long it has
left. Shift-click an item to take a stack, right-click to take one, and shift-click items in your Pockets to store them.

## Network map

The **Map** view draws the network's blocks in this dimension in 3D, with their own icons. Drag to move, scroll or use
the minus and plus buttons to zoom, and the arrow buttons to turn it. Devices with a problem get a red mark; click any block to
light it up in the world.

## Network statistics

The Statistics view shows storage used in drives and ME Chests, item types, items and fluids stored, energy, and which
mods the stored items come from. **Falling stock** lists items whose amount went down over the last 10 minutes, hour
or day, by how much, and roughly when each runs out at that rate. The tablet starts noting stock the first time it
reaches a network, every 10 minutes, so this list fills in over time. Nothing is saved to disk.

## Tools: loadouts and quick swap

The Tools app opens on **Loadouts**: saved hotbars. Click **New loadout from my hotbar** to save yours, then **Equip**
it any time: each slot gets its tool from your ME Tool Racks and ME Armories, and anything else (torches, food, blocks)
from ME storage. What was in those slots goes back home. Right-click a loadout to rename it.

A tool you take with the tablet keeps its spot on the rack ("with you"), and goes back there when you store it or
click **Return all**. **Rack** shows the Tool Racks' slots as before.

Set a key for **Quick swap tools**: hold it, point at a tool and let go to put it in your hand. What you held goes home.
Loadouts are there too.

## Storage apps

* Click an item to pick it up (it swaps with the item you hold); shift-click to move it to your inventory.
* Shift-click an item in your **Pockets** (your hotbar, above the dock; **Show all** for the rest) to store it on the network.
* The buttons in the app bar sort, show or hide free spots, and switch between Large, Medium and Small views.

## Opening it from anywhere

Set a key for **Open ME Tablet** (and **Quick swap tools**) under Options, Controls, Key Binds. It opens the tablet wherever you carry it: in your
hand, in your inventory, or worn in a Curios **curio** slot when Curios is installed. Sneak while pressing it to open
the home screen.

<RecipeFor id="appliedquartermaster:me_tablet" />
