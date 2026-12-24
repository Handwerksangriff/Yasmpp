package dev.thezexquex.yasmpp;

import de.unknowncity.astralib.common.config.migration.ConfigMigrator;
import de.unknowncity.astralib.common.database.StandardDataBaseProvider;
import de.unknowncity.astralib.common.hook.HookRegistry;
import de.unknowncity.astralib.common.message.lang.Language;
import de.unknowncity.astralib.common.message.lang.Localization;
import de.unknowncity.astralib.common.service.Service;
import de.unknowncity.astralib.common.service.ServiceRegistry;
import de.unknowncity.astralib.paper.api.hook.PaperPluginHook;
import de.unknowncity.astralib.paper.api.hook.defaulthooks.PlaceholderApiHook;
import de.unknowncity.astralib.paper.api.message.PaperMessenger;
import de.unknowncity.astralib.paper.api.plugin.PaperAstraPlugin;
import dev.chojo.ocular.Configurations;
import dev.chojo.ocular.dataformats.YamlDataFormat;
import dev.chojo.ocular.key.Key;
import dev.thezexquex.yasmpp.commands.*;
import dev.thezexquex.yasmpp.commands.admin.*;
import dev.thezexquex.yasmpp.configuration.CountdownConfiguration;
import dev.thezexquex.yasmpp.configuration.GoalsConfiguration;
import dev.thezexquex.yasmpp.configuration.PortalConfiguration;
import dev.thezexquex.yasmpp.configuration.SpeakersConfiguration;
import dev.thezexquex.yasmpp.configuration.YasmppConfiguration;
import dev.thezexquex.yasmpp.configuration.migrations.V1DatabaseSettingsMigration;
import dev.thezexquex.yasmpp.configuration.migrations.V2RemovePlanCacheSettingsMigration;
import dev.thezexquex.yasmpp.configuration.migrations.V3PortalStateIndicesMigration;
import dev.thezexquex.yasmpp.configuration.migrations.V4SpawnSettingsAndHomeLimitMigration;
import dev.thezexquex.yasmpp.data.database.dao.HomeDao;
import dev.thezexquex.yasmpp.data.database.dao.LocationDao;
import dev.thezexquex.yasmpp.data.database.dao.MailDao;
import dev.thezexquex.yasmpp.data.database.dao.ProgressDao;
import dev.thezexquex.yasmpp.data.database.dao.SpeakerDao;
import dev.thezexquex.yasmpp.data.service.HomeService;
import dev.thezexquex.yasmpp.data.service.LocationService;
import dev.thezexquex.yasmpp.data.service.SmpPlayerService;
import dev.thezexquex.yasmpp.gamesettings.BooleanGameSetting;
import dev.thezexquex.yasmpp.gamesettings.GameSettingRegistry;
import dev.thezexquex.yasmpp.gamesettings.IntegerGameSetting;
import dev.thezexquex.yasmpp.hooks.PlanHook;
import dev.thezexquex.yasmpp.modules.blockdamage.ExplosionBlockDamageListener;
import dev.thezexquex.yasmpp.modules.border.GameBorder;
import dev.thezexquex.yasmpp.modules.chat.ChatListener;
import dev.thezexquex.yasmpp.modules.goals.GoalListener;
import dev.thezexquex.yasmpp.modules.goals.GoalPlaceholders;
import dev.thezexquex.yasmpp.modules.goals.GoalService;
import dev.thezexquex.yasmpp.modules.goals.PathPlaceholders;
import dev.thezexquex.yasmpp.modules.goals.PlacedBlockTracker;
import dev.thezexquex.yasmpp.modules.joinleavemessage.PlayerJoinListener;
import dev.thezexquex.yasmpp.modules.joinleavemessage.PlayerQuitListener;
import dev.thezexquex.yasmpp.modules.lockportal.LockPortalListener;
import dev.thezexquex.yasmpp.modules.lockportal.nether.BossBarManager;
import dev.thezexquex.yasmpp.modules.lockportal.nether.NetherPortalManager;
import dev.thezexquex.yasmpp.modules.lockportal.nether.NetherUnlockHandler;
import dev.thezexquex.yasmpp.modules.lockportal.nether.PlayerInteractListener;
import dev.thezexquex.yasmpp.modules.lockportal.nether.PortalEntityCleanupListener;
import dev.thezexquex.yasmpp.modules.lockportal.nether.PortalScanListener;
import dev.thezexquex.yasmpp.modules.mail.MailListener;
import dev.thezexquex.yasmpp.modules.mail.MailService;
import dev.thezexquex.yasmpp.modules.mobileworkstations.WorkstationInteractListener;
import dev.thezexquex.yasmpp.modules.progression.progress.ProgressService;
import dev.thezexquex.yasmpp.modules.respawn.RespawnListener;
import dev.thezexquex.yasmpp.modules.signedit.SignEditListener;
import dev.thezexquex.yasmpp.modules.speaker.PlaybackService;
import dev.thezexquex.yasmpp.modules.speaker.SpeakerInteractListener;
import dev.thezexquex.yasmpp.modules.speaker.SpeakerService;
import dev.thezexquex.yasmpp.modules.spawnelytra.ElytraManager;
import dev.thezexquex.yasmpp.placeholder.PlaceholderRegistry;
import dev.thezexquex.yasmpp.placeholder.YasmppExpansion;
import dev.thezexquex.yasmpp.modules.spawnelytra.listener.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permission;
import org.incendo.cloud.setting.ManagerSetting;

