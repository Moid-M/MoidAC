package io.moidac;

import io.moidac.antiesp.AntiESPManager;
import io.moidac.commands.*;
import io.moidac.detection.CheckManager;
import io.moidac.detection.ClientDataManager;
import io.moidac.detection.LangCheckManager;
import io.moidac.detection.SignListener;
import io.moidac.listeners.*;
import io.moidac.managers.*;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MoidACPlugin extends JavaPlugin {

    private static MoidACPlugin instance;
    private ConfigManager     configManager;
    private MessageManager    messageManager;
    private DatabaseManager   databaseManager;
    private CheckManager      checkManager;
    private LangCheckManager  langCheckManager;
    private ClientDataManager clientDataManager;
    private BrandListener     brandListener;
    private AntiESPManager    antiESPManager;
    private final Set<UUID>   alertsDisabled = new HashSet<>();

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        configManager     = new ConfigManager(this);
        messageManager    = new MessageManager(this);
        databaseManager   = new DatabaseManager(this);
        clientDataManager = new ClientDataManager();
        checkManager      = new CheckManager(this);
        langCheckManager  = new LangCheckManager(this);

        antiESPManager = new AntiESPManager(this);
        antiESPManager.load();

        MoidacCommand moidacCmd = new MoidacCommand(this);
        getCommand("moidac").setExecutor(moidacCmd);
        getCommand("moidac").setTabCompleter(moidacCmd);

        getServer().getPluginManager().registerEvents(new SignListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);
        AntiCheatListener acListener = new AntiCheatListener(this);
        getServer().getPluginManager().registerEvents(acListener, this);
        acListener.registerHooks();

        brandListener = new BrandListener(this);
        brandListener.register();

        getLogger().info("MoidAC v" + getDescription().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (antiESPManager  != null) antiESPManager.disable();
        if (checkManager     != null) checkManager.cleanup();
        if (langCheckManager != null) langCheckManager.cleanup();
        if (brandListener   != null) brandListener.unregister();
        if (databaseManager != null) databaseManager.close();
        getLogger().info("MoidAC disabled.");
    }

    public static MoidACPlugin getInstance()    { return instance; }
    public ConfigManager     getConfigManager()     { return configManager; }
    public MessageManager    getMessageManager()    { return messageManager; }
    public DatabaseManager   getDatabaseManager()   { return databaseManager; }
    public CheckManager      getCheckManager()      { return checkManager; }
    public LangCheckManager  getLangCheckManager()  { return langCheckManager; }
    public ClientDataManager getClientDataManager() { return clientDataManager; }
    public AntiESPManager    getAntiESPManager()    { return antiESPManager; }

    public boolean hasAlertsEnabled(UUID uuid) {
        boolean def = getConfig().getBoolean("alerts.default-enabled", true);
        return def ? !alertsDisabled.contains(uuid) : alertsDisabled.contains(uuid);
    }

    public void toggleAlerts(UUID uuid) {
        if (!alertsDisabled.remove(uuid)) alertsDisabled.add(uuid);
    }
}