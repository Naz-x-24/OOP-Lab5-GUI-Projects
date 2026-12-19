package chesscalc;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Central place for everything visual: colours, fonts, dimensions, Unicode
 * chess symbols and drawing helpers. Other classes never hard-code styling;
 * they ask this class.
 *
 * <p>Nothing here loads a file. Fonts come from the system or from Java's
 * logical fonts, and all graphics are drawn with Java2D.
 */
public final class ChessTheme {

    /** Utility class: no instances. */
    private ChessTheme() {
    }

    // ------------------------------------------------------------------
    // Colours: "Luxury Chess" palette
    // ------------------------------------------------------------------
    public static final Color BACKGROUND_TOP = new Color(0x1C1C20);
    public static final Color BACKGROUND_BOTTOM = new Color(0x0C0C0E);
    public static final Color DISPLAY_TOP = new Color(0x0B0B0D);
    public static final Color DISPLAY_BOTTOM = new Color(0x171719);
    public static final Color GOLD = new Color(0xD4AF37);
    public static final Color GOLD_LIGHT = new Color(0xF1D878);
    public static final Color GOLD_DARK = new Color(0x8F7425);
    public static final Color IVORY = new Color(0xF4EFE0);
    public static final Color WARM_WHITE = new Color(0xFBF8F0);
    public static final Color TEXT_MUTED = new Color(0x948E7E);
    public static final Color ERROR = new Color(0xE5604F);
    public static final Color SHADOW = new Color(0, 0, 0, 110);
    public static final Color STRIP_GOLD = new Color(212, 175, 55, 70);
    public static final Color STRIP_LIGHT = new Color(255, 255, 255, 12);

    // ------------------------------------------------------------------
    // Unicode chess symbols (written as escapes so file encoding never matters)
    // ------------------------------------------------------------------
    public static final String CROWN = "\u265B";         // black queen
    public static final String KNIGHT = "\u265E";        // black knight
    public static final String PIECE_ROW =
            "\u2659 \u2658 \u2657 \u2656 \u2655 \u2654";  // pawn .. king

    // ------------------------------------------------------------------
    // Dimensions
    // ------------------------------------------------------------------
    public static final int WINDOW_WIDTH = 400;
    public static final int WINDOW_HEIGHT = 680;
    public static final int MIN_WIDTH = 360;
    public static final int MIN_HEIGHT = 620;
    public static final int BUTTON_WIDTH = 76;
    public static final int BUTTON_HEIGHT = 64;
    public static final int BUTTON_ARC = 18;
    public static final int DISPLAY_ARC = 22;
    public static final int DISPLAY_PADDING = 18;
    public static final int KEYPAD_GAP = 10;
    public static final int STRIP_HEIGHT = 8;
    public static final int BOARD_CELL = 28;

    private static final int FALLBACK_DIAMONDS = 5;