import java.nio.file.Path;
import java.util.logging.Logger;

public class YasmpPlugin extends PaperAstraPlugin {
    public static final Logger LOGGER = Logger.getLogger("Yasmpp");

    private Configurations<YasmppConfiguration> mainConfiguration;
    private Configurations<CountdownConfiguration> countdownConfiguration;
    private Configurations<PortalConfiguration> portalConfiguration;
    private Configurations<GoalsConfiguration> goalsConfiguration;
    private Configurations<SpeakersConfiguration> speakersConfiguration;

    private PaperMessenger messenger;
    private LocationService locationService;
    private HomeService homeService;
    private SmpPlayerService smpPlayerService;
    private ElytraManager elytraManager;
    private NetherPortalManager netherPortalManager;
    private GameSettingRegistry gameSettingRegistry;
    private PlaceholderRegistry placeholderRegistry;
    private SpeakerService speakerService;
    private PlaybackService playbackService;

    @Override
    public void onPluginEnable() {
        gameSettingRegistry = new GameSettingRegistry();
        placeholderRegistry = new PlaceholderRegistry();
        reloadPlugin();
        initDataServices();
        applyListeners();
        // Lets flags precede optional arguments, e.g. "/ontime --no-afk" instead of parsing the flag as player name
        commandManager.settings().set(ManagerSetting.LIBERAL_FLAG_PARSING, true);
        hookRegistry.register(new PlanHook(this));

        registerGameSettings();
        initMail();
        initGoals();
        initSpeakers();

        applyCommands();
        elytraManager = new ElytraManager(this);
        netherPortalManager = new NetherPortalManager(this);
        netherPortalManager.addListener(new BossBarManager(this));
        netherPortalManager.addListener(new NetherUnlockHandler(this));
        netherPortalManager.respawnPortal();

        Permissions.ALL_PERMISSIONS.forEach(permission -> Bukkit.getPluginManager().addPermission(new Permission(permission)));

        // Registered last, so that every module had the chance to add its placeholders
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new YasmppExpansion(this, placeholderRegistry).register();
        }
    }

    private void registerGameSettings() {
        var defaults = new YasmppConfiguration();
        gameSettingRegistry.register(new BooleanGameSetting("lock-nether", "Lock Nether portals", () -> mainConfiguration.main().general().portals().lockNether(), (val) -> mainConfiguration.main().general().portals().lockNether(val), () -> defaults.general().portals().lockNether()));
        gameSettingRegistry.register(new BooleanGameSetting("lock-end", "Lock End portals", () -> mainConfiguration.main().general().portals().lockEnd(), (val) -> mainConfiguration.main().general().portals().lockEnd(val), () -> defaults.general().portals().lockEnd()));
        gameSettingRegistry.register(new BooleanGameSetting("block-damage-tnt", "TNT block damage", () -> mainConfiguration.main().general().explosionDamage().doTntDamage(), (val) -> mainConfiguration.main().general().explosionDamage().setDoTntDamage(val), () -> defaults.general().explosionDamage().doTntDamage()));
        gameSettingRegistry.register(new BooleanGameSetting("block-damage-creeper", "Creeper block damage", () -> mainConfiguration.main().general().explosionDamage().doCreeperDamage(), (val) -> mainConfiguration.main().general().explosionDamage().setDoCreeperDamage(val), () -> defaults.general().explosionDamage().doCreeperDamage()));
        gameSettingRegistry.register(new IntegerGameSetting("elytra-max-boosts", "Max boosts for elytra at spawn", () -> mainConfiguration.main().general().spawnElytra().maxBoosts(), (val) -> mainConfiguration.main().general().spawnElytra().setMaxBoosts(val), () -> defaults.general().spawnElytra().maxBoosts()));
        gameSettingRegistry.register(new IntegerGameSetting("elytra-radius", "Radius for elytra boosts at spawn", () -> mainConfiguration.main().general().spawnElytra().radius(), (val) -> mainConfiguration.main().general().spawnElytra().setRadius(val), () -> defaults.general().spawnElytra().radius()));
        gameSettingRegistry.register(new BooleanGameSetting("tp-cancel-on-move", "Cancel teleport on move", () -> mainConfiguration.main().teleport().cancelOnMove(), (val) -> mainConfiguration.main().teleport().setCancelOnMove(val), () -> defaults.teleport().cancelOnMove()));
        gameSettingRegistry.register(new BooleanGameSetting("tp-bypassed-by-permission", "Permission bypasses teleport cooldown", () -> mainConfiguration.main().teleport().permissionBypassesCoolDown(), (val) -> mainConfiguration.main().teleport().setPermissionBypassesCoolDown(val), () -> defaults.teleport().permissionBypassesCoolDown()));
        gameSettingRegistry.register(new BooleanGameSetting("homes-enabled", "Homes are unlocked", () -> mainConfiguration.main().homes().enabled(), (val) -> mainConfiguration.main().homes().setEnabled(val), () -> defaults.homes().enabled()));
        gameSettingRegistry.register(new IntegerGameSetting("home-cooldown", "Home teleport cooldown", () -> mainConfiguration.main().homes().teleportCoolDownInSeconds(), (val) -> mainConfiguration.main().homes().setTeleportCoolDownInSeconds(val), () -> defaults.homes().teleportCoolDownInSeconds()));
        gameSettingRegistry.register(new IntegerGameSetting("home-limit", "Homes every player can set", () -> mainConfiguration.main().homes().limit(), (val) -> mainConfiguration.main().homes().setLimit(val), () -> defaults.homes().limit()));
        gameSettingRegistry.register(new BooleanGameSetting("spawn-enabled", "/spawn is unlocked", () -> mainConfiguration.main().spawn().enabled(), (val) -> mainConfiguration.main().spawn().setEnabled(val), () -> defaults.spawn().enabled()));
        gameSettingRegistry.register(new IntegerGameSetting("spawn-cooldown", "Spawn teleport cooldown", () -> mainConfiguration.main().spawn().teleportCoolDownInSeconds(), (val) -> mainConfiguration.main().spawn().setTeleportCoolDownInSeconds(val), () -> defaults.spawn().teleportCoolDownInSeconds()));
        gameSettingRegistry.register(new IntegerGameSetting("border-diameter", "World border diameter unlocked during the game, 0 for the start diameter", () -> mainConfiguration.main().general().border().borderDiameterUnlocked(), (val) -> {
            mainConfiguration.main().general().border().setBorderDiameterUnlocked(val);
            GameBorder.resizeDuringGame(this);
        }, () -> defaults.general().border().borderDiameterUnlocked()));
    }

    @Override
    public void onPluginReload() {
        reloadPlugin();
        if (netherPortalManager != null) {
            netherPortalManager.reload();
        }
        serviceRegistry.getRegistered(GoalService.class).ifPresent(GoalService::reload);
        if (speakerService != null) {
            speakerService.refreshEntities();
            playbackService.reload();
        }
    }

    @Override
    public void onPluginDisable() {
        if (playbackService != null) {
            playbackService.shutdown();
        }
        if (speakerService != null) {
            speakerService.shutdown();
        }
        if (netherPortalManager != null) {
            netherPortalManager.onDisable();
        }
        // The registry starts services on registration, but does not shut them down on its own
        if (serviceRegistry != null) {
            serviceRegistry.getAllRegistered().forEach(Service::shutdown);
        }
    }

    public void reloadPlugin() {
        loadConfigAndMessages();
    }

    public void loadConfigAndMessages() {

        saveDefaultResource("lang/de_DE.yml", Path.of("lang/de_DE.yml"));

        var localization = Localization.builder(getDataPath().resolve("lang"))
                .withLogger(getLogger())
                .buildAndLoad();

        var papiHook = hookRegistry.getRegistered(PlaceholderApiHook.class).orElse(null);

        this.messenger = PaperMessenger.builder(localization, getPluginMeta())
                .withPlaceHolderAPI(papiHook)
                .withDefaultLanguage(Language.GERMAN)
                .build();

        // Migrations must run before saving the default config / loading the configs
        var migrator = ConfigMigrator.builder(getDataPath(), getLogger()).migrations(
                new V1DatabaseSettingsMigration(),
                new V2RemovePlanCacheSettingsMigration(),
                new V3PortalStateIndicesMigration(),
                new V4SpawnSettingsAndHomeLimitMigration()
        ).build();

        migrator.migrate();

        var mainKey = Key.builder(Path.of("config.yml"), YasmppConfiguration::new).build();
        var countdownKey = Key.builder(Path.of("countdowns.yml"), CountdownConfiguration::new).build();
        var portalKey = Key.builder(Path.of("portal.yml"), PortalConfiguration::new).build();
        var goalsKey = Key.builder(Path.of("goals.yml"), GoalsConfiguration::new).build();
        var speakersKey = Key.builder(Path.of("speakers.yml"), SpeakersConfiguration::new).build();

        var basePath = getDataPath();

        mainConfiguration = Configurations.builder(mainKey, new YamlDataFormat()).setBase(basePath).build();
        countdownConfiguration = Configurations.builder(countdownKey, new YamlDataFormat()).setBase(basePath).build();
        portalConfiguration = Configurations.builder(portalKey, new YamlDataFormat()).setBase(basePath).build();
        goalsConfiguration = Configurations.builder(goalsKey, new YamlDataFormat()).setBase(basePath).build();
        speakersConfiguration = Configurations.builder(speakersKey, new YamlDataFormat()).setBase(basePath).build();
    }

    private void applyListeners() {
        var pluginManager = this.getServer().getPluginManager();

        pluginManager.registerEvents(new WorkstationInteractListener(this), this);
        pluginManager.registerEvents(new ExplosionBlockDamageListener(this), this);

        pluginManager.registerEvents(new PlayerJoinListener(this), this);
        pluginManager.registerEvents(new PlayerQuitListener(this), this);

        pluginManager.registerEvents(new RespawnListener(this), this);

        // Spawn elytra
        pluginManager.registerEvents(new ArmorChangeListener(this), this);
        pluginManager.registerEvents(new ElytraSneakListener(this), this);
        pluginManager.registerEvents(new ElytraToggleGlideListener(this), this);
        pluginManager.registerEvents(new ElytraToggleOnVehicleEnterListener(this), this);
        pluginManager.registerEvents(new FlightAttemptListener(this), this);
        pluginManager.registerEvents(new PlayerMoveListener(this), this);
        pluginManager.registerEvents(new ElytraSavetyPlayerJoinListener(this), this);
        pluginManager.registerEvents(new ElytraBoostListener(this), this);

        // Lock end
        pluginManager.registerEvents(new LockPortalListener(this), this);

        pluginManager.registerEvents(new ChatListener(this), this);

        // Nether Portal
        pluginManager.registerEvents(new PlayerInteractListener(this), this);
        pluginManager.registerEvents(new PortalScanListener(this), this);
        pluginManager.registerEvents(new PortalEntityCleanupListener(this), this);

        //pluginManager.registerEvents(new SignEditListener(), this);
    }

    private void applyCommands() {
        new HomeCommand(this).apply(commandManager);
        new SpawnCommand(this).apply(commandManager);
        new SetSpawnCommand(this).apply(commandManager);

        new GameModeCommand(this).apply(commandManager);
        new SpeedCommand(this).apply(commandManager);

        new GameCommand(this).apply(commandManager);
        new GameSettingsCommand(this).apply(commandManager);

        new RestartCommand(this).apply(commandManager);

        new PortalCommand(this).apply(commandManager);
        new CaptchaCommand(this).apply(commandManager);
        new SysInfoCommand(this).apply(commandManager);
    }

    private void initMail() {
        var mailService = serviceRegistry.getRegistered(MailService.class).orElseThrow();
        getServer().getPluginManager().registerEvents(new MailListener(this, mailService), this);
        new PostCommand(this, mailService).apply(commandManager);
    }

    /**
     * Needs the game settings and the mail, since reaching a milestone on startup may already grant rewards.
     */
    private void initGoals() {
        var progressService = serviceRegistry.getRegistered(ProgressService.class).orElseThrow();
        var goalService = new GoalService(this, progressService);
        serviceRegistry.register(goalService);

        var placedBlockTracker = new PlacedBlockTracker(this, goalService);
        var pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(placedBlockTracker, this);
        pluginManager.registerEvents(new GoalListener(goalService, placedBlockTracker), this);

        placeholderRegistry.register(GoalPlaceholders.PREFIX, new GoalPlaceholders(goalService));
        placeholderRegistry.register(PathPlaceholders.PREFIX, new PathPlaceholders(goalService));
        new GoalsCommand(this, goalService).apply(commandManager);
        new GoalCommand(this, goalService).apply(commandManager);
    }

    private void initDataServices() {
        var queryConfig = StandardDataBaseProvider.updateAndConnectToDataBase(
                mainConfiguration.main().database(),
                getClassLoader(),
                getDataPath()
        );

        var locationDao = new LocationDao(queryConfig);
        locationService = new LocationService(locationDao);
        locationService.loadLocations();

        var homeDao = new HomeDao(queryConfig);
        smpPlayerService = new SmpPlayerService(this);
        homeService = new HomeService(homeDao);

        serviceRegistry.register(new ProgressService(this, new ProgressDao(queryConfig)));
        serviceRegistry.register(new MailService(new MailDao(queryConfig)));
        speakerService = new SpeakerService(this, new SpeakerDao(queryConfig));
    }

    /**
     * Speakers placed in the world playing playlists of sounds from the resource pack.
     */
    private void initSpeakers() {
        speakerService.load();
        playbackService = new PlaybackService(this, speakerService);
        playbackService.start();

        var pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(speakerService, this);
        pluginManager.registerEvents(playbackService, this);
        pluginManager.registerEvents(new SpeakerInteractListener(this, speakerService, playbackService), this);
        new SpeakerCommand(this, speakerService, playbackService).apply(commandManager);
        new PlaylistCommand(this, speakerService, playbackService).apply(commandManager);
    }

    public HookRegistry<PaperAstraPlugin, PaperPluginHook> hookRegistry() {
        return hookRegistry;
    }

    public Configurations<YasmppConfiguration> configuration() {
        return mainConfiguration;
    }

    public Configurations<CountdownConfiguration> countdownConfiguration() {
        return countdownConfiguration;
    }

    public Configurations<PortalConfiguration> portalConfiguration() {
        return portalConfiguration;
    }

    public Configurations<GoalsConfiguration> goalsConfiguration() {
        return goalsConfiguration;
    }

    public Configurations<SpeakersConfiguration> speakersConfiguration() {
        return speakersConfiguration;
    }

    public PaperMessenger messenger() {
        return messenger;
    }

    /**
     * Language messages for the given receiver are resolved in, needed when building components ahead of sending.
     */
    public Language language(CommandSender sender) {
        if (languageService == null) {
            return Language.GERMAN;
        }
        return sender instanceof Player player ? languageService.getPlayerLanguage(player) : languageService.getDefaultLanguage();
    }

    public LocationService locationService() {
        return locationService;
    }

    public HomeService homeService() {
        return homeService;
    }

    public SmpPlayerService smpPlayerService() {
        return smpPlayerService;
    }

    public ElytraManager elytraManager() {
        return elytraManager;
    }

    public NetherPortalManager netherPortalManager() {
        return netherPortalManager;
    }

    public GameSettingRegistry gameSettingRegistry() {
        return gameSettingRegistry;
    }

    public PlaceholderRegistry placeholderRegistry() {
        return placeholderRegistry;
    }

    public ServiceRegistry<PaperAstraPlugin> serviceRegistry() {
        return serviceRegistry;
    }
}