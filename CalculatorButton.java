package chesscalc;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Timer;

/**
 * A custom-painted calculator button.
 *
 * <p>Extends {@link JButton} so it keeps all standard button behaviour
 * (action listeners, enabled state, tooltips) while replacing the painting
 * with rounded corners, gold accents, a smooth hover fade and a pressed state.
 */
public class CalculatorButton extends JButton {

    private static final long serialVersionUID = 1L;

    /** Visual categories of buttons. Each one bundles its own colour scheme. */
    public enum Style {
        NUMBER(new Color(0x2B2B30), new Color(0x3D3D46), new Color(0x18181B),
                new Color(0x3F3F48), ChessTheme.IVORY, false),
        FUNCTION(new Color(0x222226), new Color(0x33333A), new Color(0x151518),
                new Color(0x34343A), new Color(0xC9C2AD), false),
        OPERATOR(new Color(0x2F2813), new Color(0x4A3E17), new Color(0x1E190B),
                ChessTheme.GOLD_DARK, ChessTheme.GOLD_LIGHT, true),
        EQUALS(ChessTheme.GOLD, ChessTheme.GOLD_LIGHT, new Color(0xB8962E),
                ChessTheme.GOLD_LIGHT, new Color(0x1A1405), true),
        CLEAR(new Color(0x3A1D1F), new Color(0x552A2D), new Color(0x241214),
                new Color(0x6E3236), new Color(0xFF8F85), true),
        TOGGLE(new Color(0x1F1F23), new Color(0x2E2B1A), new Color(0x141416),
                ChessTheme.GOLD_DARK, ChessTheme.GOLD, true);

        private final Color base;
        private final Color hover;
        private final Color pressed;
        private final Color border;
        private final Color foreground;
        private final boolean bold;

        Style(Color base, Color hover, Color pressed, Color border,
              Color foreground, boolean bold) {
            this.base = base;
            this.hover = hover;
            this.pressed = pressed;
            this.border = border;
            this.foreground = foreground;
            this.bold = bold;
        }
    }

    private static final int DEPTH = 3;

    private final Style style;
    private final Timer hoverTimer;
    private final Timer flashTimer;
    private float hoverLevel;
    private float hoverTarget;
    private boolean keyFlash;

    /**
     * Creates a button.
     *
     * @param label   text shown on the button
     * @param command action command delivered to action listeners
     * @param style   colour scheme
     */
    public CalculatorButton(String label, String command, Style style) {
        super(label);
        this.style = Objects.requireNonNull(style, "style");
        setActionCommand(command);

        // Turn off the standard look; everything is painted manually.
        setFocusable(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(ChessTheme.BUTTON_WIDTH, ChessTheme.BUTTON_HEIGHT));

        hoverTimer = new Timer(15, e -> stepHover());
        flashTimer = new Timer(90, e -> {
            keyFlash = false;
            repaint();
        });
        flashTimer.setRepeats(false);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                startHoverAnimation(1f);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                startHoverAnimation(0f);
            }
        });
    }

    /** @return the style of this button */
    public Style getStyle() {
        return style;
    }

    /** Briefly shows the pressed state (used for physical keyboard input). */
    public void flash() {
        keyFlash = true;
        repaint();
        flashTimer.restart();
    }

    private void startHoverAnimation(float target) {
        hoverTarget = target;
        hoverTimer.start();
    }

    private void stepHover() {
        float difference = hoverTarget - hoverLevel;
        if (Math.abs(difference) < 0.05f) {
            hoverLevel = hoverTarget;
            hoverTimer.stop();
        } else {
            hoverLevel += difference * 0.35f;
        }
        repaint();
    }

    private boolean isPressedVisually() {
        return keyFlash || (getModel().isArmed() && getModel().isPressed());
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            ChessTheme.enableQuality(g2);
            int width = getWidth();
            int height = getHeight();
            boolean down = isPressedVisually();

            float arc = ChessTheme.BUTTON_ARC;
            float bodyX = 0.5f;
            float bodyW = width - 1f;
            float bodyH = height - DEPTH - 2f;
            float bodyY = down ? 0.5f + DEPTH - 1 : 0.5f;

            // Soft "shadow" underneath a raised button.
            if (!down) {
                g2.setColor(ChessTheme.SHADOW);
                g2.fill(new RoundRectangle2D.Float(bodyX, bodyY + DEPTH, bodyW, bodyH, arc, arc));
            }

            Color fill = down
                    ? style.pressed
                    : ChessTheme.blend(style.base, style.hover, hoverLevel);
            RoundRectangle2D body = new RoundRectangle2D.Float(bodyX, bodyY, bodyW, bodyH, arc, arc);
            g2.setPaint(new GradientPaint(
                    0, bodyY, ChessTheme.blend(fill, Color.WHITE, 0.07f),
                    0, bodyY + bodyH, ChessTheme.blend(fill, Color.BLACK, 0.12f)));
            g2.fill(body);

            g2.setStroke(new BasicStroke(1f));
            g2.setColor(ChessTheme.blend(style.border, ChessTheme.GOLD, hoverLevel * 0.55f));
            g2.draw(body);

            paintLabel(g2, width, bodyY, bodyH);
        } finally {
            g2.dispose();
        }
    }

    private void paintLabel(Graphics2D g2, int width, float bodyY, float bodyH) {
        String text = getText();
        if (text == null || text.isEmpty()) {
            return;
        }
        float size = Math.min(30f, Math.max(13f,
                Math.min(getHeight() * 0.38f, width * 0.34f)));
        Font font = ChessTheme.fontFor(text,
                ChessTheme.uiFont(style.bold ? Font.BOLD : Font.PLAIN, size));
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int x = Math.round((width - fm.stringWidth(text)) / 2f);
        int y = Math.round(bodyY + (bodyH - fm.getHeight()) / 2f + fm.getAscent());
        g2.setColor(isEnabled()
                ? style.foreground
                : ChessTheme.blend(style.foreground, style.base, 0.65f));
        g2.drawString(text, x, y);
    }
}