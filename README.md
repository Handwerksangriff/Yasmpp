# Yet Another Survival Multiplayer Plugin

### Dependencies
- Java 25
- Paper 26.3 
- [AstraLib](https://github.com/UnknownCityMC/AstraLib) v0.10.0
- DiscordSRV
- PlayerAnalytics (Optional)
- PlaceholderAPI (Optional)

### How to build from source
- Clone the source code to a local folder on your computer
- Navigate to the plugins root directory
- Run `gradlew shadowJar` or `./gradlew shadowJar`, depending on your operating system.

### Adds following features:
- Spawn-Elytra (Works in a configurable radius around the spawn)
- Playtime statistics powered by [PlayerAnalytics](https://github.com/UnknownCityMC/PlayerAnalytics)
- Lock the Nether by requiring your players to complete a Nether portal holgram that can be fully customized and positioned where you want
- Player homes with a server-wide home limit that global goals can raise
- Global goal paths all players work on together (e.g. mine 100.000 stone, then kill 50 Endermen) that unlock features like homes, recipes or item drops at the spawn mailbox
- Open every crafting table (Craftingtable, Smithingtable,and Ender-Chest and so on and so on) without placing (Sneak + right click)
- Disable explosion block damage for Creepers and/or TNT. It's your choice!
- Lock End access for a joint event
- Teleport to spawn and player specific homes with a customizable cooldown (Title, Chat, Sound)
- Restart your server with a countdown and tell your players about the reason (Title, Chat, Sound)
- Change (almost) every plugin setting in-game ober commands
- Customize join and quit messages including chat format

#### Every message is completely customizable through the `lang/de_DE.yml` file using modern formatting thanks to [MiniMessage](https://docs.advntr.dev/minimessage/index.html)


### Commands

- **`/spawn`**
  - **Permission:** `yasmpp.command.spawn`
  - **Description:** Teleports you to the spawn location with a cooldown countdown (`spawn-cooldown` game setting). Locked until the `spawn-enabled` game setting is set, usually by a global goal.
- **`/setspawn`**
  - **Permission:** `yasmpp.command.setspawn`
  - **Description:** Sets your current location as the server spawn location.
- **`/home <homeName>`**
  - **Permission:** `yasmpp.command.home`
  - **Description:** Teleports you to a saved home location with a cooldown countdown (`home-cooldown` game setting). All home commands are locked until the `homes-enabled` game setting is set, usually by a global goal.
- **`/sethome <homeName> [--override|-o]`**
  - **Permission:** `yasmpp.command.sethome`
  - **Description:** Sets a new home at your current location (or overwrites an existing one if the override flag is used), up to the home limit every player has (`home-limit` game setting, 1 by default).
- **`/delhome <homeName>`**
  - **Permission:** `yasmpp.command.delhome`
  - **Description:** Deletes a saved home location.
- **`/homes`**
  - **Permission:** `yasmpp.command.homes`
  - **Description:** Lists all your saved home locations.
- **`/gamesettings <setting> [value]`**
  - **Permission:** `yasmpp.command.gamesettings`
  - **Description:** Displays the current value or updates a plugin game setting (e.g. portal locks, explosion damage, spawn elytra, teleport cooldowns).
- **`/game <start|reset> [--hard]`**
  - **Permission:** `yasmpp.command.game.start`, `yasmpp.command.game.reset`
  - **Description:** Starts the game with a countdown, teleports players to spawn, and resizes the world border to `borderDiameterGamePhase`, or to the `border-diameter` game setting once a goal unlocked a larger border. Or resets the game back to lobby settings (with `--hard` clearing player inventories, Ender Chests, advancements, and recipes, resetting all global goals and restoring the defaults of every game setting a goal rewards).
- **`/gamemode <gamemode> [player]`** (Alias: `/gm`)
  - **Permission:** `yasmpp.command.gamemode`
  - **Description:** Changes the game mode (survival, creative, adventure, spectator) for yourself or a specified player.
- **`/speed <0-10> [player]`**
  - **Permission:** `yasmpp.command.speed`
  - **Description:** Adjusts walk or fly speed (from 0 to 10) for yourself or a specified player.
- **`/restartcountdown <start <duration> <reason>|abort>`**
  - **Permission:** `yasmpp.command.restartcountdown`
  - **Description:** Schedules a server restart with countdown broadcasts (titles/chat) and a reason, or aborts an active restart countdown.
- **`/captcha <target>`**
  - **Permission:** `yasmpp.command.captcha`
  - **Description:** Opens a captcha verification GUI for the target player to verify if they are human.
- **`/portal <moveHere|fix>`**
  - **Permission:** `yasmpp.command.portal`
  - **Description:** Spawns/moves the locked Nether portal structure to the current location or respawns/fixes it.
- **`/ontime [player]`**
  - **Permission:** `yasmpp.command.ontime.self`
  - **Description:** Displays detailed playtime statistics for yourself or the specified player (powered by PlayerAnalytics).
- **`/ontimetop [page]`**
  - **Permission:** `yasmpp.command.ontimetop`
  - **Description:** Displays a leaderboard of players with the highest playtime (powered by PlayerAnalytics).
- **`/lastonline [page]`**
  - **Permission:** `yasmpp.command.lastonline`
  - **Description:** Displays a paginated list of when players were last seen online (powered by PlayerAnalytics).
- **`/sysinfo [os|cpu|memory|disk|server] [--bars|-b] [--detailed|-d]`**
  - **Permission:** `yasmpp.command.sysinfo`
  - **Description:** Displays system, CPU, memory and disk usage. `--bars` shows usage as colored bars (thresholds and colors are configurable under `sysInfo.bar`), `--detailed` adds per core load, swap, JVM memory and GC stats as well as TPS/MSPT, worlds and process info.
- **`/sysinfo live`**
  - **Permission:** `yasmpp.command.sysinfo`
  - **Description:** Toggles a live view of CPU, RAM and TPS in your action bar, updated every second.
- **`/goals`**
  - **Permission:** `yasmpp.command.goals`
  - **Description:** Opens an overview of all goal paths, one item per path with a short summary of its steps. Clicking a path shows its steps in a row, each with what players have to do: completed and current steps with their progress, milestones, your contribution and the top contributors, locked steps with what they need and unlock. Both layouts can be changed with `guiStructure` and `pathGuiStructure` in `goals.yml`.
- **`/goal <add|set> <goal> <amount>`**, **`/goal <complete|reset> <goal>`**
  - **Permission:** `yasmpp.command.goal.add`, `yasmpp.command.goal.set`, `yasmpp.command.goal.complete`, `yasmpp.command.goal.reset`
  - **Description:** Corrects the progress of a goal (a step of a path, addressed by its id). Reached milestones grant their rewards right away, lowering the progress does not take them back. `add` and `set` are refused for locked steps, `complete` also completes all steps before the goal. `reset` also resets all steps after it and takes back what their rewards unlocked (game settings, recipes), items already delivered to the mailbox stay.
- **`/post [player]`**
  - **Permission:** `yasmpp.command.post`, `yasmpp.command.post.others`
  - **Description:** Opens the mailbox with the items delivered by goal rewards. Click an item to take it, or take everything at once, what does not fit stays in the mailbox. With a player, e.g. for an NPC run by the console, opens the mailbox of that player.
- **`/astralib reload Yasmpp`**
  - **Permission:** `astralib.command.reload`
  - **Description:** Reloads the plugin configuration and translation files.

### Global goals

Goals are configured in `goals.yml` as paths. The steps of a path are unlocked one after another: a step only counts once the step before it is completed, so its progress starts at 0 when it is unlocked. A single goal is a path with one step.

```yaml
paths:
  monster-hunter:
    displayName: "gui.goals.paths.monster-hunter"  # path in the language file
    icon: "IRON_SWORD"                # shown in /goals
    steps:
    - id: "hostile-mobs"              # unique across all paths, used in commands and placeholders
      displayName: "gui.goals.name.hostile-mobs"
      icon: "SKELETON_SKULL"          # optional, the path's icon if not set
      trigger:
        type: "ENTITY_KILL"           # BLOCK_BREAK, HARVEST, ENTITY_KILL, CRAFT_ITEM or SMELT_ITEM
        targets:                      # block / item / entity keys or tags prefixed with #, e.g. "#minecraft:logs"
        - "minecraft:zombie"
        - "minecraft:skeleton"
        - "minecraft:spider"
      milestones:
      - amount: 150
        description: "gui.goals.milestone.night-vision-potions"  # path in the language file, shown in /goals
        rewards:
        - type: "item"                # delivered to the mailbox of every player, see /post
          items:
          - item: "minecraft:potion[potion_contents={potion:\"minecraft:night_vision\"}]"  # like in /give
            amount: 2
    - id: "zombie-horde"
      displayName: "gui.goals.name.zombie-horde"
      trigger:
        type: "ENTITY_KILL"
        targets:
        - "minecraft:zombie"
      milestones:
      - amount: 500
        description: "gui.goals.milestone.leather-recipe"
        rewards:
        - type: "recipe"              # added for everyone, again on every start, removed on reset
          id: "rotten-flesh-leather"  # becomes yasmpp:rotten-flesh-leather
          recipeType: "FURNACE"       # FURNACE, SMOKING, BLASTING, CAMPFIRE, SHAPED or SHAPELESS
          result:
            item: "minecraft:leather"
            amount: 1
          ingredients:                # cooking: exactly one, shapeless: up to nine, item tags prefixed with #
          - "minecraft:rotten_flesh"
          experience: 0.1             # cooking only, optional
          cookingTime: null           # cooking only, in ticks, the vanilla time if not set
          # shaped recipes use shape and keys instead of ingredients:
          # shape: ["LL", "LL"]
          # keys: {L: "minecraft:rotten_flesh"}
        - type: "game-setting"        # sets a /gamesettings value
          setting: "homes-enabled"
          value: "true"
        - type: "broadcast"           # message, title and subtitle are paths in the language file, all optional
          message: "event.goal.reward.leather-recipe"
          sound: "minecraft:ui.toast.challenge_complete"
        - type: "command"             # runs as console
          command: "say Leather unlocked"
```

- Trigger types:
  - `BLOCK_BREAK`: breaking a block, targets are blocks, block tags or item tags.
  - `HARVEST`: harvesting a plant by breaking it, targets are blocks, block tags or item tags. Crops and other blocks with an age (wheat, carrots, potatoes, beetroots, cocoa, nether wart, ...) count only when fully grown. Sugar cane, cactus and bamboo count with every block of the stalk that breaks along, except blocks placed by players. Other blocks such as pumpkins and melons count unless they were placed by players.
  - `ENTITY_KILL`: killing an entity, targets are entity types or entity type tags.
  - `CRAFT_ITEM`: crafting in the inventory or on a crafting table, counted per resulting item (shift-clicks included), targets are items or item tags.
  - `SMELT_ITEM`: taking items out of a furnace, smoker or blast furnace, counted per item, targets are items or item tags. Items taken out by hoppers do not count.
- What players have to do is shown in `/goals` and in the unlock broadcast, generated from the trigger. Its format is set in `gui.goals.task` of the language file: a format per trigger type with `<targets>`, the format of one target (`<target>`, named in the client's language), the separators between the targets and the summary of the targets left out. `taskTargets` in `goals.yml` sets how many targets are named (default 4). Tags are listed with their single entries.
- Only players in survival or adventure mode contribute. Blocks placed by players or formed by stone generators do not count.
- Game settings that goals usually unlock: `homes-enabled`, `home-cooldown`, `home-limit`, `spawn-enabled`, `spawn-cooldown` and `border-diameter` (the world border diameter during the game, it grows over 30 seconds; `0` keeps `borderDiameterGamePhase` from `config.yml`). Taking a reward back restores the setting's default.
- Progress is saved every 30 seconds and on shutdown.
- Players see a short bossbar while contributing, progress is broadcast at 25, 50 and 75 % of the next milestone. Unlocking a step and completing a path are broadcast as well.
- Items of `item` rewards are delivered once for the whole server: every player can take them once with `/post`, players who join for the first time later included. Players are reminded on join if their mailbox is not empty. `/game reset --hard` empties all mailboxes.

#### Placeholders (PlaceholderAPI)

- `%yasmpp_goal_<goal>_<field>%` with the fields `name`, `progress`, `target` (next milestone), `final` (last milestone), `percent` (towards the next milestone), `stage` (reached milestones), `unlocked`, `completed` and `contribution` (of the player), e.g. `%yasmpp_goal_mine-stone_percent%`.
- `%yasmpp_path_<path>_<field>%` with the fields `name`, `step` (number of the current step), `steps`, `goal` (id of the current step), `goal_name` and `completed`, e.g. `%yasmpp_path_monster-hunter_goal_name%`. The current step is the first one not completed.
