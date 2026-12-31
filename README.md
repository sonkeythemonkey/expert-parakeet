# Sonion Client

A Fabric utility client for Minecraft **1.21.11**, **26.1** and **26.2**. No Fabric API needed.

Press **Right Shift** in a world to open the menu. Click a module to see its settings, click its
switch (or right-click the row) to turn it on. Type to search. Settings are saved in `config/sonion.json`.

## Modules
| Module | What it does |
|---|---|
| AutoClicker | Left and/or right clicking, 1-20 CPS with randomness, optionally only while held. |
| NoFall | Reports you as on the ground while falling. |
| Freecam | Camera flies while you stay put. Switches off if you take damage. |
| AutoBreed / AutoShear | Uses food or shears from your hotbar on animals in reach, then switches back. |
| Module Distribution | Right-click a machine with your Wrench; the chosen card is shift-clicked into it. |
| AntiView | On a spectator notice: `/roll`, wait for the new world, `/is`. Also `/antiview on/off`. |

### Module cards
Cards are found by item name, so the active name must be part of the item's name. If a card on the
server is called something else (for example a range upgrade), add that exact name in the menu.
For Speed cards you can add `Speed Module IV` to pick one level.

### Player filter
Add names under **Filtered players** on the AntiView page, or use `/antiview filter add <name>`,
`/antiview filter remove <name>` and `/antiview filter list`. A filtered player's view does not trigger `/roll`;
anyone else's does.

This needs the server to say who is viewing: the name must appear under `Spectators` in the sidebar or in a
"started viewing you" message. If only a number is shown, every viewer counts as a stranger and it rolls as
usual. With a filter set, it waits a quarter of a second for the name.

**Filter by spectator mode** is an estimate, off by default: it treats a filtered player who is in spectator
mode in the tab list as one of your viewers, even though they may be watching someone else.

**Capture viewer packets** writes `[probe]` lines to `logs/latest.log` when your viewer count rises, showing
the packets that mention other players around that moment. The log can contain chat and player names.

### AntiView detection
| Method | Kind | Notes |
|---|---|---|
| Scoreboard | Confirmed | The sidebar line `Spectators 1` or higher. |
| Server messages | Confirmed | Notices such as `Steve is now spectating you`. The server's exact wording is unknown; edit `chatPattern` in the config if yours differs. |
| Tab list | Estimate | Counts players in spectator mode. They may not be watching you, so it only acts if **Act on estimates** is on. |

Minecraft never tells a client whose camera you are, so a viewer the server does not announce cannot
be detected. Nearby entity tracking is not used: vanilla servers do not send spectators to other players.

## Build the jar
1. Upload everything in this folder to a GitHub repository, including the hidden `.github` folder.
2. Open **Actions** and wait for the run.
3. Download the jar for your version under **Artifacts**.

Locally: Gradle 9.9.4 and JDK 25, then `gradle -p mc-1.21.11 build` (or `mc-26.1`, `mc-26.2`).

## Install
Install Fabric Loader, put the one matching jar in `.minecraft/mods` and remove any old AntiView or
Sonion jar.

## Layout
`common/` holds the modules, event bus, UI and mixins. `compat-*/` holds the few classes that differ
between Minecraft versions. `mc-*/` are the build files.
