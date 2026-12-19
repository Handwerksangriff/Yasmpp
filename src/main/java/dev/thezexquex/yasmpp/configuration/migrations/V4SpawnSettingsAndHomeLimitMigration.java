package dev.thezexquex.yasmpp.configuration.migrations;

import de.unknowncity.astralib.common.config.migration.ConfigMigration;
import de.unknowncity.astralib.common.config.migration.ConfigNodes;
import de.unknowncity.astralib.common.config.migration.MigrationContext;
import tools.jackson.databind.node.ObjectNode;

/**
 * The teleport cooldown was only used by /spawn, it moves to the new spawn settings.
 * Home slots are no longer bought in the home shop, a global home limit raised by goals replaces them.
 */
public class V4SpawnSettingsAndHomeLimitMigration implements ConfigMigration {

    @Override
    public int version() {
        return 4;
    }

    @Override
    public String description() {
        return "Move the spawn teleport cooldown to the spawn settings and remove the home shop settings";
    }

    @Override
    public void migrate(MigrationContext context) {
        context.edit("config.yml", V4SpawnSettingsAndHomeLimitMigration::migrateConfig);
    }

    static void migrateConfig(ObjectNode root) {
        var coolDown = ConfigNodes.remove(root, "teleport.teleportCoolDownInSeconds");
        if (coolDown != null && coolDown.isNumber()) {
            ConfigNodes.set(root, "spawn.teleportCoolDownInSeconds", coolDown.asInt());
        }
        ConfigNodes.remove(root, "homes.homeSlots");
        ConfigNodes.remove(root, "homes.lockedHomeSlotMaterial");
        ConfigNodes.remove(root, "homes.unlockedHomeSlotMaterial");
        ConfigNodes.remove(root, "homes.homeShopGuiStructure");
    }
}
