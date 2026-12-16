package github.pitbox46.hiddennames.test;

import com.mojang.authlib.GameProfile;
import github.pitbox46.hiddennames.Config;
import github.pitbox46.hiddennames.HiddenNames;
import github.pitbox46.hiddennames.client.ClientPayloadHandler;
import github.pitbox46.hiddennames.data.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.TeamColor;

import java.util.UUID;

public class HiddenNamesTest implements FabricClientGameTest {
    private static final UUID ID = UUID.fromString("1e732e7e-2664-4000-8000-000000000001");
    private RemotePlayer target;
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private Component tag(Minecraft mc) { return mc.getEntityRenderDispatcher().getRenderer(target).createRenderState(target, 1).nameTag; }

    @Override
    public void runTest(ClientGameTestContext context) {
        try (var sp = context.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            sp.getServer().runCommand("fill -8 99 -8 8 99 12 minecraft:stone");
            sp.getServer().runCommand("tp @p 0 100 0 0 0");
            sp.getServer().runCommand("time set day");
            sp.getServer().runCommand("weather clear");
            context.waitTicks(10);
            sp.getServer().runCommand("hiddennames setName @p red hiddennames:rainbow {text:'Command alias'}");
            sp.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var data = NameData.DATA.get(player.getUUID());
                check(data.getDisplayName().getString().equals("Command alias"), "Server command must set alias");
                check(data.getAnimation() == Animations.RAINBOW, "Server command must set animation");
                check(data.getDisplayName().getStyle().getColor().getValue() == 0xff5555, "Server command must set color");
                check(player.getDisplayName().getString().contains("Command alias"), "Player display-name mixin must apply alias");
                try { HiddenNames.JSON.saveToJson();
                HiddenNames.JSON.readToData(); } catch (java.io.IOException e) { throw new RuntimeException(e); }
                check(NameData.DATA.get(player.getUUID()).getDisplayName().getString().equals("Command alias"), "Alias must survive persistence");
            });
            context.runOnClient(mc -> {
                var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                check(new net.minecraft.client.gui.components.PlayerTabOverlay(mc, mc.gui.hud).getNameForDisplay(info).getString().contains("Command alias"), "Tab list must apply alias");
            });
            sp.getServer().runCommand("hiddennames nameplateVisible @p false");
            sp.getServer().runOnServer(server -> check(NameData.DATA.get(server.getPlayerList().getPlayers().getFirst().getUUID()).getAnimation().isHidden(), "Visibility command must hide"));
            sp.getServer().runCommand("hiddennames nameplateVisible @p true");
            sp.getServer().runCommand("hiddennames defaultVisible false");
            context.runOnClient(mc -> {
                target = new RemotePlayer(mc.level, new GameProfile(ID, "VanillaControl"));
                target.setId(2664001);
                target.setPos(0, 100, 5);
                target.setNoGravity(true);
                target.setOldPosAndRot();
                mc.level.addEntity(target);
                check(new NameData(target).getAnimation().isHidden(), "Default visibility config must hide new players");
                NameData.DATA.remove(ID);
                check(tag(mc) != null && tag(mc).getString().equals("VanillaControl"), "Vanilla control name must show without mod data");
                NameData.DATA.put(ID, new NameData(ID, Component.literal("Visible alias").withColor(0x55ff55), Animations.NO_ANIMATION));
                check(tag(mc) != null && tag(mc).getString().equals("Visible alias"), "Render extraction must apply alias");
                var scoreboard = mc.level.getScoreboard();
                var team = scoreboard.addPlayerTeam("hiddennames-test");
                team.setPlayerPrefix(Component.literal("[Prefix] "));
                team.setPlayerSuffix(Component.literal(" [Suffix]"));
                team.setColor(java.util.Optional.of(TeamColor.BLUE));
                scoreboard.addPlayerToTeam(target.getScoreboardName(), team);
                check(tag(mc).getString().equals("[Prefix] Visible alias [Suffix]"), "Team prefix and suffix must survive");
                check(HiddenNames.getCorrectedName(NameData.DATA.get(ID).getDisplayName(), team).getStyle().getColor().getValue() == 0x5555ff, "Team color must override player color");
                Config.TEAM_OVERRIDE.set(false);
                check(HiddenNames.getCorrectedName(NameData.DATA.get(ID).getDisplayName(), team).getStyle().getColor().getValue() == 0x55ff55, "Disabling team override must retain player color");
                Config.TEAM_OVERRIDE.set(true);
                scoreboard.removePlayerFromTeam(target.getScoreboardName(), team);
            });
            context.waitTicks(5);
            context.takeScreenshot("visible-nameplate");
            context.runOnClient(mc -> {
                NameData.DATA.get(ID).setAnimation(Animations.HIDDEN);
                check(tag(mc) == null, "Hidden rule must clear render-state name tag");
            });
            context.waitTicks(5);
            context.takeScreenshot("hidden-nameplate");
            context.runOnClient(mc -> {
                for (var animation : new Animation[]{Animations.BREATHE, Animations.RAINBOW, Animations.CYCLE, Animations.RANDOM}) {
                    NameData.DATA.get(ID).setAnimation(animation);
                    var expected = animation.renderer().apply(new Animation.Input(target, target.getDisplayName(), HiddenNames.getCorrectedName(NameData.DATA.get(ID).getDisplayName(), target.getTeam()), target.level().getGameTime() + target.getId() * 21L));
                    check(tag(mc) != null && tag(mc).equals(expected.name()), "Render extraction must apply animation: " + animation.key());
                }
                NameData.DATA.get(ID).setAnimation(Animations.NO_ANIMATION);
                Config.RENDER_ANIMATIONS.set(false);
                check(tag(mc) != null, "Disabling animations must retain visible names");
                NameData.DATA.get(ID).setAnimation(Animations.HIDDEN);
                check(tag(mc) == null, "Disabling animations must retain hidden rule");
                Config.RENDER_ANIMATIONS.set(true);
                NameData.DATA.get(ID).setAnimation(Animations.NO_ANIMATION);
                Config.SHOW_OWN.set(true);
                check(mc.getEntityRenderDispatcher().getRenderer(mc.player).createRenderState(mc.player, 1).nameTag != null, "Show-own config must expose local name tag");
                Config.SHOW_OWN.set(false);
                check(mc.getEntityRenderDispatcher().getRenderer(mc.player).createRenderState(mc.player, 1).nameTag == null, "Own name must be hidden by default");
                for (int x=-1; x<=1; x++) for (int y=100; y<=103; y++) mc.level.setBlock(new BlockPos(x,y,2), Blocks.STONE.defaultBlockState(), 3);
                check(tag(mc) != null, "Vanilla must show names through blocks");
            });
            sp.getServer().runCommand("hiddennames blocksHideName true");
            context.waitFor(mc -> ClientPayloadHandler.doBlocksHide());
            context.runOnClient(mc -> check(tag(mc) == null, "Synced block occlusion rule must hide name behind wall"));
            sp.getServer().runCommand("hiddennames blocksHideName false");
            context.waitFor(mc -> !ClientPayloadHandler.doBlocksHide());
            context.runOnClient(mc -> check(tag(mc) != null, "Disabling block occlusion must restore name"));
            sp.getServer().runCommand("hiddennames defaultVisible true");
            sp.getServer().runCommand("hiddennames setName @p reset");
            System.out.println("HiddenNames feature assertions passed: commands, persistence, vanilla control, aliases, hidden, four animations, show-own, occlusion sync");
        }
    }
}
