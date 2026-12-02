package com.campus.lowcarbon.gui.theme;

import com.campus.lowcarbon.gui.UiTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.io.IOException;
import java.io.InputStream;
import java.text.AttributedString;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** 内置字体注册与 DESIGN.md 排版角色。 */
public final class DesignFonts {

    private static final Logger LOG = LoggerFactory.getLogger(DesignFonts.class);

    public enum TextRole {
        DISPLAY, HEADLINE, SUBHEAD, BODY_LARGE, BODY, BODY_SMALL, CAPTION, OVERLINE, CODE, BUTTON, LABEL
    }

    private static final String POPPINS = "/fonts/poppins/Poppins-";
    private static final String[] FILES = {
            POPPINS + "Regular.ttf", POPPINS + "Medium.ttf", POPPINS + "SemiBold.ttf",
            POPPINS + "Bold.ttf", POPPINS + "ExtraBold.ttf",
            "/fonts/nunito/Nunito[wght].ttf",
            "/fonts/spacemono/SpaceMono-Regular.ttf", "/fonts/spacemono/SpaceMono-Bold.ttf",
            "/fonts/spacemono/SpaceMono-Italic.ttf"
    };

    private static final String[] CJK_CANDIDATES = {
            "PingFang SC", "Hiragino Sans GB", "Songti SC", "Noto Sans CJK SC", "Dialog"
    };

    private static final Map<TextRole, Font> CACHE = new EnumMap<>(TextRole.class);
    private static final Map<TextRole, Font> UI_CACHE = new EnumMap<>(TextRole.class);
    private static final Map<String, Font> LOADED = new HashMap<>();
    private static volatile boolean initialized;
    private static String cjkFamily;

    private DesignFonts() {
    }

