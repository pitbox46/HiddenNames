package github.pitbox46.hiddennames;

import fuzs.forgeconfigapiport.fabric.api.v6.ConfigRegistry;
import fuzs.forgeconfigapiport.fabric.fml.config.ModConfig;
import github.pitbox46.hiddennames.commands.AnimationArgument;
import github.pitbox46.hiddennames.commands.ModCommands;
import github.pitbox46.hiddennames.data.Animation;
import github.pitbox46.hiddennames.data.Animations;
import github.pitbox46.hiddennames.data.NameData;
import github.pitbox46.hiddennames.network.BlocksHidePacket;
import github.pitbox46.hiddennames.network.NameDataSyncPacket;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

public class HiddenNames implements ModInitializer {
    public static final String MODID = "hiddennames";
    public static final Logger LOGGER = LogManager.getLogger();
    public static JsonData JSON;
    public static MinecraftServer server = null;

    //region Registries
    public static final ResourceKey<Registry<Animation>> ANIMATION_REGISTRY_KEY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(MODID, "animations"));
    public static final Registry<Animation> ANIMATION_REGISTRY = FabricRegistryBuilder
            .createDefaulted(ANIMATION_REGISTRY_KEY, Identifier.fromNamespaceAndPath(MODID, "null"))
            .attribute(RegistryAttribute.SYNCED)
            .buildAndRegister();
    //endregion Registries

    public void registerConfig() {
        ConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.SYNCED, Config.SERVER_CONFIG, "hiddennames-server.toml");
        ConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.CLIENT, Config.CLIENT_CONFIG);
    }

    public void registerPackets() {
        PayloadTypeRegistry.clientboundPlay().register(
                BlocksHidePacket.TYPE,
                BlocksHidePacket.CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                NameDataSyncPacket.TYPE,
                NameDataSyncPacket.CODEC
        );
    }

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register(((dispatcher, registryAccess, environment) -> ModCommands.register(dispatcher, registryAccess)));
        registerPackets();
        registerConfig();
        Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, Identifier.fromNamespaceAndPath(MODID, "animation_arg"), AnimationArgument.TYPE);
        Animations.init();

        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            HiddenNames.JSON = new JsonData(HiddenNames.MODID, "data.json", s);
            try {
                HiddenNames.JSON.getOrCreateFile();
                HiddenNames.JSON.readToData();
            } catch (IOException e) {
                LOGGER.error("Could not parse hiddennames/data.json");
                LOGGER.catching(e);
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayer player) {
                NameData.DATA.computeIfAbsent(player.getUUID(), uuid -> new NameData(player));
                ServerPlayNetworking.send(player, new BlocksHidePacket(Config.BLOCKS_HIDE.get()));
                NameData.sendSyncData();
            }
        });
        ServerLevelEvents.UNLOAD.register((s, world) -> {
            if (HiddenNames.JSON != null) {
                try {
                    HiddenNames.JSON.saveToJson();
                } catch (IOException e) {
                    LOGGER.error("Could not save hiddennames/data.json");
                    LOGGER.catching(e);
                }
            }
        });
    }

    public static void sendToAll(CustomPacketPayload payload) {
        if (HiddenNames.server == null) {
            HiddenNames.LOGGER.warn("Tried to sync data from client");
            return;
        }
        for (ServerPlayer player : HiddenNames.server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    /**
     *
     * @return The name with team colors if the config option is set to have team colors override
     */
    public static MutableComponent getCorrectedName(Component name, @Nullable Team team) {

        MutableComponent nameCopy = name.copy();
        if (Config.TEAM_OVERRIDE.get() && team != null && team.getColor().isPresent()) {
            nameCopy = nameCopy.withColor(team.getColor().orElseThrow().rgb());
        }
        return nameCopy;
    }

    public static Component getFullNameplate(Component name, @Nullable Team team) {
        if (team instanceof PlayerTeam playerTeam) {
            var color = team.getColor();
            MutableComponent prefix = playerTeam.getPlayerPrefix().copy();
            MutableComponent suffix = playerTeam.getPlayerSuffix().copy();
            if (color.isPresent()) {
                prefix.withColor(color.orElseThrow().rgb());
                suffix.withColor(color.orElseThrow().rgb());
            }
            return Component.empty().append(prefix).append(name).append(suffix);
        }
        return name;
    }
}
