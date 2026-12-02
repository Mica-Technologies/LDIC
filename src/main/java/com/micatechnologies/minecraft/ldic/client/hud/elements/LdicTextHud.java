package com.micatechnologies.minecraft.ldic.client.hud.elements;

import cc.polyfrost.oneconfig.hud.SingleTextHud;
import cc.polyfrost.oneconfig.libs.universal.UMatrixStack;
import com.micatechnologies.minecraft.ldic.client.hud.HudReservations;

/**
 * Base of LDIC's text HUDs: OneConfig's {@link SingleTextHud}, drawn out of the HUD areas other
 * mods reserve ({@link HudReservations}). The offset only moves where a frame is drawn; the
 * position the player saved is never changed, and the HUD editor shows the saved position.
 */
public abstract class LdicTextHud extends SingleTextHud {

    /** This frame's offset; never saved. */
    private transient float nudgeX;
    private transient float nudgeY;
    private transient boolean drawn;

    protected LdicTextHud(String title, boolean enabled, int x, int y) {
        super(title, enabled, x, y);
    }

    @Override
    public void drawAll(UMatrixStack matrices, boolean example) {
        nudgeX = example ? 0 : HudReservations.dx(this);
        nudgeY = example ? 0 : HudReservations.dy(this);
        drawn = false;
        super.drawAll(matrices, example);
        if (drawn && !example) {
            HudReservations.report(this, position.getX(), position.getY(), position.getWidth(), position.getHeight());
        }
    }

    @Override
    protected void drawBackground(float x, float y, float width, float height, float scale) {
        super.drawBackground(x + nudgeX, y + nudgeY, width, height, scale);
    }

    @Override
    public void draw(UMatrixStack matrices, float x, float y, float scale, boolean example) {
        drawn = true;
        super.draw(matrices, x + nudgeX, y + nudgeY, scale, example);
    }
}