    // ------------------------------------------------------------------
    // Fonts: pick the best installed family; never load a font file
    // ------------------------------------------------------------------
    private static final Set<String> INSTALLED_FAMILIES = new HashSet<>(Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));

    private static final String UI_FAMILY = firstInstalled(Font.SANS_SERIF,
            "Segoe UI", "Helvetica Neue", "SF Pro Text", "Roboto", "Arial");
    private static final String TITLE_FAMILY = firstInstalled(Font.SERIF,
            "Georgia", "Palatino Linotype", "Book Antiqua", "Times New Roman");
    private static final String SYMBOL_FAMILY = firstInstalled(Font.DIALOG,
            "Segoe UI Symbol", "Noto Sans Symbols 2", "Apple Symbols",
            "DejaVu Sans", "Arial Unicode MS");

    private static String firstInstalled(String fallback, String... candidates) {
        for (String candidate : candidates) {
            if (INSTALLED_FAMILIES.contains(candidate)) {
                return candidate;
            }
        }
        return fallback;
    }

    /** @return the general interface font */
    public static Font uiFont(int style, float size) {
        return new Font(UI_FAMILY, style, 12).deriveFont(size);
    }

    /** @return the elegant serif font used for the application title */
    public static Font titleFont(int style, float size) {
        return new Font(TITLE_FAMILY, style, 12).deriveFont(size);
    }

    /** @return a font that (hopefully) contains chess and other symbol glyphs */
    public static Font symbolFont(float size) {
        return new Font(SYMBOL_FAMILY, Font.PLAIN, 12).deriveFont(size);
    }

    /**
     * Returns {@code preferred} if it can display {@code text}; otherwise the
     * symbol font in the same size and style, if that one can.
     */
    public static Font fontFor(String text, Font preferred) {
        if (text == null || text.isEmpty() || preferred.canDisplayUpTo(text) == -1) {
            return preferred;
        }
        Font symbol = new Font(SYMBOL_FAMILY, preferred.getStyle(), 12)
                .deriveFont(preferred.getSize2D());
        return symbol.canDisplayUpTo(text) == -1 ? symbol : preferred;
    }

    /** @return {@code preferred} if some font can show it, else {@code fallback} */
    public static String safeLabel(String preferred, String fallback) {
        boolean renderable = uiFont(Font.PLAIN, 12f).canDisplayUpTo(preferred) == -1
                || symbolFont(12f).canDisplayUpTo(preferred) == -1;
        return renderable ? preferred : fallback;
    }

    // ------------------------------------------------------------------
    // Colour and quality helpers
    // ------------------------------------------------------------------

    /** Turns on anti-aliasing and high-quality rendering. */
    public static void enableQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /** Linear blend between two colours; {@code t} is clamped to 0..1. */
    public static Color blend(Color a, Color b, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * k);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k);
        return new Color(r, g, bl);
    }

    /** @return the same colour with a different alpha (0..255) */
    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    // ------------------------------------------------------------------
    // Generated decorations
    // ------------------------------------------------------------------

    /**
     * Creates a tile of a faint two-by-two chessboard. Used as a repeating
     * texture over the window background.
     *
     * @param cell size of one square in pixels
     * @return a tile of size (2 * cell) x (2 * cell)
     */
    public static BufferedImage createBoardTexture(int cell) {
        int size = cell * 2;
        BufferedImage tile = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = tile.createGraphics();
        try {
            g2.setColor(new Color(255, 255, 255, 7));
            g2.fillRect(0, 0, cell, cell);
            g2.fillRect(cell, cell, cell, cell);
            g2.setColor(new Color(0, 0, 0, 40));
            g2.fillRect(cell, 0, cell, cell);
            g2.fillRect(0, cell, cell, cell);
        } finally {
            g2.dispose();
        }
        return tile;
    }

    /** Paints a one-row chessboard strip made of square cells. */
    public static void paintChessStrip(Graphics2D g2, int x, int y, int width, int height) {
        int columns = (int) Math.ceil(width / (double) height);
        for (int i = 0; i < columns; i++) {
            int cellX = x + i * height;
            int cellWidth = Math.min(height, x + width - cellX);
            g2.setColor(i % 2 == 0 ? STRIP_GOLD : STRIP_LIGHT);
            g2.fillRect(cellX, y, cellWidth, height);
        }
    }

    /**
     * Paints a row of chess pieces flanked by fading gold lines. If no
     * installed font can show the pieces, a row of gold diamonds is drawn.
     */
    public static void paintPieceDivider(Graphics2D g2, int width, int height) {
        Font font = fontFor(PIECE_ROW, symbolFont(16f));
        boolean glyphs = font.canDisplayUpTo(PIECE_ROW) == -1;
        FontMetrics fm = g2.getFontMetrics(font);

        int centerY = height / 2;
        int contentWidth = glyphs
                ? fm.stringWidth(PIECE_ROW)
                : FALLBACK_DIAMONDS * 9 + (FALLBACK_DIAMONDS - 1) * 9;
        int contentX = (width - contentWidth) / 2;
        int gap = 14;

        Color clear = withAlpha(GOLD, 0);
        Color solid = withAlpha(GOLD, 190);
        int leftEnd = contentX - gap;
        int rightStart = contentX + contentWidth + gap;
        if (leftEnd > 4) {
            g2.setPaint(new GradientPaint(0, centerY, clear, leftEnd, centerY, solid));
            g2.fillRect(0, centerY, leftEnd, 1);
        }
        if (rightStart < width - 4) {
            g2.setPaint(new GradientPaint(rightStart, centerY, solid, width, centerY, clear));
            g2.fillRect(rightStart, centerY, width - rightStart, 1);
        }

        g2.setColor(GOLD);
        if (glyphs) {
            g2.setFont(font);
            int textY = centerY - fm.getHeight() / 2 + fm.getAscent();
            g2.drawString(PIECE_ROW, contentX, textY);
        } else {
            for (int i = 0; i < FALLBACK_DIAMONDS; i++) {
                double cx = contentX + i * 18 + 4.5;
                Path2D diamond = new Path2D.Double();
                diamond.moveTo(cx, centerY - 4.5);
                diamond.lineTo(cx + 4.5, centerY);
                diamond.lineTo(cx, centerY + 4.5);
                diamond.lineTo(cx - 4.5, centerY);
                diamond.closePath();
                g2.fill(diamond);
            }
        }
    }

    /**
     * Paints a gold crown into the square (x, y, size, size). It uses the
     * Unicode queen glyph when an installed font can show it, and otherwise
     * a crown drawn with Java2D shapes, so there are never empty boxes.
     */
    public static void paintCrown(Graphics2D g2, int x, int y, int size) {
        Font font = fontFor(CROWN, symbolFont(size * 0.9f));
        if (font.canDisplayUpTo(CROWN) == -1) {
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            int glyphX = x + (size - fm.stringWidth(CROWN)) / 2;
            int glyphY = y + (size - fm.getHeight()) / 2 + fm.getAscent();
            g2.setPaint(new GradientPaint(x, y, GOLD_LIGHT, x, y + size, GOLD_DARK));
            g2.drawString(CROWN, glyphX, glyphY);
        } else {
            paintCrownVector(g2, x, y, size);
        }
    }

    /** Draws the vector crown (a 100 x 100 design scaled to {@code size}). */
    private static void paintCrownVector(Graphics2D g2, int x, int y, int size) {
        Path2D body = new Path2D.Double();
        body.moveTo(10, 78);
        body.lineTo(6, 32);
        body.lineTo(30, 54);
        body.lineTo(50, 18);
        body.lineTo(70, 54);
        body.lineTo(94, 32);
        body.lineTo(90, 78);
        body.closePath();

        Area crown = new Area(body);
        crown.add(new Area(new RoundRectangle2D.Double(10, 82, 80, 12, 6, 6)));
        double[][] tips = {{6, 30}, {50, 16}, {94, 30}};
        for (double[] tip : tips) {
            crown.add(new Area(new Ellipse2D.Double(tip[0] - 6, tip[1] - 6, 12, 12)));
        }

        AffineTransform transform = new AffineTransform();
        transform.translate(x, y);
        transform.scale(size / 100.0, size / 100.0);

        g2.setPaint(new GradientPaint(x, y, GOLD_LIGHT, x, y + size, GOLD_DARK));
        g2.fill(transform.createTransformedShape(crown));
    }

    /**
     * Draws the application icon (a gold crown on a charcoal rounded square).
     *
     * @param size width and height in pixels
     * @return a new image
     */
    public static BufferedImage createAppIcon(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            enableQuality(g2);
            float arc = size * 0.22f;
            RoundRectangle2D shape = new RoundRectangle2D.Float(
                    size * 0.04f, size * 0.04f, size * 0.92f, size * 0.92f, arc, arc);
            Paint background = new GradientPaint(0, 0, BACKGROUND_TOP, 0, size, BACKGROUND_BOTTOM);
            g2.setPaint(background);
            g2.fill(shape);
            g2.setPaint(GOLD);
            g2.setStroke(new BasicStroke(Math.max(1.5f, size * 0.04f)));
            g2.draw(shape);

            int crownSize = Math.round(size * 0.62f);
            int offset = (size - crownSize) / 2;
            paintCrown(g2, offset, offset, crownSize);
        } finally {
            g2.dispose();
        }
        return image;
    }
}