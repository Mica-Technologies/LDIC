package com.micatechnologies.minecraft.ldic.theme;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.micatechnologies.minecraft.ldic.expr.Function;
import com.micatechnologies.minecraft.ldic.expr.Scope;
import com.micatechnologies.minecraft.ldic.expr.Type;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Every built-in theme must compile with zero problems. The host scope here stubs the names
 * the client's HostBindings declares; keep the two lists in step.
 */
class BuiltinThemesTest {

    private static final String[] THEMES = {"classic", "horizon", "launcher", "premiere"};

    private static Scope hostStub() {
        Scope s = Scope.withLibrary().child();
        for (String n : new String[] {"time", "delta", "frame", "fps", "screen_time", "screen_width", "screen_height",
                "gui_width", "gui_height", "gui_scale", "ui_scale", "mouse_x", "mouse_y",
                "mem.used", "mem.total", "mem.max", "mem.free", "mod_count", "foreign_buttons"}) {
            s.declare(n, Type.NUMBER);
        }
        for (String n : new String[] {"screen", "mc_version", "forge_version", "username", "pack_name", "pack_version"}) {
            s.declare(n, Type.STRING);
        }
        s.declare("is_demo", Type.BOOL);
        s.declare("in_world", Type.BOOL);
        s.declare("singleplayer", Type.BOOL);
        s.declare("lan_open", Type.BOOL);
        s.declare("cheats", Type.BOOL);
        s.declare("status", Type.STRING);
        s.declare("status_detail", Type.STRING);
        s.declare("status_progress", Type.NUMBER);
        s.define(Function.num("option_value", false, a -> 0.5, Type.STRING));
        s.define(Function.str("option_text", false, a -> "FOV: 70", Type.STRING));
        s.define(Function.bool("option_on", false, a -> true, Type.STRING));
        s.define(Function.str("difficulty_text", false, a -> "Difficulty: Easy"));
        s.define(Function.bool("can_change_difficulty", false, a -> true));
        s.declare("reduced_motion", Type.BOOL);
        s.define(Function.bool("mod_loaded", false, a -> false, Type.STRING));
        s.define(Function.str("translate", false, a -> a[0].str(), Type.STRING));
        s.define(Function.bool("has_translation", false, a -> true, Type.STRING));
        s.define(Function.str("splash", false, a -> "splash"));
        s.define(Function.bool("server_online", false, a -> true, Type.STRING));
        s.define(Function.num("server_players", false, a -> 3, Type.STRING));
        s.define(Function.num("server_max_players", false, a -> 20, Type.STRING));
        s.define(Function.str("server_motd", false, a -> "motd", Type.STRING));
        s.define(Function.num("server_ping", false, a -> 40, Type.STRING));
        s.define(Function.str("web_text", false, a -> "", Type.STRING));
        s.define(Function.str("web_line", false, a -> "", Type.STRING, Type.NUMBER));
        s.define(Function.num("web_line_count", false, a -> 0, Type.STRING));
        s.define(Function.str("branding", false, a -> "Minecraft 1.12.2"));
        s.define(Function.str("date", false, a -> "2026-01-01", Type.STRING));
        s.define(Function.str("clock", false, a -> "10:04 AM"));
        s.define(Function.str("long_date", false, a -> "Thursday, October 29, 2026"));
        s.define(Function.num("month", false, a -> 1));
        s.define(Function.num("day", false, a -> 1));
        s.define(Function.num("hour", false, a -> 12));
        s.declare("container_title", Type.STRING);
        for (String n : new String[] {"player_health", "player_max_health", "player_food", "player_armor",
                "player_level", "player_xp"}) {
            s.declare(n, Type.NUMBER);
        }
        for (String f : new String[] {"area_x", "area_y", "area_w", "area_h"}) {
            s.define(Function.num(f, false, a -> 10, Type.STRING));
        }
        s.define(Function.bool("has_area", false, a -> true, Type.STRING));
        s.declare("world_selected", Type.BOOL);
        s.declare("world_count", Type.NUMBER);
        s.declare("world_sort", Type.STRING);
        s.declare("server_selected", Type.BOOL);
        s.declare("server_editable", Type.BOOL);
        s.declare("server_count", Type.NUMBER);
        s.declare("mod_selected", Type.BOOL);
        s.declare("mod_configurable", Type.BOOL);
        s.declare("mod_sort", Type.STRING);
        s.define(Function.str("vanilla_text", false, a -> "Button", Type.NUMBER));
        s.define(Function.bool("vanilla_visible", false, a -> true, Type.NUMBER));
        s.define(Function.bool("vanilla_enabled", false, a -> true, Type.NUMBER));
        s.define(Function.bool("field_visible", false, a -> true, Type.NUMBER));
        s.define(Function.str("screen_text", false, a -> "", Type.STRING));
        s.define(Function.bool("screen_flag", false, a -> false, Type.STRING));
        s.define(Function.num("screen_value", false, a -> 0, Type.STRING));
        s.define(Function.num("accent_colour", false, a -> 0xFF4FC3F7L));
        s.define(Function.num("menu_entry_count", false, a -> 2, Type.STRING));
        s.define(Function.str("menu_entry_label", false, a -> "Entry", Type.STRING, Type.NUMBER));
        s.define(Function.str("menu_entry_tooltip", false, a -> "", Type.STRING, Type.NUMBER));
        s.define(Function.bool("menu_entry_enabled", false, a -> true, Type.STRING, Type.NUMBER));
        s.define(Function.str("page_title", false, a -> "Page"));
        s.define(Function.num("page_rows", false, a -> 3));
        s.define(Function.num("page_scroll", false, a -> 0));
        s.define(Function.num("page_fit", false, a -> 3, Type.NUMBER));
        s.define(Function.num("page_fit_wrapped", false, a -> 3, Type.NUMBER, Type.NUMBER, Type.STRING, Type.NUMBER, Type.NUMBER));
        s.define(Function.num("page_row_y", false, a -> 0, Type.NUMBER));
        s.define(Function.num("page_row_height", false, a -> 22, Type.NUMBER));
        s.define(Function.bool("page_more", false, a -> false));
        s.define(Function.bool("page_row_is", false, a -> true, Type.NUMBER, Type.STRING));
        for (String f : new String[] {"page_row_kind", "page_row_label", "page_row_text", "page_row_tooltip", "page_row_lines"}) {
            s.define(Function.str(f, false, a -> "", Type.NUMBER));
        }
        s.define(Function.num("page_row_value", false, a -> 0.5, Type.NUMBER));
        s.define(Function.bool("page_row_on", false, a -> true, Type.NUMBER));
        s.define(Function.bool("page_row_enabled", false, a -> true, Type.NUMBER));
        return s;
    }

