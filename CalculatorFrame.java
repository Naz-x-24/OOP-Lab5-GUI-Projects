package chesscalc;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.TexturePaint;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import chesscalc.CalculatorButton.Style;
import chesscalc.CalculatorEngine.Operator;

/**
 * The main ChessCalc window.
 *
 * <p>Responsibilities: build the interface, forward user actions (mouse and
 * keyboard) to the {@link CalculatorEngine}, show the engine state on screen,
 * and choose which sound to play. All calculation logic lives in the engine,
 * and all sound generation lives in {@link ChessSound}.
 */
public final class CalculatorFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    // Command identifiers shared by buttons and keyboard bindings.
    private static final String CMD_ADD = "ADD";
    private static final String CMD_SUBTRACT = "SUBTRACT";
    private static final String CMD_MULTIPLY = "MULTIPLY";
    private static final String CMD_DIVIDE = "DIVIDE";
    private static final String CMD_DOT = "DOT";
    private static final String CMD_EQUALS = "EQUALS";
    private static final String CMD_PERCENT = "PERCENT";
    private static final String CMD_SIGN = "SIGN";
    private static final String CMD_BACKSPACE = "BACKSPACE";
    private static final String CMD_CLEAR = "CLEAR";
    private static final String CMD_SOUND = "SOUND";

    /** Describes one keypad button. */
    private record KeySpec(String label, String command, Style style) {
    }

    private final CalculatorEngine engine = new CalculatorEngine();
    private final ChessSound sounds = new ChessSound();
    private final Map<String, CalculatorButton> buttons = new HashMap<>();
    private final DisplayPanel display = new DisplayPanel();
    private final CalculatorButton soundButton =
            new CalculatorButton("", CMD_SOUND, Style.TOGGLE);

    /** Creates the window (call {@code setVisible(true)} afterwards). */
    public CalculatorFrame() {
        super("ChessCalc");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(List.of(
                ChessTheme.createAppIcon(16),
                ChessTheme.createAppIcon(32),
                ChessTheme.createAppIcon(64),
                ChessTheme.createAppIcon(128)));

        BackdropPanel root = new BackdropPanel();
        setContentPane(root);
        buildInterface(root);
        registerKeyBindings();
        installWindowListener();
        updateSoundButton();
        refreshDisplay();

        pack();
        setMinimumSize(new Dimension(ChessTheme.MIN_WIDTH, ChessTheme.MIN_HEIGHT));
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------
    // Interface construction
    // ------------------------------------------------------------------

    private void buildInterface(BackdropPanel root) {
        root.setPreferredSize(new Dimension(ChessTheme.WINDOW_WIDTH, ChessTheme.WINDOW_HEIGHT));
        root.setBorder(BorderFactory.createEmptyBorder(34, 28, 34, 28));

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(display, BorderLayout.NORTH);
        body.add(createKeypad(), BorderLayout.CENTER);

        root.add(createHeader(), BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
    }

    private JPanel createHeader() {
        JLabel title = new JLabel("ChessCalc");
        title.setFont(ChessTheme.titleFont(Font.BOLD, 30f));
        title.setForeground(ChessTheme.GOLD);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Think. Calculate. Conquer.");
        subtitle.setFont(ChessTheme.uiFont(Font.ITALIC, 13f));
        subtitle.setForeground(ChessTheme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(title);
        titles.add(subtitle);

        soundButton.setPreferredSize(new Dimension(86, 34));
        soundButton.setToolTipText("Turn sound effects on or off");
        soundButton.addActionListener(e -> toggleSound());
        JPanel soundHolder = new JPanel(new GridBagLayout());
        soundHolder.setOpaque(false);
        soundHolder.add(soundButton);

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(new CrownBadge(), BorderLayout.WEST);
        row.add(titles, BorderLayout.CENTER);
        row.add(soundHolder, BorderLayout.EAST);

        JComponent divider = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    ChessTheme.enableQuality(g2);
                    ChessTheme.paintPieceDivider(g2, getWidth(), getHeight());
                } finally {
                    g2.dispose();
                }
            }
        };
        divider.setPreferredSize(new Dimension(10, 30));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(row, BorderLayout.NORTH);
        header.add(divider, BorderLayout.SOUTH);
        return header;
    }

    private JPanel createKeypad() {
        String backspaceLabel = ChessTheme.safeLabel("\u232B", "DEL");
        List<KeySpec> keys = List.of(
                new KeySpec("C", CMD_CLEAR, Style.CLEAR),
                new KeySpec(backspaceLabel, CMD_BACKSPACE, Style.FUNCTION),
                new KeySpec("%", CMD_PERCENT, Style.FUNCTION),
                new KeySpec(Operator.DIVIDE.getSymbol(), CMD_DIVIDE, Style.OPERATOR),

                new KeySpec("7", "7", Style.NUMBER),
                new KeySpec("8", "8", Style.NUMBER),
                new KeySpec("9", "9", Style.NUMBER),
                new KeySpec(Operator.MULTIPLY.getSymbol(), CMD_MULTIPLY, Style.OPERATOR),

                new KeySpec("4", "4", Style.NUMBER),
                new KeySpec("5", "5", Style.NUMBER),
                new KeySpec("6", "6", Style.NUMBER),
                new KeySpec(Operator.SUBTRACT.getSymbol(), CMD_SUBTRACT, Style.OPERATOR),

                new KeySpec("1", "1", Style.NUMBER),
                new KeySpec("2", "2", Style.NUMBER),
                new KeySpec("3", "3", Style.NUMBER),
                new KeySpec(Operator.ADD.getSymbol(), CMD_ADD, Style.OPERATOR),

                new KeySpec("\u00B1", CMD_SIGN, Style.FUNCTION),
                new KeySpec("0", "0", Style.NUMBER),
                new KeySpec(".", CMD_DOT, Style.NUMBER),
                new KeySpec("=", CMD_EQUALS, Style.EQUALS));

        JPanel keypad = new JPanel(new GridLayout(5, 4, ChessTheme.KEYPAD_GAP, ChessTheme.KEYPAD_GAP));
        keypad.setOpaque(false);
        for (KeySpec spec : keys) {
            CalculatorButton button = new CalculatorButton(spec.label(), spec.command(), spec.style());
            button.addActionListener(e -> perform(spec.command()));
            buttons.put(spec.command(), button);
            keypad.add(button);
        }
        return keypad;
    }

    // ------------------------------------------------------------------
    // Keyboard support (InputMap / ActionMap)
    // ------------------------------------------------------------------

    private void registerKeyBindings() {
        InputMap inputs = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actions = getRootPane().getActionMap();

        for (int digit = 0; digit <= 9; digit++) {
            bind(inputs, actions, KeyStroke.getKeyStroke((char) ('0' + digit)),
                    String.valueOf(digit));
        }
        // Typed-character strokes work on every keyboard layout and on the numpad.
        bind(inputs, actions, KeyStroke.getKeyStroke('+'), CMD_ADD);
        bind(inputs, actions, KeyStroke.getKeyStroke('-'), CMD_SUBTRACT);
        bind(inputs, actions, KeyStroke.getKeyStroke('*'), CMD_MULTIPLY);
        bind(inputs, actions, KeyStroke.getKeyStroke('/'), CMD_DIVIDE);
        bind(inputs, actions, KeyStroke.getKeyStroke('.'), CMD_DOT);
        bind(inputs, actions, KeyStroke.getKeyStroke(','), CMD_DOT);
        bind(inputs, actions, KeyStroke.getKeyStroke('%'), CMD_PERCENT);
        bind(inputs, actions, KeyStroke.getKeyStroke('='), CMD_EQUALS);

        // Special keys use key codes.
        bind(inputs, actions, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), CMD_EQUALS);
        bind(inputs, actions, KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), CMD_BACKSPACE);
        bind(inputs, actions, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), CMD_CLEAR);
    }

    private void bind(InputMap inputs, ActionMap actions, KeyStroke stroke, String command) {
        String name = "chesscalc." + command;
        inputs.put(stroke, name);
        if (actions.get(name) == null) {
            actions.put(name, new AbstractAction() {
                private static final long serialVersionUID = 1L;

                @Override
                public void actionPerformed(ActionEvent e) {
                    CalculatorButton button = buttons.get(command);
                    if (button != null) {
                        button.flash();
                    }
                    perform(command);
                }
            });
        }
    }

    /** Keeps keyboard focus on the window and frees audio resources on exit. */
    private void installWindowListener() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                getContentPane().requestFocusInWindow();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                sounds.close();
            }
        });
    }

    // ------------------------------------------------------------------
    // Behaviour
    // ------------------------------------------------------------------

    /** Executes a calculator command coming from a button or a key. */
    private void perform(String command) {
        boolean accepted = switch (command) {
            case CMD_ADD -> engine.inputOperator(Operator.ADD);
            case CMD_SUBTRACT -> engine.inputOperator(Operator.SUBTRACT);
            case CMD_MULTIPLY -> engine.inputOperator(Operator.MULTIPLY);
            case CMD_DIVIDE -> engine.inputOperator(Operator.DIVIDE);
            case CMD_DOT -> engine.inputDecimal();
            case CMD_EQUALS -> engine.calculate();
            case CMD_PERCENT -> engine.percent();
            case CMD_SIGN -> engine.toggleSign();
            case CMD_BACKSPACE -> engine.backspace();
            case CMD_CLEAR -> {
                engine.clear();
                yield true;
            }
            default -> inputDigitCommand(command);
        };

        ChessSound.Sound sound;
        if (!accepted || engine.hasError()) {
            sound = ChessSound.Sound.ERROR;
        } else if (CMD_EQUALS.equals(command)) {
            sound = ChessSound.Sound.EQUALS;
        } else {
            sound = ChessSound.Sound.CLICK;
        }
        sounds.play(sound);
        refreshDisplay();
    }

    private boolean inputDigitCommand(String command) {
        if (command.length() == 1 && Character.isDigit(command.charAt(0))) {
            return engine.inputDigit(command.charAt(0) - '0');
        }
        return false;
    }

    private void toggleSound() {
        sounds.setEnabled(!sounds.isEnabled());
        updateSoundButton();
        sounds.play(ChessSound.Sound.CLICK);
    }

    private void updateSoundButton() {
        String note = ChessTheme.safeLabel("\u266A", "SND");
        if (!sounds.isAvailable()) {
            soundButton.setText(note + " N/A");
            soundButton.setEnabled(false);
            soundButton.setToolTipText("Audio output is not available on this system");
            return;
        }
        soundButton.setText(note + (sounds.isEnabled() ? " ON" : " OFF"));
    }

    private void refreshDisplay() {
        display.setContent(engine.getExpressionText(), engine.getDisplayText(), engine.hasError());
    }

    // ------------------------------------------------------------------
    // Custom components
    // ------------------------------------------------------------------

    /** The gold crown shown in the header (glyph or vector fallback). */
    private static final class CrownBadge extends JComponent {
        private static final long serialVersionUID = 1L;

        CrownBadge() {
            setPreferredSize(new Dimension(46, 46));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                ChessTheme.enableQuality(g2);
                int size = Math.min(getWidth(), getHeight());
                ChessTheme.paintCrown(g2, (getWidth() - size) / 2, (getHeight() - size) / 2, size);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Window background: charcoal gradient, board texture, strips and a gold frame. */
    private static final class BackdropPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        private final transient TexturePaint boardTexture = new TexturePaint(
                ChessTheme.createBoardTexture(ChessTheme.BOARD_CELL),
                new Rectangle(0, 0, ChessTheme.BOARD_CELL * 2, ChessTheme.BOARD_CELL * 2));

        BackdropPanel() {
            super(new BorderLayout(0, 14));
            setOpaque(true);
            setFocusable(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                ChessTheme.enableQuality(g2);
                int w = getWidth();
                int h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, ChessTheme.BACKGROUND_TOP,
                        0, h, ChessTheme.BACKGROUND_BOTTOM));
                g2.fillRect(0, 0, w, h);
                g2.setPaint(boardTexture);
                g2.fillRect(0, 0, w, h);

                int strip = ChessTheme.STRIP_HEIGHT;
                ChessTheme.paintChessStrip(g2, 0, 0, w, strip);
                ChessTheme.paintChessStrip(g2, 0, h - strip, w, strip);

                g2.setStroke(new BasicStroke(1f));
                g2.setColor(ChessTheme.withAlpha(ChessTheme.GOLD_DARK, 150));
                g2.draw(new RoundRectangle2D.Float(12.5f, strip + 10.5f,
                        w - 25f, h - 2 * strip - 21f, 26f, 26f));
            } finally {
                g2.dispose();
            }
        }
    }

    /** The calculator screen: small expression line plus large main value. */
    private static final class DisplayPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final float MAX_VALUE_SIZE = 46f;
        private static final float MIN_VALUE_SIZE = 16f;
        private static final String ELLIPSIS = "\u2026";

        private String expression = "";
        private String value = "0";
        private boolean error;

        DisplayPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 118));
        }

        void setContent(String expression, String value, boolean error) {
            this.expression = expression;
            this.value = value;
            this.error = error;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                ChessTheme.enableQuality(g2);
                int w = getWidth();
                int h = getHeight();
                int pad = ChessTheme.DISPLAY_PADDING;
                int available = w - 2 * pad;

                RoundRectangle2D box = new RoundRectangle2D.Float(
                        0.5f, 0.5f, w - 1f, h - 1f, ChessTheme.DISPLAY_ARC, ChessTheme.DISPLAY_ARC);
                g2.setPaint(new GradientPaint(0, 0, ChessTheme.DISPLAY_TOP,
                        0, h, ChessTheme.DISPLAY_BOTTOM));
                g2.fill(box);
                g2.setColor(ChessTheme.GOLD_DARK);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(box);

                paintWatermark(g2, h, pad);
                paintExpression(g2, w, pad, available);
                paintValue(g2, w, h, pad, available);
            } finally {
                g2.dispose();
            }
        }

        /** A faint knight in the corner: decoration that never hides digits. */
        private void paintWatermark(Graphics2D g2, int h, int pad) {
            Font font = ChessTheme.fontFor(ChessTheme.KNIGHT, ChessTheme.symbolFont(50f));
            if (font.canDisplayUpTo(ChessTheme.KNIGHT) != -1) {
                return; // no installed font has this glyph: skip the decoration
            }
            g2.setFont(font);
            g2.setColor(ChessTheme.withAlpha(ChessTheme.GOLD, 28));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(ChessTheme.KNIGHT, pad, h - pad - fm.getDescent() + 2);
        }

        private void paintExpression(Graphics2D g2, int w, int pad, int available) {
            g2.setFont(ChessTheme.fontFor(expression, ChessTheme.uiFont(Font.PLAIN, 15f)));
            FontMetrics fm = g2.getFontMetrics();
            String shown = elideStart(expression, fm, available);
            g2.setColor(ChessTheme.TEXT_MUTED);
            g2.drawString(shown, w - pad - fm.stringWidth(shown), pad - 2 + fm.getAscent());
        }

        private void paintValue(Graphics2D g2, int w, int h, int pad, int available) {
            float size = MAX_VALUE_SIZE;
            Font font;
            FontMetrics fm;
            do {
                font = ChessTheme.fontFor(value, ChessTheme.uiFont(Font.PLAIN, size));
                fm = g2.getFontMetrics(font);
                size -= 1f;
            } while (fm.stringWidth(value) > available && size >= MIN_VALUE_SIZE);

            g2.setFont(font);
            g2.setColor(error ? ChessTheme.ERROR : ChessTheme.IVORY);
            g2.drawString(value, w - pad - fm.stringWidth(value), h - pad - fm.getDescent() + 4);
        }

        /** Shortens text from the left so the newest part stays visible. */
        private static String elideStart(String text, FontMetrics fm, int maxWidth) {
            if (fm.stringWidth(text) <= maxWidth) {
                return text;
            }
            int start = 1;
            while (start < text.length()
                    && fm.stringWidth(ELLIPSIS + text.substring(start)) > maxWidth) {
                start++;
            }
            return ELLIPSIS + text.substring(start);
        }
    }
}