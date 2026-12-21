package com.anarchyhelper;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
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
    private boolean shulkerHelperEnabled = true;
    private int tickCounter = 0;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("ah")
                .then(ClientCommandManager.literal("help")
                    .executes(context -> {
                        MinecraftClient client = context.getSource().getClient();
                        if (client.player != null) {
                            client.player.sendMessage(Text.literal("§6=== AnarchyHelper v2.1 ==="), false);
                            client.player.sendMessage(Text.literal("§eСтройка: §f/ah base, /ah box, /ah trap, /ah wall, /ah platform, /ah tower"), false);
                            client.player.sendMessage(Text.literal("§eШалкеры: §f/ah sp, /ah shulker"), false);
                            client.player.sendMessage(Text.literal("§eРежимы: §f/ah scaffold, /ah build"), false);
                            client.player.sendMessage(Text.literal("§eСервер: §f/ah spawn, /ah rtp, /ah kit, /ah ec, /ah home, /ah fix, /ah near, /ah cmd"), false);
                        }
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("sp")
                    .executes(context -> {
                        placeAndOpenShulker(context.getSource().getClient());
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("shulker")
                    .executes(context -> {
                        shulkerHelperEnabled = !shulkerHelperEnabled;
                        context.getSource().sendFeedback(Text.literal("§6[AH] §fПомощник по шалкерам: " + (shulkerHelperEnabled ? "§aВКЛ" : "§cВЫКЛ")));
                        return 1;
                    })
                )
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
                .then(ClientCommandManager.literal("base")
                    .executes(context -> {
                        buildBase(context.getSource().getClient());
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("trap")
                    .executes(context -> {
                        buildTrap(context.getSource().getClient());
                        return 1;
                    })
                )
                .then(ClientCommandManager.literal("tower")
                    .executes(context -> {
                        buildTower(context.getSource().getClient());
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
                .then(ClientCommandManager.literal("near")
                    .executes(context -> {
                        sendServerCommand(context.getSource().getClient(), "near");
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
private void placeAndOpenShulker(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null) return;
        int shulkerSlot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock) {
                shulkerSlot = i;
                break;
            }
        }
        if (shulkerSlot == -1) {
            client.player.sendMessage(Text.literal("§6[AH] §cВ хотбаре нет шалкера!"), false);
            return;
        }
        client.player.getInventory().selectedSlot = shulkerSlot;
        Direction forward = client.player.getHorizontalFacing();
        BlockPos target = client.player.getBlockPos().offset(forward);
        if (!client.world.getBlockState(target).isReplaceable()) target = target.up();
        if (client.world.getBlockState(target).isReplaceable()) {
            Vec3d hitVec = Vec3d.ofCenter(target);
            BlockHitResult placeHit = new BlockHitResult(hitVec, Direction.UP, target, false);
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, placeHit);
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, placeHit);
            client.player.swingHand(Hand.MAIN_HAND);
            client.player.sendMessage(Text.literal("§6[AH] §aШалкер поставлен и открыт!"), false);
        } else {
            client.player.sendMessage(Text.literal("§6[AH] §cНет места перед вами!"), false);
        }
    }

    private boolean isShulker(Block block) {
        return block instanceof ShulkerBoxBlock;
    }

    private boolean selectBlocksInHotbar(MinecraftClient client, boolean preferObsidian) {
        if (client.player == null) return false;
        ItemStack mainHand = client.player.getMainHandStack();
        if (!preferObsidian && mainHand.getItem() instanceof BlockItem blockItem && !isShulker(blockItem.getBlock())) {
            return true;
        }
        int fallbackSlot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.getItem() instanceof BlockItem blockItem && !isShulker(blockItem.getBlock())) {
                if (preferObsidian && blockItem.getBlock() == Blocks.OBSIDIAN) {
                    client.player.getInventory().selectedSlot = i;
                    return true;
                }
                if (fallbackSlot == -1) fallbackSlot = i;
            }
        }
        if (fallbackSlot != -1) {
            client.player.getInventory().selectedSlot = fallbackSlot;
            return true;
        }
        client.player.sendMessage(Text.literal("§6[AH] §cНет строительных блоков в хотбаре!"), false);
        return false;
    }

    private int placeBlocksAt(MinecraftClient client, List<BlockPos> positions) {
        if (client.player == null || client.world == null || client.interactionManager == null) return 0;
        int placed = 0;
        for (BlockPos target : positions) {
            ItemStack current = client.player.getMainHandStack();
            if (!(current.getItem() instanceof BlockItem b) || isShulker(b.getBlock())) {
                if (!selectBlocksInHotbar(client, false)) break;
            }
            if (client.world.getBlockState(target).isReplaceable()) {
                Vec3d hitVec = Vec3d.ofCenter(target);
                BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, target, false);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hitResult);
                placed++;
            }
        }
        if (placed > 0) client.player.swingHand(Hand.MAIN_HAND);
        return placed;
    }

    private void buildBox(MinecraftClient client) {
        if (!selectBlocksInHotbar(client, true)) return;
        BlockPos c = client.player.getBlockPos();
        List<BlockPos> list = List.of(
            c.north(), c.south(), c.east(), c.west(),
            c.north().up(), c.south().up(), c.east().up(), c.west().up(),
            c.up(2)
        );
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aКоробка построена (блоков: " + placed + ")"), false);
    }

    private void buildBase(MinecraftClient client) {
        if (!selectBlocksInHotbar(client, false)) return;
        BlockPos center = client.player.getBlockPos();
        Direction forward = client.player.getHorizontalFacing();
        List<BlockPos> list = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                list.add(center.add(x, -1, z));
                list.add(center.add(x, 3, z));
            }
        }
        BlockPos doorBottom = center.offset(forward, 2);
        BlockPos doorTop = doorBottom.up();
        for (int y = 0; y < 3; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                        BlockPos wallPos = center.add(x, y, z);
                        if (!wallPos.equals(doorBottom) && !wallPos.equals(doorTop)) list.add(wallPos);
                    }
                }
            }
        }
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aМини-база 5x5 построена (блоков: " + placed + ")"), false);
    }

    private void buildTrap(MinecraftClient client) {
        if (!selectBlocksInHotbar(client, true)) return;
        Direction forward = client.player.getHorizontalFacing();
        BlockPos trapCenter = client.player.getBlockPos().offset(forward, 3);
        List<BlockPos> list = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            list.add(trapCenter.north().up(y));
            list.add(trapCenter.south().up(y));
            list.add(trapCenter.east().up(y));
            list.add(trapCenter.west().up(y));
        }
        list.add(trapCenter.up(3));
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aТрапка поставлена (блоков: " + placed + ")"), false);
    }

    private void buildTower(MinecraftClient client) {
        if (!selectBlocksInHotbar(client, false)) return;
        BlockPos base = client.player.getBlockPos();
        List<BlockPos> list = new ArrayList<>();
        for (int y = 0; y < 8; y++) list.add(base.up(y));
        client.player.setPosition(client.player.getX(), client.player.getY() + 8.1, client.player.getZ());
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aСтолб построен (блоков: " + placed + ")"), false);
    }

    private void buildWall(MinecraftClient client) {
        if (!selectBlocksInHotbar(client, false)) return;
        BlockPos base = client.player.getBlockPos();
        Direction forward = client.player.getHorizontalFacing();
        Direction right = forward.rotateYClockwise();
        BlockPos wallCenter = base.offset(forward, 2);
        List<BlockPos> list = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) list.add(wallCenter.offset(right, x).up(y));
        }
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aСтена 3x3 построена (блоков: " + placed + ")"), false);
    }

    private void buildPlatform(MinecraftClient client) {
        if (!selectBlocksInHotbar(client, false)) return;
        BlockPos under = client.player.getBlockPos().down();
        List<BlockPos> list = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) list.add(under.add(x, 0, z));
        }
        int placed = placeBlocksAt(client, list);
        client.player.sendMessage(Text.literal("§6[AH] §aПлатформа 3x3 построена (блоков: " + placed + ")"), false);
    }

    private void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (scaffoldEnabled && client.interactionManager != null && selectBlocksInHotbar(client, false)) {
            BlockPos under = client.player.getBlockPos().down();
            if (client.world.getBlockState(under).isReplaceable()) {
                Vec3d hitVec = Vec3d.ofCenter(under);
                BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.UP, under, false);
                client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hitResult);
                client.player.swingHand(Hand.MAIN_HAND);
            }
        }
        if (autoBuildEnabled && client.interactionManager != null) {
            ItemStack current = client.player.getMainHandStack();
            if (current.getItem() instanceof BlockItem b && !isShulker(b.getBlock())) {
                HitResult hit = client.crosshairTarget;
                if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, (BlockHitResult) hit);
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
                        client.world.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, 0.05, 0);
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
            
