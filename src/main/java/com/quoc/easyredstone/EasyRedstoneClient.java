package com.quoc.easyredstone;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.block.*;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class EasyRedstoneClient implements ClientModInitializer {

    private static boolean enabled = true;
    private static KeyBinding toggleKey;
    private static KeyBinding snapKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.easyredstone.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.easyredstone"
        ));
        snapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.easyredstone.snap",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.easyredstone"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        HudRenderCallback.EVENT.register(this::onHudRender);
    }

    private void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            player.sendMessage(
                    Text.literal("§b[EasyRedstone v1] §fTrạng thái: " + (enabled ? "§aBẬT" : "§7TẮT")),
                    true
            );
        }

        while (snapKey.wasPressed()) {
            if (!enabled) continue;
            snapLookAngle(player);
        }
    }

    private void snapLookAngle(ClientPlayerEntity player) {
        float snappedYaw = Math.round(MathHelper.wrapDegrees(player.getYaw()) / 90.0f) * 90.0f;
        float pitch = player.getPitch();
        float snappedPitch;

        if (pitch > 45.0f) {
            snappedPitch = 90.0f;
        } else if (pitch < -45.0f) {
            snappedPitch = -90.0f;
        } else {
            snappedPitch = 0.0f;
        }

        player.setYaw(snappedYaw);
        player.setPitch(snappedPitch);

        Direction face = Direction.getEntityFacing(player);
        player.sendMessage(
                Text.literal("§a[EasyRedstone v1] §fHướng mặt: §e" + face.asString().toUpperCase()),
                true
        );
    }

    private void onHudRender(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.world == null || client.options.hudHidden) return;

        ClientPlayerEntity player = client.player;
        List<String> lines = new ArrayList<>();
        lines.add("§b§lEasyRedstone v1 §7[R: Tắt/Bật | G: Căn góc]");

        ItemStack held = player.getMainHandStack();
        if (!held.isEmpty() && held.getItem() instanceof BlockItem bi) {
            Block heldBlock = bi.getBlock();
            if (heldBlock instanceof PistonBlock || heldBlock instanceof HopperBlock || heldBlock instanceof CrafterBlock) {
                lines.add("§aMặt " + heldBlock.getName().getString() + ": §e§l" + Direction.getEntityFacing(player).asString().toUpperCase());
            }
        }

        if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = client.world.getBlockState(pos);
            Block block = state.getBlock();

            lines.add("§e" + block.getName().getString() + " §7| Power: §c" + client.world.getReceivedRedstonePower(pos));

            if (block instanceof RedstoneWireBlock && state.contains(Properties.POWER)) {
                lines.add("§fDây: §c" + state.get(Properties.POWER) + "/15");
            } else if (block instanceof RepeaterBlock && state.contains(Properties.DELAY)) {
                lines.add("§fRepeater: §b" + state.get(Properties.DELAY) + " tick");
            } else if (block instanceof ComparatorBlock && state.contains(Properties.COMPARATOR_MODE)) {
                lines.add("§fComparator: §b" + (state.get(Properties.COMPARATOR_MODE) == ComparatorMode.SUBTRACT ? "Subtract" : "Compare"));
            }

            if (state.contains(Properties.FACING)) {
                lines.add("§fHướng: §a" + state.get(Properties.FACING).asString().toUpperCase());
            } else if (state.contains(Properties.HORIZONTAL_FACING)) {
                lines.add("§fHướng: §a" + state.get(Properties.HORIZONTAL_FACING).asString().toUpperCase());
            }
        }

        TextRenderer tr = client.textRenderer;
        int x = 8, y = 8, lineHeight = 11, width = 150;
        for (String line : lines) {
            width = Math.max(width, tr.getWidth(line) + 10);
        }
        int height = lines.size() * lineHeight + 6;

        context.fill(x, y, x + width, y + height, 0x88000000);
        context.drawBorder(x, y, width, height, 0x6633DDFF);

        int cy = y + 4;
        for (String line : lines) {
            context.drawText(tr, line, x + 5, cy, 0xFFFFFF, true);
            cy += lineHeight;
        }
    }
}
