package com.micatechnologies.minecraft.ldic.client.menu;

import com.micatechnologies.minecraft.ldic.client.inventory.InventoryStyle;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiOptionButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.client.config.GuiButtonExt;

/**
 * LDIC's flat look for a button on a themed screen: a translucent box with the theme's accent
 * down its left edge. Mod entries use it, and so do the plain text buttons other mods add to a
 * themed screen, which would otherwise show the resource pack's button over the theme.
 */
final class FlatButton {

    private static final Map<Class<?>, Boolean> PLAIN = new HashMap<>();

    private FlatButton() {
    }

    /**
     * Whether a button is a text button that draws as vanilla's does, so that drawing it flat
     * loses nothing. A class with its own drawing (an icon, a slider's knob, a colour of its
     * own) keeps it.
     */
    static boolean plain(GuiButton b) {
        Boolean known = PLAIN.get(b.getClass());
        if (known == null) {
            known = plainClass(b.getClass());
            PLAIN.put(b.getClass(), known);
        }
        return known;
    }

    private static boolean plainClass(Class<?> c) {
        try {
            for (; c != null && c != GuiButton.class; c = c.getSuperclass()) {
                if (c == GuiButtonExt.class || c == GuiOptionButton.class) {
                    continue;
                }
                for (Method m : c.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    // By signature, so it holds for development and obfuscated names alike:
                    // drawButton, mouseDragged (where a slider draws its knob) and getHoverState.
                    boolean draws = m.getReturnType() == void.class && p.length == 4 && p[0] == Minecraft.class && p[1] == int.class
                            && p[2] == int.class && p[3] == float.class;
                    boolean drags = m.getReturnType() == void.class && p.length == 3 && p[0] == Minecraft.class && p[1] == int.class
                            && p[2] == int.class;
                    boolean hoverState = m.getReturnType() == int.class && p.length == 1 && p[0] == boolean.class;
                    if (draws || drags || hoverState) {
                        return false;
                    }
                }
            }
            return c == GuiButton.class;
        } catch (Throwable t) {
            // A class that refers to something not installed: leave its drawing to it.
            return false;
        }
    }

    /** Draws the button's box and label at its own position and size, in GUI pixels. */
    static void draw(Minecraft mc, GuiButton b, int mouseX, int mouseY) {
        if (!b.visible) {
            return;
        }
        boolean hot = b.enabled && mouseX >= b.x && mouseY >= b.y && mouseX < b.x + b.width && mouseY < b.y + b.height;
        int accent = InventoryStyle.accent();
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, 1);
        Gui.drawRect(b.x, b.y, b.x + b.width, b.y + b.height, hot ? 0x60FFFFFF : 0x30FFFFFF);
        Gui.drawRect(b.x, b.y, b.x + 2, b.y + b.height, InventoryStyle.alpha(accent, hot ? 0xFF : 0x90));
        String text = mc.fontRenderer.trimStringToWidth(b.displayString == null ? "" : b.displayString, Math.max(0, b.width - 10));
        int colour = !b.enabled ? 0xFF808890 : hot ? 0xFFFFFFFF : 0xFFE0E4E8;
        GlStateManager.enableBlend();
        mc.fontRenderer.drawString(text, b.x + (b.width - mc.fontRenderer.getStringWidth(text)) / 2, b.y + (b.height - 8) / 2, colour);
        GlStateManager.color(1, 1, 1, 1);
    }
}
