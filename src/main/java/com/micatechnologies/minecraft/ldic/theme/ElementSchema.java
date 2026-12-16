package com.micatechnologies.minecraft.ldic.theme;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The element types a theme can use and the properties each accepts. This table is the single
 * source of truth for the theme format: the compiler validates against it, and the authoring
 * docs must match it.
 */
public final class ElementSchema {

    /** How a property's JSON value is read. */
    public enum Kind {
        /** Number literal or number expression. */
        NUMBER,
        /** Bool literal or bool expression. */
        BOOL,
        /** Number, {@code "#RRGGBB"}/{@code "#AARRGGBB"}, or a number expression. */
        COLOUR,
        /** Text with {@code {expr}} interpolation. */
        TEXT,
        /** Array of TEXT values. */
        TEXT_LIST,
        /** One of a fixed set of words; not an expression. */
        ENUM,
        /** Free-form static string (font names); not an expression. */
        STATIC,
        /** Static true/false; not an expression. */
        FLAG,
        /** Four numbers {@code [u0, v0, u1, v1]}, each a number or expression. */
        UV
    }

    public static final class Prop {
        public final String name;
        public final Kind kind;
        /** Default JSON-ish value (Number, Boolean, String) or null for "optional, no default". */
        public final Object def;
        public final List<String> values;

        Prop(String name, Kind kind, Object def, String... values) {
            this.name = name;
            this.kind = kind;
            this.def = def;
            this.values = Arrays.asList(values);
        }
    }

    /** Keys every element accepts; handled by the compiler directly. */
    public static final Set<String> COMMON = new HashSet<>(Arrays.asList(
            "type", "id", "anchor", "pivot", "x", "y", "width", "height", "visible", "opacity",
            "rotation", "scale", "z", "children", "action", "tooltip", "sound_hover", "sound_press",
            "enabled", "hover_time"));

    /** Keys whose string values are asset paths, resolved relative to the declaring theme file. */
    public static final Set<String> ASSET_KEYS = new HashSet<>(Arrays.asList(
            "image", "hover_image", "images", "icon", "font", "title_font", "tracks"));

    private static final Map<String, Map<String, Prop>> TYPES = new LinkedHashMap<>();
    private static final Map<String, String> ALIASES = new HashMap<>();