    private static final ThemeSource JAR = reference -> {
        String id = reference.startsWith("builtin:") ? reference.substring(8) : reference;
        try (InputStream in = BuiltinThemesTest.class.getResourceAsStream("/assets/ldic/themes/" + id + "/theme.json")) {
            if (in == null) {
                throw new FileNotFoundException(reference);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return new ThemeSource.Document("builtin/" + id, reference, new String(out.toByteArray(), StandardCharsets.UTF_8));
        }
    };

    private static final String[] LOADING_THEMES = {"minimal", "console", "cinematic", "traditional", "notices"};

    /** Stub of client.loading.LoadingBindings; keep in step with it. */
    private static Scope loadingStub() {
        Scope s = Scope.withLibrary().child();
        for (String n : new String[] {"time", "screen_time", "delta", "frame", "screen_width", "screen_height",
                "gui_width", "gui_height", "gui_scale", "ui_scale", "mem.used", "mem.total", "mem.max", "mem.free",
                "progress", "progress_raw", "stage", "stage_count", "eta", "mods_found", "skip_hold", "skip_seconds", "details_open"}) {
            s.declare(n, Type.NUMBER);
        }
        for (String n : new String[] {"status", "sub_status", "task", "mc_version", "forge_version", "java_version", "username", "pack_name", "pack_version"}) {
            s.declare(n, Type.STRING);
        }
        s.declare("reduced_motion", Type.BOOL);
        s.declare("loading_done", Type.BOOL);
        s.declare("details", Type.BOOL);
        s.define(Function.str("tip", false, a -> "tip"));
        s.define(Function.str("tip", false, a -> "tip", Type.NUMBER));
        s.define(Function.num("tip_count", false, a -> 1));
        s.define(Function.num("bar_count", false, a -> 0));
        s.define(Function.str("bar_title", false, a -> "", Type.NUMBER));
        s.define(Function.str("bar_message", false, a -> "", Type.NUMBER));
        s.define(Function.num("bar_progress", false, a -> 0, Type.NUMBER));
        s.define(Function.num("bar_step", false, a -> 0, Type.NUMBER));
        s.define(Function.num("bar_steps", false, a -> 0, Type.NUMBER));
        s.define(Function.str("clock", false, a -> "10:04 AM"));
        s.define(Function.str("long_date", false, a -> "Thursday, October 29, 2026"));
        s.define(Function.str("date", false, a -> "2026-01-01", Type.STRING));
        s.define(Function.str("duration", true, a -> "1:05", Type.NUMBER));
        return s;
    }

    @Test
    void builtinThemesCompileCleanly() throws IOException {
        for (String id : THEMES) {
            // Menu themes compile over the base layer, as MenuManager loads them.
            ThemeDef t = check(id, hostStub(), true);
            assertNotNull(t.screen("mod_page"), id + " has no mod_page screen from the base layer");
        }
        for (String id : LOADING_THEMES) {
            check(id, loadingStub(), false);
        }
    }

    /** A theme's own mod_page elements override the base layer's by id. */
    @Test
    void themeOverridesBaseLayerById() throws IOException {
        Problems p = new Problems();
        com.google.gson.JsonObject theme = Json.parse("{\"ldic\":1,\"elements\":[],\"screens\":{\"mod_page\":{\"elements\":["
                + "{\"id\":\"page_dim\",\"type\":\"rect\",\"colour\":\"#FF112233\"}]}}}").getAsJsonObject();
        com.google.gson.JsonObject merged = ThemeLoader.overBase(JAR, theme, p);
        assertTrue(p.isEmpty(), p.all().toString());
        com.google.gson.JsonArray elements = merged.getAsJsonObject("screens").getAsJsonObject("mod_page").getAsJsonArray("elements");
        int dims = 0;
        boolean panel = false;
        for (com.google.gson.JsonElement e : elements) {
            String id = e.getAsJsonObject().get("id").getAsString();
            if (id.equals("page_dim")) {
                dims++;
                assertTrue(e.getAsJsonObject().get("colour").getAsString().equals("#FF112233"));
            }
            panel |= id.equals("page_panel");
        }
        assertTrue(dims == 1 && panel, "page_dim overridden in place, the rest of the base kept");
        assertNotNull(ThemeCompiler.compile(merged, hostStub(), p).screen("mod_page"));
        assertTrue(p.isEmpty(), p.all().toString());
    }

    private static ThemeDef check(String id, Scope scope, boolean overBase) throws IOException {
        Problems p = new Problems();
        ThemeLoader.Result r = ThemeLoader.load(JAR, JAR.open("builtin:" + id), p);
        assertNotNull(r, id + ": " + p.all());
        ThemeDef t = ThemeCompiler.compile(overBase ? ThemeLoader.overBase(JAR, r.json, p) : r.json, scope, p);
        assertTrue(p.isEmpty(), id + ": " + p.all());
        assertNotNull(t.screen(id.equals("notices") ? "photosensitivity" : "main"), id);
        return t;
    }
}
