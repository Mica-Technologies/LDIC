package com.micatechnologies.minecraft.ldic.client.hud.elements;


/** Lifetime click count (this session). Reads from {@link HudStateTracker}. Modeled on
 *  EvergreenHUD's click-counter ("CCounter") element. */
public class ClickCounterHud extends LdicTextHud {

    public ClickCounterHud() {
        super("Clicks", false, 5, 5);
    }

    @Override
    protected String getText(boolean example) {
        if (example) {
            return "4,219";
        }
        return String.format("%,d", HudStateTracker.lifetimeClicks);
    }
}
