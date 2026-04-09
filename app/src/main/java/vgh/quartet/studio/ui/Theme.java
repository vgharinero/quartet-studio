package vgh.quartet.studio.ui;

import java.awt.Color;
import java.awt.Font;

/** Catppuccin Mocha palette + shared fonts. Single source of truth for all UI. */
public final class Theme {

    private Theme() {}

    // ── Base surfaces ────────────────────────────────────────────────────────
    public static final Color BG         = new Color(0x1E1E2E);
    public static final Color BG_SURFACE = new Color(0x181825);
    public static final Color BG_ROW_ALT = new Color(0x24243A);
    public static final Color CRUST      = new Color(0x11111B);

    // ── Text ─────────────────────────────────────────────────────────────────
    public static final Color TEXT    = new Color(0xCDD6F4);
    public static final Color SUBTEXT = new Color(0xA6ADC8);
    public static final Color OVERLAY = new Color(0x6C7086);

    // ── Chrome ───────────────────────────────────────────────────────────────
    public static final Color BORDER_CLR = new Color(0x313244);

    // ── Instruction accent colors ────────────────────────────────────────────
    public static final Color C_INSTR_ARITH  = new Color(0x89B4FA); // blue
    public static final Color C_INSTR_CMP    = new Color(0xCBA6F7); // mauve
    public static final Color C_INSTR_CTRL   = new Color(0xFAB387); // peach
    public static final Color C_INSTR_ASSIGN = new Color(0xA6E3A1); // green
    public static final Color C_INSTR_CAST   = new Color(0x94E2D5); // teal
    public static final Color C_INSTR_LOGIC  = new Color(0xF5C2E7); // pink

    // ── Quad part colors ─────────────────────────────────────────────────────
    public static final Color C_ARG    = new Color(0xF9E2AF); // yellow — inputs
    public static final Color C_OUTPUT = new Color(0xA6E3A1); // green  — output ref
    public static final Color C_ARROW  = new Color(0x45475A); // dim    — ->
    public static final Color C_LINENO = new Color(0x45475A); // dim    — line numbers

    // ── Line highlights ──────────────────────────────────────────────────────
    public static final Color HL_ACTIVE_BG  = new Color(0x2A2A40);
    public static final Color HL_DONE_FG    = new Color(0x45475A);
    public static final Color HL_ERROR_BG   = new Color(0x3D1525);
    public static final Color HL_ACTIVE_BAR = new Color(0xF9E2AF);
    public static final Color HL_ERROR_BAR  = new Color(0xF38BA8);
    public static final Color HL_DONE_BAR   = new Color(0x313244);

    // ── Button ────────────────────────────────────────────────────────────────
    public static final Color BTN_BG      = new Color(0x313244);
    public static final Color BTN_HOVER   = new Color(0x45475A);
    public static final Color BTN_PRESSED = new Color(0x11111B);
    public static final Color BTN_FG      = new Color(0xCDD6F4);
    public static final Color BTN_FG_DIS  = new Color(0x45475A);

    // ── Accent ────────────────────────────────────────────────────────────────
    public static final Color ACCENT_RED = new Color(0xF38BA8);
    public static final Color ACCENT_RED_BG = new Color(0x2A1520);

    // ── Fonts ─────────────────────────────────────────────────────────────────
    public static final Font MONO      = new Font("Consolas", Font.PLAIN, 13);
    public static final Font MONO_BOLD = new Font("Consolas", Font.BOLD,  13);
    public static final Font MONO_SM   = new Font("Consolas", Font.PLAIN, 11);
    public static final Font MONO_LG   = new Font("Consolas", Font.BOLD,  16);

    // ── Utility ───────────────────────────────────────────────────────────────
    public static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}