    static {
        type("rect",
                new Prop("colour", Kind.COLOUR, 0x00000000L),
                new Prop("colour_bottom", Kind.COLOUR, null),
                new Prop("gradient", Kind.ENUM, "vertical", "vertical", "horizontal"),
                new Prop("border_colour", Kind.COLOUR, null),
                new Prop("border_width", Kind.NUMBER, 1),
                new Prop("radius", Kind.NUMBER, 0));
        ALIASES.put("group", "rect");
        ALIASES.put("panel", "rect");

        type("image",
                new Prop("image", Kind.TEXT, null),
                new Prop("hover_image", Kind.TEXT, null),
                new Prop("images", Kind.TEXT_LIST, null),
                new Prop("fit", Kind.ENUM, "stretch", "stretch", "cover", "contain", "tile", "center"),
                new Prop("tint", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("uv", Kind.UV, null),
                new Prop("frames", Kind.NUMBER, 1),
                new Prop("fps", Kind.NUMBER, 10),
                new Prop("frame", Kind.NUMBER, null),
                new Prop("filter", Kind.ENUM, "linear", "linear", "nearest"),
                new Prop("duration", Kind.NUMBER, 6),
                new Prop("fade", Kind.NUMBER, 1),
                new Prop("shuffle", Kind.FLAG, false),
                new Prop("ken_burns", Kind.NUMBER, 0));

        type("text",
                new Prop("text", Kind.TEXT, ""),
                new Prop("font", Kind.STATIC, "minecraft"),
                new Prop("size", Kind.NUMBER, 9),
                new Prop("colour", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("shadow", Kind.BOOL, true),
                new Prop("align", Kind.ENUM, "left", "left", "center", "right"),
                new Prop("wrap", Kind.FLAG, false),
                new Prop("line_spacing", Kind.NUMBER, 1));

        type("panorama",
                new Prop("images", Kind.TEXT, "minecraft:textures/gui/title/background/panorama_#.png"),
                new Prop("speed", Kind.NUMBER, 2),
                new Prop("angle", Kind.NUMBER, null),
                new Prop("pitch", Kind.NUMBER, null),
                new Prop("fov", Kind.NUMBER, 85),
                new Prop("blur", Kind.NUMBER, 0),
                new Prop("tint", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("filter", Kind.ENUM, "linear", "linear", "nearest"));

        type("button",
                new Prop("text", Kind.TEXT, ""),
                new Prop("font", Kind.STATIC, "minecraft"),
                new Prop("size", Kind.NUMBER, 9),
                new Prop("style", Kind.ENUM, "vanilla", "vanilla", "flat", "image", "none"),
                new Prop("colour", Kind.COLOUR, 0xA0000000L),
                new Prop("hover_colour", Kind.COLOUR, null),
                new Prop("pressed_colour", Kind.COLOUR, null),
                new Prop("disabled_colour", Kind.COLOUR, null),
                new Prop("text_colour", Kind.COLOUR, 0xFFE0E0E0L),
                new Prop("hover_text_colour", Kind.COLOUR, 0xFFFFFFA0L),
                new Prop("disabled_text_colour", Kind.COLOUR, 0xFFA0A0A0L),
                new Prop("border_colour", Kind.COLOUR, null),
                new Prop("hover_border_colour", Kind.COLOUR, null),
                new Prop("border_width", Kind.NUMBER, 1),
                new Prop("radius", Kind.NUMBER, 0),
                new Prop("image", Kind.TEXT, null),
                new Prop("sheet_rows", Kind.NUMBER, 2),
                new Prop("filter", Kind.ENUM, "linear", "linear", "nearest"),
                new Prop("icon", Kind.TEXT, null),
                new Prop("icon_size", Kind.NUMBER, 16),
                new Prop("icon_tint", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("text_align", Kind.ENUM, "center", "left", "center", "right"),
                new Prop("padding", Kind.NUMBER, 6),
                new Prop("shadow", Kind.BOOL, true),
                new Prop("wrap", Kind.STATIC, null));

        // Drag to set a value. With "option" it is bound to a game option ("FOV",
        // "RENDER_DISTANCE", "sound:master", ...), and value and text default to that option's.
        // With "row" (on the mod_page screen) it sets that row of another mod's page.
        type("slider",
                new Prop("option", Kind.STATIC, null),
                new Prop("row", Kind.NUMBER, null),
                new Prop("value", Kind.NUMBER, null),
                new Prop("text", Kind.TEXT, null),
                new Prop("style", Kind.ENUM, "flat", "flat", "vanilla"),
                new Prop("font", Kind.STATIC, "minecraft"),
                new Prop("size", Kind.NUMBER, 9),
                new Prop("text_colour", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("track_colour", Kind.COLOUR, 0x60000000L),
                new Prop("fill_colour", Kind.COLOUR, 0xFF4FC3F7L),
                new Prop("knob_colour", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("knob_width", Kind.NUMBER, 4),
                new Prop("radius", Kind.NUMBER, 2),
                new Prop("shadow", Kind.BOOL, true));

        // Factories are compiled specially (trigger/count/keep/template); listed for validation.
        type("factory",
                new Prop("trigger", Kind.STATIC, null),
                new Prop("count", Kind.STATIC, null),
                new Prop("max", Kind.STATIC, null),
                new Prop("keep", Kind.STATIC, null),
                new Prop("destroy_when", Kind.STATIC, null),
                new Prop("template", Kind.STATIC, null));

        // Inventory screens only. A cell behind every slot of a group, at the slot's own position
        // (slots belong to the game; a theme decorates around them, it cannot move them).
        type("slots",
                new Prop("group", Kind.ENUM, "all", "all", "player", "main", "hotbar", "armor", "offhand",
                        "crafting", "result", "container", "grid"),
                new Prop("size", Kind.NUMBER, 18),
                new Prop("colour", Kind.COLOUR, 0x50000000L),
                new Prop("border_colour", Kind.COLOUR, null),
                new Prop("border_width", Kind.NUMBER, 1),
                new Prop("radius", Kind.NUMBER, 0),
                new Prop("selected_colour", Kind.COLOUR, null),
                new Prop("selected_border_colour", Kind.COLOUR, null),
                new Prop("image", Kind.TEXT, null),
                new Prop("tint", Kind.COLOUR, 0xFFFFFFFFL),
                new Prop("filter", Kind.ENUM, "nearest", "linear", "nearest"));

        // Inventory screens only: the player, standing in the element's box, looking at the pointer.
        type("player_model",
                new Prop("follow_mouse", Kind.BOOL, true));

        // World and server screens only: the list of worlds or servers as cards, drawn by the
        // screen inside the element's box (with its own search box at the top when "search").
        type("list",
                new Prop("source", Kind.ENUM, "worlds", "worlds", "servers", "mods"),
                new Prop("row_height", Kind.NUMBER, 40),
                new Prop("gap", Kind.NUMBER, 4),
                new Prop("padding", Kind.NUMBER, 6),
                new Prop("radius", Kind.NUMBER, 3),
                new Prop("colour", Kind.COLOUR, 0x40000000L),
                new Prop("hover_colour", Kind.COLOUR, 0x60000000L),
                new Prop("selected_colour", Kind.COLOUR, 0x80000000L),
                new Prop("border_colour", Kind.COLOUR, 0x18FFFFFFL),
                new Prop("selected_border_colour", Kind.COLOUR, 0xFF4FC3F7L),
                new Prop("accent_colour", Kind.COLOUR, 0xFF4FC3F7L),
                new Prop("text_colour", Kind.COLOUR, 0xFFF0F0F0L),
                new Prop("detail_colour", Kind.COLOUR, 0xFF9AA3AEL),
                new Prop("font", Kind.STATIC, "minecraft"),
                new Prop("size", Kind.NUMBER, 9),
                new Prop("search", Kind.FLAG, true),
                new Prop("empty_text", Kind.TEXT, ""));

        // The mod list screen only: the selected mod's logo, name, version, details, links,
        // description and update notes, scrolling with the wheel.
        type("mod_info",
                new Prop("font", Kind.STATIC, "minecraft"),
                new Prop("title_font", Kind.STATIC, null),
                new Prop("size", Kind.NUMBER, 9),
                new Prop("text_colour", Kind.COLOUR, 0xFFF0F0F0L),
                new Prop("detail_colour", Kind.COLOUR, 0xFF9AA3AEL),
                new Prop("accent_colour", Kind.COLOUR, 0xFF4FC3F7L));

        // Skinned vanilla screens only. One of the screen's own buttons (by id), moved into this
        // box and drawn with the button styles; its label, state and click stay vanilla's.
        Map<String, Prop> vanillaButton = new LinkedHashMap<>(TYPES.get("button"));
        vanillaButton.remove("text");
        vanillaButton.remove("wrap");
        vanillaButton.put("button", new Prop("button", Kind.STATIC, null));
        vanillaButton.put("slider_colour", new Prop("slider_colour", Kind.COLOUR, 0xFF4FC3F7L));
        TYPES.put("vanilla_button", vanillaButton);

        // Skinned vanilla screens only. Every vanilla button the theme did not place (except
        // "exclude", a comma list of ids), laid out in columns in this box, button-styled.
        Map<String, Prop> vanillaGrid = new LinkedHashMap<>(vanillaButton);
        vanillaGrid.remove("button");
        vanillaGrid.put("columns", new Prop("columns", Kind.NUMBER, 2));
        vanillaGrid.put("row_height", new Prop("row_height", Kind.NUMBER, 20));
        vanillaGrid.put("gap", new Prop("gap", Kind.NUMBER, 4));
        vanillaGrid.put("exclude", new Prop("exclude", Kind.STATIC, null));
        vanillaGrid.put("fit", new Prop("fit", Kind.FLAG, false));
        vanillaGrid.put("if_no_list", new Prop("if_no_list", Kind.FLAG, false));
        TYPES.put("vanilla_grid", vanillaGrid);

        // Skinned vanilla screens only. One of the screen's scrolling lists (by order, from 0),
        // moved into this box with its dirt background off; scrolling and clicks stay vanilla's.
        // With style_buttons, the buttons inside its rows are drawn with these button styles.
        Map<String, Prop> vanillaList = new LinkedHashMap<>(vanillaButton);
        vanillaList.remove("button");
        vanillaList.put("list", new Prop("list", Kind.STATIC, "0"));
        vanillaList.put("style_buttons", new Prop("style_buttons", Kind.FLAG, false));
        vanillaList.put("gui_pixels", new Prop("gui_pixels", Kind.FLAG, false));
        TYPES.put("vanilla_list", vanillaList);

        // The advancements skin only: the selected tab's map (dragged and wheel-scrolled as in
        // vanilla, in a view the size of this box), and the tabs as a scrolling column of buttons.
        type("advancement_map");

        // Skinned vanilla screens only: the screen's own drawing where vanilla puts it (a book's
        // pages), without the vanilla buttons the theme places; its other vanilla buttons stay in it.
        type("vanilla_screen");
        Map<String, Prop> advancementTabs = new LinkedHashMap<>(vanillaList);
        advancementTabs.remove("list");
        advancementTabs.remove("style_buttons");
        advancementTabs.remove("gui_pixels");
        advancementTabs.put("row_height", new Prop("row_height", Kind.NUMBER, 22));
        advancementTabs.put("gap", new Prop("gap", Kind.NUMBER, 3));
        advancementTabs.put("icon_size", new Prop("icon_size", Kind.NUMBER, 16));
        TYPES.put("advancement_tabs", advancementTabs);

        // Skinned vanilla screens only. One of the screen's own text fields (by order in the
        // screen, from 0), moved into this box; typing and clicking stay vanilla's.
        type("vanilla_field",
                new Prop("field", Kind.STATIC, "0"),
                new Prop("colour", Kind.COLOUR, 0x80000000L),
                new Prop("border_colour", Kind.COLOUR, 0x30FFFFFFL),
                new Prop("focus_colour", Kind.COLOUR, 0xFF4FC3F7L),
                new Prop("text_colour", Kind.COLOUR, 0xFFE0E0E0L),
                new Prop("selection_colour", Kind.COLOUR, 0x804FC3F7L),
                new Prop("font", Kind.STATIC, "minecraft"),
                new Prop("size", Kind.NUMBER, 9),
                new Prop("radius", Kind.NUMBER, 2),
                new Prop("padding", Kind.NUMBER, 5));

        type("foreign_buttons",
                new Prop("layout", Kind.ENUM, "column", "keep", "row", "column"),
                new Prop("spacing", Kind.NUMBER, 4),
                new Prop("align", Kind.ENUM, "start", "start", "center", "end"),
                new Prop("contain", Kind.FLAG, false),
                new Prop("restyle", Kind.FLAG, true));
    }

    private ElementSchema() {
    }

    private static void type(String name, Prop... props) {
        Map<String, Prop> map = new LinkedHashMap<>();
        for (Prop p : props) {
            map.put(p.name, p);
        }
        TYPES.put(name, map);
    }

    /** The canonical type name ({@code panel} → {@code rect}), or null if unknown. */
    public static String canonical(String type) {
        if (type == null) {
            return null;
        }
        String alias = ALIASES.get(type);
        if (alias != null) {
            return alias;
        }
        return TYPES.containsKey(type) ? type : null;
    }

    public static Map<String, Prop> props(String canonicalType) {
        Map<String, Prop> m = TYPES.get(canonicalType);
        return m == null ? Collections.emptyMap() : m;
    }

    public static Set<String> typeNames() {
        Set<String> names = new HashSet<>(TYPES.keySet());
        names.addAll(ALIASES.keySet());
        return names;
    }
}
