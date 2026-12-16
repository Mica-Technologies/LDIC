package com.micatechnologies.minecraft.ldic.client.menu;

import com.micatechnologies.minecraft.ldic.api.MenuEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/**
 * A mod's {@link MenuEntry} as a button, for every screen whose theme does not draw entries
 * itself: vanilla's look on a vanilla screen, LDIC's flat look (with the theme's accent) on a
 * themed one, where it goes into the theme's area for other mods' buttons.
 */
final class ModEntryButton extends GuiButton {

    final MenuEntry entry;
    private final boolean themed;

    ModEntryButton(int id, int x, int y, MenuEntry entry, boolean themed) {
        super(id, x, y, 150, 20, ModMenus.label(entry));
        this.entry = entry;
        this.themed = themed;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        if (!visible) {
            return;
        }
        displayString = ModMenus.label(entry);
        enabled = ModMenus.enabled(entry);
        if (!themed) {
            super.drawButton(mc, mouseX, mouseY, partialTicks);
            return;
        }
        hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        FlatButton.draw(mc, this, mouseX, mouseY);
    }
}