    /** 幂等；仅由 UiTheme.init() 调用。 */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (GraphicsEnvironment.isHeadless()) {
            cjkFamily = Font.SANS_SERIF;
            return;
        }
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String path : FILES) {
            try (InputStream in = UiTheme.class.getResourceAsStream(path)) {
                if (in == null) {
                    LOG.warn("内置字体缺失: {}", path);
                    continue;
                }
                Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                ge.registerFont(font);
                LOADED.put(path, font);
            } catch (IOException | FontFormatException e) {
                LOG.warn("无法注册字体 {}: {}", path, e.getMessage());
            }
        }
        cjkFamily = resolveCjkFamily(ge);
        CACHE.clear();
        UI_CACHE.clear();
    }

    private static String resolveCjkFamily(GraphicsEnvironment ge) {
        Font[] all = ge.getAllFonts();
        for (String candidate : CJK_CANDIDATES) {
            for (Font font : all) {
                if (font.getFamily().equalsIgnoreCase(candidate)) {
                    return candidate;
                }
            }
        }
        return Font.SANS_SERIF;
    }

    public static boolean cjkFallbackAvailable() {
        if (!initialized) {
            init();
        }
        return cjkFamily != null && !Font.SANS_SERIF.equals(cjkFamily);
    }

    /**
     * UI 委托字体（JLabel / JTextField / JTable / UIManager 键等）。
     *
     * <p>macOS 上通过 registerFont 注册的物理字体不会被 Java 的字体回退链覆盖中文字符，
     * 因此 UI 委托使用带 CJK 回退的逻辑字体，并保留 DESIGN.md 的字号、字重与字距层级；
     * 自定义绘制仍通过 {@link #drawString} 使用内置 Poppins/Nunito/Space Mono + 显式中文回退。
     */
    public static Font of(TextRole role) {
        if (!initialized) {
            init();
        }
        return UI_CACHE.computeIfAbsent(role == null ? TextRole.BODY : role, DesignFonts::uiBuild);
    }

    public static Font of(TextRole role, float scale) {
        Font base = of(role);
        return base.deriveFont(Math.max(8f, base.getSize2D() * scale));
    }

    /** 内置字体的物理 Font，仅供自定义绘制配合显式中文回退使用。 */
    public static Font ofLatin(TextRole role) {
        if (!initialized) {
            init();
        }
        return CACHE.computeIfAbsent(role == null ? TextRole.BODY : role, DesignFonts::build);
    }

    private static Font uiBuild(TextRole role) {
        float size = switch (role) {
            case DISPLAY -> 56;
            case HEADLINE -> 40;
            case SUBHEAD -> 26;
            case BODY_LARGE -> 18;
            case BODY -> 16;
            case BODY_SMALL -> 14;
            case CAPTION -> 12;
            case OVERLINE -> 11;
            case CODE -> 14;
            case BUTTON -> 15;
            case LABEL -> 13;
        };
        float weight = switch (role) {
            case DISPLAY -> TextAttribute.WEIGHT_EXTRABOLD;
            case HEADLINE, OVERLINE, BUTTON -> TextAttribute.WEIGHT_BOLD;
            case SUBHEAD, LABEL -> TextAttribute.WEIGHT_SEMIBOLD;
            case CAPTION -> TextAttribute.WEIGHT_MEDIUM;
            default -> TextAttribute.WEIGHT_REGULAR;
        };
        float tracking = switch (role) {
            case DISPLAY -> 0.02f;
            case HEADLINE -> 0.01f;
            case SUBHEAD -> 0.005f;
            case CAPTION -> 0.02f;
            case OVERLINE -> 0.1f;
            default -> 0f;
        };
        String family = Font.DIALOG;
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.FAMILY, family);
        attrs.put(TextAttribute.SIZE, size);
        if (weight != TextAttribute.WEIGHT_REGULAR) {
            attrs.put(TextAttribute.WEIGHT, weight);
        }
        if (tracking != 0f) {
            attrs.put(TextAttribute.TRACKING, tracking);
        }
        return Font.getFont(attrs);
    }

    private static Font build(TextRole role) {
        return switch (role) {
            case DISPLAY -> styled("Poppins ExtraBold", POPPINS + "ExtraBold.ttf", 56, Font.PLAIN, 0.02f, 0f);
            case HEADLINE -> styled("Poppins", POPPINS + "Bold.ttf", 40, Font.PLAIN, 0.01f, 0f);
            case SUBHEAD -> styled("Poppins SemiBold", POPPINS + "SemiBold.ttf", 26, Font.PLAIN, 0.005f, 0f);
            case BODY_LARGE -> nunito(18, 0f);
            case BODY -> nunito(16, 0f);
            case BODY_SMALL -> nunito(14, 0f);
            case CAPTION -> nunito(12, TextAttribute.WEIGHT_MEDIUM, 0.02f);
            case OVERLINE -> nunito(11, TextAttribute.WEIGHT_BOLD, 0.1f);
            case CODE -> styled("Space Mono", "/fonts/spacemono/SpaceMono-Regular.ttf", 14, Font.PLAIN, 0f, 0f);
            case BUTTON -> nunito(15, TextAttribute.WEIGHT_BOLD, 0f);
            case LABEL -> nunito(13, TextAttribute.WEIGHT_SEMIBOLD, 0f);
        };
    }

    private static Font nunito(float size, float weight, float tracking) {
        return styled("Nunito", "/fonts/nunito/Nunito[wght].ttf", size,
                weight >= TextAttribute.WEIGHT_BOLD ? Font.BOLD : Font.PLAIN, tracking, weight);
    }

    private static Font nunito(float size, float tracking) {
        return nunito(size, 0f, tracking);
    }

    private static Font styled(String family, String path, float size, int style, float tracking, float weight) {
        // 直接使用已注册的 Font 实例：可变字体的 family 名称（如 "Nunito ExtraLight"）不稳定
        Font loaded = LOADED.get(path);
        Font base = loaded != null ? loaded : new Font(family, style, Math.round(size));
        Font sized = base.deriveFont(style, size);
        if (tracking == 0f && weight == 0f) {
            return sized;
        }
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.FONT, sized);
        if (tracking != 0f) {
            attrs.put(TextAttribute.TRACKING, tracking);
        }
        if (weight != 0f) {
            attrs.put(TextAttribute.WEIGHT, weight);
        }
        return Font.getFont(attrs);
    }

    /** 自定义绘制的统一入口：按字符拆分字体运行，正确回退中文。 */
    public static void drawString(Graphics2D g, String text, float x, float y, TextRole role) {
        if (text == null || text.isEmpty()) {
            return;
        }
        layout(g, text, role).draw(g, x, y);
    }

    /** 以给定中心点绘制文本（水平、垂直居中），按字符拆分字体运行回退中文。 */
    public static void drawStringCentered(Graphics2D g, String text, float centerX, float centerY,
                                         TextRole role) {
        if (text == null || text.isEmpty()) {
            return;
        }
        TextLayout layout = layout(g, text, role);
        float x = centerX - layout.getAdvance() / 2f;
        float baseline = centerY + (layout.getAscent() - layout.getDescent()) / 2f;
        layout.draw(g, x, baseline);
    }

    public static float stringWidth(Graphics2D g, String text, TextRole role) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        return layout(g, text, role).getAdvance();
    }

    private static TextLayout layout(Graphics2D g, String text, TextRole role) {
        Font primary = ofLatin(role);
        // 中文回退用常规字重：拉丁字符保留 Nunito/Poppins 的字重，中文粗体会显得笨重
        Font fallback = new Font(cjkFamily == null ? Font.SANS_SERIF : cjkFamily,
                Font.PLAIN, Math.round(primary.getSize2D())).deriveFont(Font.PLAIN,
                primary.getSize2D());
        AttributedString as = new AttributedString(text);
        int start = 0;
        boolean currentFallback = !primary.canDisplay(text.charAt(0));
        for (int i = 1; i <= text.length(); i++) {
            boolean needFallback = i < text.length() && !primary.canDisplay(text.charAt(i));
            if (i == text.length() || needFallback != currentFallback) {
                as.addAttribute(TextAttribute.FONT, currentFallback ? fallback : primary, start, i);
                start = i;
                currentFallback = needFallback;
            }
        }
        FontRenderContext frc = g == null ? new FontRenderContext(null, true, true) : g.getFontRenderContext();
        return new TextLayout(as.getIterator(), frc);
    }
}
