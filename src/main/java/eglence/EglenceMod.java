package eglence;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.lwjgl.glfw.GLFW;

public class EglenceMod implements ClientModInitializer {
    private static final int MESAFE = 24; // tarama yaricapi (blok)

    private record Bulunan(BlockPos pos, int renk, boolean sandik) {}

    private final List<Bulunan> liste = new ArrayList<>();
    private KeyMapping xrayTusu, sandikTusu, ucmaTusu;
    private boolean xray, sandik, ucma;
    private int sayac;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category kategori = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("eglencemod", "genel"));
        xrayTusu = tus("key.eglencemod.xray", GLFW.GLFW_KEY_R, kategori);
        sandikTusu = tus("key.eglencemod.sandik", GLFW.GLFW_KEY_B, kategori);
        ucmaTusu = tus("key.eglencemod.ucma", GLFW.GLFW_KEY_V, kategori);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private KeyMapping tus(String ad, int kod, KeyMapping.Category kategori) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping(ad, InputConstants.Type.KEYSYM, kod, kategori));
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            liste.clear();
            return;
        }
        while (xrayTusu.consumeClick()) {
            xray = !xray;
            sayac = 0;
            mesaj(mc, "X-ray", xray);
        }
        while (sandikTusu.consumeClick()) {
            sandik = !sandik;
            sayac = 0;
            mesaj(mc, "Sandik gosterici", sandik);
        }
        while (ucmaTusu.consumeClick()) {
            ucma = !ucma;
            if (!ucma && !mc.player.isCreative() && !mc.player.isSpectator()) {
                mc.player.getAbilities().mayfly = false;
                mc.player.getAbilities().flying = false;
            }
            mesaj(mc, "Ucma", ucma);
        }

        if (ucma) mc.player.getAbilities().mayfly = true; // cift zipla = uc

        if (!xray && !sandik) {
            liste.clear();
            return;
        }
        if (sayac-- <= 0) {
            sayac = 20; // saniyede bir tara
            tara(mc);
        }
        try (var ignored = mc.collectPerTickGizmos()) {
            for (Bulunan b : liste) {
                if (b.sandik() ? sandik : xray) {
                    Gizmos.cuboid(new AABB(b.pos()), GizmoStyle.stroke(b.renk())).setAlwaysOnTop();
                }
            }
        }
    }

    private void tara(Minecraft mc) {
        liste.clear();
        BlockPos merkez = mc.player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(
                merkez.offset(-MESAFE, -MESAFE, -MESAFE), merkez.offset(MESAFE, MESAFE, MESAFE))) {
            BlockState s = mc.level.getBlockState(p);
            if (s.isAir()) continue;
            Block blok = s.getBlock();
            if (blok instanceof ChestBlock || blok instanceof EnderChestBlock
                    || blok instanceof BarrelBlock || blok instanceof ShulkerBoxBlock) {
                if (sandik) liste.add(new Bulunan(p.immutable(), 0xFFFFA500, true));
            } else if (xray) {
                int renk = cevherRengi(s);
                if (renk != 0) liste.add(new Bulunan(p.immutable(), renk, false));
            }
        }
    }

    // Renkler ARGB. Komur ve bakir bilerek yok, ekran dolmasin.
    private int cevherRengi(BlockState s) {
        if (s.is(BlockTags.DIAMOND_ORES)) return 0xFF00FFFF;
        if (s.is(BlockTags.EMERALD_ORES)) return 0xFF00FF00;
        if (s.is(BlockTags.GOLD_ORES)) return 0xFFFFFF00;
        if (s.is(BlockTags.IRON_ORES)) return 0xFFD8AF93;
        if (s.is(BlockTags.REDSTONE_ORES)) return 0xFFFF0000;
        if (s.is(BlockTags.LAPIS_ORES)) return 0xFF3060FF;
        if (s.is(Blocks.ANCIENT_DEBRIS)) return 0xFFFF00FF;
        return 0;
    }

    private void mesaj(Minecraft mc, String ad, boolean acik) {
        mc.player.displayClientMessage(Component.literal(ad + (acik ? ": ACIK" : ": KAPALI")), true);
    }
}
