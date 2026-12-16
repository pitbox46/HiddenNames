package github.pitbox46.hiddennames.test;

import github.pitbox46.hiddennames.Config;
import github.pitbox46.hiddennames.data.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public class HiddenNamesServerTest {
    @GameTest
    public void defaultsAndPersistence(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        boolean original = Config.DEFAULT_VISIBLE.get();
        try {
            Config.DEFAULT_VISIBLE.set(false);
            helper.assertTrue(new NameData(player).getAnimation().isHidden(), "Hidden default must apply to new player data");
            Config.DEFAULT_VISIBLE.set(true);
            helper.assertTrue(!new NameData(player).getAnimation().isHidden(), "Visible default must apply to new player data");
            var data = new NameData(player.getUUID(), Component.literal("Saved alias").withColor(0x123456), Animations.CYCLE);
            var restored = NameData.deserialize(data.serialize(new com.google.gson.JsonObject()));
            helper.assertTrue(restored.getUuid().equals(data.getUuid()), "UUID must round-trip");
            helper.assertTrue(restored.getDisplayName().equals(data.getDisplayName()), "Styled name must round-trip");
            helper.assertTrue(restored.getAnimation() == Animations.CYCLE, "Animation must round-trip");
            var server = helper.getLevel().getServer();
            var source = server.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.ALL);
            var dispatcher = new com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack>();
            github.pitbox46.hiddennames.commands.ModCommands.register(dispatcher, null);
            var root = dispatcher.getRoot().getChild("hiddennames");
            int originalLevel = Config.CHANGE_OWN_NAME_LEVEL.get();
            try {
                Config.CHANGE_OWN_NAME_LEVEL.set(2);
                helper.assertTrue(!root.getChild("setName").canUse(source), "Ordinary players cannot rename at permission level two");
                Config.CHANGE_OWN_NAME_LEVEL.set(0);
                helper.assertTrue(root.getChild("setName").canUse(source), "Permission setting must be read when command is used");
                helper.assertTrue(!root.getChild("nameplateVisible").canUse(source), "Visibility command requires gamemaster permission");
            } finally {
                Config.CHANGE_OWN_NAME_LEVEL.set(originalLevel);
            }
            helper.succeed();
        } finally {
            Config.DEFAULT_VISIBLE.set(original);
        }
    }
}
