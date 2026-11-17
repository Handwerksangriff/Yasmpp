# Yet Another Survival Multiplayer Plugin

### Dependencies
- Java 25
- Paper 26.2 
- [AstraLib](https://github.com/UnknownCityMC/AstraLib)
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
- Player homes with the option to buy more homes via the home shop
- Global goals all players work on together (e.g. mine 100.000 stone, kill 1.000 zombies) that unlock features like homes once milestones are reached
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
  - **Description:** Teleports you to the spawn location.
- **`/setspawn`**
  - **Permission:** `yasmpp.command.setspawn`
  - **Description:** Sets your current location as the server spawn location.
- **`/home <homeName>`**
  - **Permission:** `yasmpp.command.home`
  - **Description:** Teleports you to a saved home location with a cooldown countdown (`home-cooldown` game setting). All home commands are locked until the `homes-enabled` game setting is set, usually by a global goal.
- **`/sethome <homeName> [--override|-o]`**
  - **Permission:** `yasmpp.command.sethome`
  - **Description:** Sets a new home at your current location (or overwrites an existing one if the override flag is used), up to your unlocked home slot limit.
- **`/delhome <homeName>`**
  - **Permission:** `yasmpp.command.delhome`
  - **Description:** Deletes a saved home location.
- **`/homes`**
  - **Permission:** `yasmpp.command.homes`
  - **Description:** Lists all your saved home locations.
- **`/homeshop`**
  - **Permission:** `yasmpp.command.homeshop`
  - **Description:** Opens the interactive GUI shop to purchase additional home slots.
- **`/gamesettings <setting> [value]`**
  - **Permission:** `yasmpp.command.gamesettings`
  - **Description:** Displays the current value or updates a plugin game setting (e.g. portal locks, explosion damage, spawn elytra, teleport cooldowns).
- **`/game <start|reset> [--hard]`**
  - **Permission:** `yasmpp.command.game.start`, `yasmpp.command.game.reset`
  - **Description:** Starts the game with a countdown, teleports players to spawn, and resizes the world border. Or resets the game back to lobby settings (with `--hard` clearing player inventories, Ender Chests, advancements, and recipes, resetting all global goals and restoring the defaults of every game setting a goal rewards).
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
  - **Description:** Opens an overview of all global goals with their progress, milestones, your contribution and the top contributors.
- **`/goal <add|set> <goal> <amount>`**, **`/goal <complete|reset> <goal>`**
  - **Permission:** `yasmpp.command.goal.add`, `yasmpp.command.goal.set`, `yasmpp.command.goal.complete`, `yasmpp.command.goal.reset`
  - **Description:** Corrects the progress of a global goal. Reached milestones grant their rewards right away, lowering the progress does not take them back. `reset` also restores the defaults of the game settings the goal rewards.
- **`/astralib reload Yasmpp`**
  - **Permission:** `astralib.command.reload`
  - **Description:** Reloads the plugin configuration and translation files.

### Global goals

Goals are configured in `goals.yml`. Every goal has a trigger and one or more milestones:

```yaml
goals:
  mine-stone:
    displayName: "gui.goals.name.mine-stone"  # path in the language file
    icon: "STONE"                     # shown in /goals
    trigger:
      type: "BLOCK_BREAK"             # BLOCK_BREAK or ENTITY_KILL
      targets:                        # block / entity keys or tags prefixed with #
      - "#minecraft:base_stone_overworld"
    milestones:
    - amount: 100000
      description: "gui.goals.milestone.homes-unlocked"  # path in the language file, shown in /goals
      rewards:
      - type: "game-setting"          # sets a /gamesettings value
        setting: "homes-enabled"
        value: "true"
      - type: "broadcast"             # message, title and subtitle are paths in the language file, all optional
        message: "event.goal.reward.homes-unlocked"
        sound: "minecraft:ui.toast.challenge_complete"
      - type: "command"               # runs as console
        command: "say Homes are unlocked"
```

- Only players in survival or adventure mode contribute. Blocks placed by players or formed by stone generators do not count.
- Progress is saved every 30 seconds and on shutdown.
- Players see a short bossbar while contributing, progress is broadcast at 25, 50 and 75 % of the next milestone.

#### Placeholders (PlaceholderAPI)

`%yasmpp_goal_<goal>_<field>%` with the fields `name`, `progress`, `target` (next milestone), `final` (last milestone), `percent` (towards the next milestone), `stage` (reached milestones), `completed` and `contribution` (of the player), e.g. `%yasmpp_goal_mine-stone_percent%`.
