package com.anarchyhelper;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.PickaxeItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public class AnarchyHelperClient implements ClientModInitializer {

    private boolean autoBuildEnabled = false;
    private boolean scaffoldEnabled = false;
    private boolean shulkerHelperEnabled = false;
    private int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("ah")
                .then(ClientCommandManager.literal("build")
                    .executes(context -> {
                        autoBuildEnabled = !autoBuildEnabled;
                        context.getSource().sendFeedback(Text.literal("§6[AH] §fАвто-стройка по прицелу: " + (autoBuildEnabled ? "§aВКЛ" : "§cВЫКЛ")));
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("scaffold")
                    .executes(context -> {
                        scaffoldEnabled = !scaffoldEnabled;
                        context.getSource().sendFeedback(Text.literal("§6[AH] §fАвто-мост под ногами: " + (scaffoldEnabled ? "§aВКЛ" : "§cВЫКЛ")));
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("box")
                    .executes(context -> {
                        buildBox(context.getSource().getClient());
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("wall")
                    .executes(context -> {
                        buildWall(context.getSource().getClient());
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("platform")
                    .executes(context -> {
                        buildPlatform(context.getSource().getClient());
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("shulker")
                    .executes(context -> {
                        shulkerHelperEnabled = !shulkerHelperEnabled;
                        context.getSource().sendFeedback(Text.literal("§6[AH] §fПоиск шалкеров: " + (shulkerHelperEnabled ? "§aВКЛ" : "§cВЫКЛ")));
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("spawn")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "spawn");
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("rtp")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "rtp");
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("kit")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "kit");
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("ec")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "ec");
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("home")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "home");
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("fix")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "fix");
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("cmd")
                    .then(ClientCommandManager.argument("command", StringArgumentType.greedyString())
                        .executes(context -> {
                            String cmd = StringArgumentType.getString(context, "command");
                            sendServerCommand(context.getSource().getClient(), cmd);
                            return 1;
                        })
                    )
                )
            );
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
    }

    private void sendServerCommand(MinecraftClient client, String command) {
        if (client.player != null && client.player.networkHandler != null) {
            client.player.networkHandler.sendChatCommand(command);
        }
    }

    private boolean hasBlocksInHand(MinecraftClient client) {
        if (client.player == null || !(client.player.getMainHandStack().getItem() instanceof BlockItem)) {
            if (client.player != null) {
                client.player.sendMessage(Text.literal("§6[AH] §cВозьмите блоки в основную руку!"), false);
            }
            return false;
        }
        return true;
    }

    private int placeBlocksAt(MinecraftClient client, List<BlockPos> positions) {
        if (client.player == null || client.world == null || client.interactionManager == null) return 0;
        int placed = 0;
        for (BlockPos target : positions) {
            if (client.world.getBlockState(target).isReplaceable()) {
                Vec3d hitVec = Vec3d.ofCenter(target);
                BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, target, false);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hitResult);
                placed++;
            }
        }
        if (placed > 0) {
            client.player.swingHand(Hand.MAIN_HAND);
        }
        return placed;
    }

    private void buildBox(MinecraftClient client) {
        if (!hasBlocksInHand(client)) return;
        BlockPos c = client.player.getBlockPos();
        List<BlockPos> list = List.of(
            c.north(), c.south(), c.east(), c.west(),
            c.north().up(), c.south().up(), c.east().up(), c.west().up(),
            c.up(2)
        );
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aКоробка построена (блоков: " + placed + ")"), false);
    }

    private void buildWall(MinecraftClient client) {
        if (!hasBlocksInHand(client)) return;
        BlockPos base = client.player.getBlockPos();
        Direction forward = client.player.getHorizontalFacing();
        Direction right = forward.rotateYClockwise();
        BlockPos wallCenter = base.offset(forward, 2);

        List<BlockPos> list = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                list.add(wallCenter.offset(right, x).up(y));
            }
        }
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aСтена 3x3 построена (блоков: " + placed + ")"), false);
    }

    private void buildPlatform(MinecraftClient client) {
        if (!hasBlocksInHand(client)) return;
        BlockPos under = client.player.getBlockPos().down();
        List<BlockPos> list = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                list.add(under.add(x, 0, z));
            }
        }
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aПлатформа 3x3 построена (блоков: " + placed + ")"), false);
    }

    private void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        if (scaffoldEnabled && client.interactionManager != null) {
            if (client.player.getMainHandStack().getItem() instanceof BlockItem) {
                BlockPos under = client.player.getBlockPos().down();
                if (client.world.getBlockState(under).isReplaceable()) {
                    Vec3d hitVec = Vec3d.ofCenter(under);
                    BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, under, false);
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hitResult);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
            }
        }

        if (autoBuildEnabled && client.interactionManager != null) {
            if (client.player.getMainHandStack().getItem() instanceof BlockItem) {
                HitResult hit = client.crosshairTarget;
                if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
                    BlockHitResult blockHit = (BlockHitResult) hit;
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, blockHit);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
            }
        }

        if (shulkerHelperEnabled) {
            tickCounter++;
          if (tickCounter % 10 == 0) {
BlockPos playerPos = client.player.getBlockPos();
for (BlockPos pos : BlockPos.iterateOutwards(playerPos, 16, 16, 16)) {
if (client.world.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock) {
client.world.addParticle(
ParticleTypes.END_ROD,
pos.getX() + 0.5,
pos.getY() + 1.2,
pos.getZ() + 0.5,
0, 0.05, 0
);
}
}
}
HitResult hit = client.crosshairTarget;
if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
BlockPos targetPos = ((BlockHitResult) hit).getBlockPos();
if (client.world.getBlockState(targetPos).getBlock() instanceof ShulkerBoxBlock) {
for (int i = 0; i < 9; i++) {
if (client.player.getInventory().getStack(i).getItem() instanceof PickaxeItem) {
client.player.getInventory().selectedSlot = i;
break;
}
}
}
}
}
}
}
