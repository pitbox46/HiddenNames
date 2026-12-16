package github.pitbox46.hiddennames.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import github.pitbox46.hiddennames.data.Animations;
import github.pitbox46.hiddennames.data.NameData;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Player;

public class CommandSetVisible {
    public static ArgumentBuilder<CommandSourceStack, ?> register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        return Commands
                .literal("nameplateVisible")
                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                .then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.argument("boolean", BooleanArgument.bool())
                                .executes(ctx -> {
                                    for (Player player : EntityArgument.getPlayers(ctx, "players")) {
                                        boolean flag = ctx.getArgument("boolean", Boolean.class);
                                        NameData data = NameData.DATA.get(player.getUUID());
                                        if (!flag) {
                                            data.setAnimation(Animations.HIDDEN);
                                        } else if (data.getAnimation().isHidden()) {
                                            data.setAnimation(Animations.NO_ANIMATION);
                                        }
                                    }
                                    NameData.sendSyncData();
                                    return 0;
                                })));
    }
}
