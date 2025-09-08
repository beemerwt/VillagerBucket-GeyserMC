package com.github.beemerwt;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.api.GeyserApi;
import org.geysermc.geyser.api.event.EventRegistrar;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineCustomItemsEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserDefineResourcePacksEvent;
import org.geysermc.geyser.api.event.lifecycle.GeyserPostInitializeEvent;
import org.geysermc.geyser.api.item.custom.CustomItemData;
import org.geysermc.geyser.api.item.custom.CustomItemOptions;
import org.geysermc.geyser.api.pack.PackCodec;
import org.geysermc.geyser.api.pack.ResourcePack;

import java.nio.file.Path;

public final class VillagerInABucketPlugin extends JavaPlugin implements EventRegistrar {
    @Override
    public void onEnable() {
        // subscribe to Geyser events (custom items & optional pack registration)
        GeyserApi.api().eventBus().subscribe(this, GeyserDefineResourcePacksEvent.class, this::onDefinePacks);
        GeyserApi.api().eventBus().subscribe(this, GeyserDefineCustomItemsEvent.class, this::onDefineCustomItems);
        GeyserApi.api().eventBus().subscribe(this, GeyserPostInitializeEvent.class, this::onPostInit);

        PluginCommand command = getCommand("vibbucket");
        if (command != null)
            command.setExecutor(new VIBGiveCommand(this));

        getLogger().info("VillagerInABucket enabled.");
    }

    @Subscribe
    public void onPostInit(GeyserPostInitializeEvent e) {
        getLogger().info("GeyserPostInitializeEvent fired.");
    }

    // OPTIONAL: let Geyser load your Bedrock resource pack from your plugin's data folder.
    @Subscribe
    public void onDefinePacks(GeyserDefineResourcePacksEvent event) {
        getLogger().info("Attempting to register Bedrock resource pack");

        Path packPath = getDataFolder().toPath().resolve("bedrock-pack.zip");
        if (packPath.toFile().isFile()) {
            event.register(ResourcePack.create(PackCodec.path(packPath)));
            getLogger().info("Registered Bedrock resource pack: " + packPath);
        } else {
            getLogger().info("Failed to register Bedrock resource pack");
        }
    }

    @Subscribe
    public void onDefineCustomItems(GeyserDefineCustomItemsEvent event) {
        // Map your CMD integers to Bedrock icon keys (must exist in item_texture.json)
        register(event, 101, "villager_bucket_plains");
        register(event, 102, "villager_bucket_desert");
        register(event, 103, "villager_bucket_savanna");
        register(event, 104, "villager_bucket_snow");
        register(event, 105, "villager_bucket_swamp");
        register(event, 106, "zombie_villager_bucket");
        register(event, 107, "wandering_trader_bucket");

        getLogger().info("Registered Geyser custom items for villager buckets.");
    }

    private static void register(GeyserDefineCustomItemsEvent event, int cmd, String iconName) {
        CustomItemOptions opts = CustomItemOptions.builder()
                .customModelData(cmd)
                .build();

        CustomItemData data = CustomItemData.builder()
                .name(iconName)    // internal id
                .icon(iconName)    // must match textures/item_texture.json in Bedrock pack
                .customItemOptions(opts)
                .build();

        event.register("minecraft:bucket", data);
    }

    @Override
    public void onDisable() {
        getLogger().info("VillagerInABucket disabled.");
    }



}
