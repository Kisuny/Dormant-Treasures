package dev.kisuny.dormant_treasures;

import dev.kisuny.dormant_treasures.network.FeedPayload;
import dev.kisuny.dormant_treasures.treasure.LootWrapping;
import dev.kisuny.dormant_treasures.treasure.TreasureTier;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

@Mod(DormantTreasures.MOD_ID)
public class DormantTreasures {
    public static final String MOD_ID = "dormant_treasures";

    public DormantTreasures(IEventBus modEventBus, ModContainer modContainer) {
        TreasuresRegistry.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, TreasuresConfig.SPEC);
        modEventBus.addListener(DormantTreasures::registerPayloads);
        modEventBus.addListener(DormantTreasures::registerDataPackRegistries);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LootWrapping::onLivingDrops);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(FeedPayload.TYPE, FeedPayload.CODEC, FeedPayload::handle);
    }

    private static void registerDataPackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(TreasureTier.REGISTRY, TreasureTier.CODEC, TreasureTier.CODEC);
    }

    public static ResourceLocation locate(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
