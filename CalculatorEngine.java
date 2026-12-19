package chesscalc;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * The calculation model of ChessCalc. It contains no Swing or AWT code.
 *
 * <p>Behaviour:
 * <ul>
 *   <li>Standard arithmetic precedence: multiplication and division are
 *       evaluated before addition and subtraction (2 + 3 x 4 = 14).</li>
 *   <li>Arithmetic uses {@link BigDecimal}, so there are no binary
 *       floating-point artefacts such as 0.1 + 0.2 = 0.30000000000000004.</li>
 *   <li>Results are rounded to 12 decimals and trailing zeros are removed
 *       (2.50 is shown as 2.5, and 4.0 is shown as 4).</li>
 *   <li>Percent: after + or - it means "percent of the value before the
 *       operator" (200 + 10 % = 220); otherwise it divides by 100.</li>
 *   <li>Two operators in a row replace each other, and a trailing operator
 *       is ignored when "=" is pressed (5 + = gives 5).</li>
 *   <li>Numbers are limited to 15 digits; results of 1E15 or more produce a
 *       "Result too large" error.</li>
 *   <li>Every mutating method returns {@code true} if the input was accepted
 *       and {@code false} if it was rejected or caused an error.</li>
 * </ul>
 */
public final class CalculatorEngine {

    /** Error message shown for division by zero. */
    public static final String ERROR_DIVIDE_BY_ZERO = "Cannot divide by zero";

    /** Error message shown when a result is too large to display. */
    public static final String ERROR_OVERFLOW = "Result too large";

    private static final int MAX_DIGITS = 15;
    private static final int RESULT_SCALE = 12;
    private static final int DIVISION_SCALE = 20;
    private static final BigDecimal OVERFLOW_LIMIT = new BigDecimal("1E15");

    /**
     * The four arithmetic operators. Each constant provides its own
     * implementation of {@link #apply(BigDecimal, BigDecimal)} (polymorphism).
     */
    public enum Operator {

        ADD("+", false) {
            @Override
            public BigDecimal apply(BigDecimal left, BigDecimal right) {
                return left.add(right);
            }
        },

        SUBTRACT("\u2212", false) {
            @Override
            public BigDecimal apply(BigDecimal left, BigDecimal right) {
                return left.subtract(right);
            }
        },

        MULTIPLY("\u00D7", true) {
            @Override
            public BigDecimal apply(BigDecimal left, BigDecimal right) {
                return left.multiply(right);
            }
        },

        DIVIDE("\u00F7", true) {
            @Override
            public BigDecimal apply(BigDecimal left, BigDecimal right) {
                if (right.signum() == 0) {
                    throw new ArithmeticException(ERROR_DIVIDE_BY_ZERO);
                }
                return left.divide(right, DIVISION_SCALE, RoundingMode.HALF_UP);
            }
        };

        private final String symbol;
        private final boolean multiplicative;

        Operator(String symbol, boolean multiplicative) {
            this.symbol = symbol;
            this.multiplicative = multiplicative;
        }

        /** @return the character shown on buttons and in the expression line */
        public String getSymbol() {
            return symbol;
        }

        /** @return true for multiplication and division (higher precedence) */
        public boolean isMultiplicative() {
            return multiplicative;
        }

        /**
         * Applies this operator.
         *
         * @param left  left operand
         * @param right right operand
         * @return the result
         * @throws ArithmeticException on division by zero
         */
        public abstract BigDecimal apply(BigDecimal left, BigDecimal right);
    }

    // ------------------------------------------------------------------
    // State. Invariant while not evaluated: operands.size() == operators.size()
    // and 'entry' is the number currently being typed (the next operand).
    // ------------------------------------------------------------------
    private final List<BigDecimal> operands = new ArrayList<>();
    private final List<Operator> operators = new ArrayList<>();
    private String entry = "";
    private boolean entryLocked;
    private boolean evaluated;
    private String resultText = "0";
    private String completedExpression = "";
    private String errorMessage;

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /** Resets the calculator to its initial state. */
    public void clear() {
        operands.clear();
        operators.clear();
        entry = "";
        entryLocked = false;
        evaluated = false;
        resultText = "0";
        completedExpression = "";
        errorMessage = null;
    }

    /**
     * Appends a digit to the number being typed.
     *
     * @param digit a value from 0 to 9
     * @return false if the digit limit was reached
     */
    public boolean inputDigit(int digit) {
        if (digit < 0 || digit > 9) {
            throw new IllegalArgumentException("Digit out of range: " + digit);
        }
        prepareForNewEntry();
        if (countDigits(entry) >= MAX_DIGITS) {
            return false;
        }
        char c = (char) ('0' + digit);
        if (entry.equals("0")) {
            entry = String.valueOf(c);
        } else if (entry.equals("-0")) {
            entry = "-" + c;
        } else {
            entry += c;
        }
        return true;
    }

    /**
     * Adds a decimal point to the number being typed.
     *
     * @return false if the number already has a decimal point
     */
    public boolean inputDecimal() {
        prepareForNewEntry();
        if (entry.contains(".") || countDigits(entry) >= MAX_DIGITS) {
            return false;
        }
        entry = entry.isEmpty() ? "0." : entry + ".";
        return true;
    }

    /**
     * Enters an operator. Pressing two operators in a row replaces the first.
     *
     * @param operator the operator to enter
     * @return false while an error is displayed
     */
    public boolean inputOperator(Operator operator) {
        if (errorMessage != null) {
            return false;
        }
        adoptResult();
        if (!entry.isEmpty()) {
            operands.add(parse(entry));
            operators.add(operator);
            entry = "";
            entryLocked = false;
        } else if (operands.isEmpty()) {
            operands.add(BigDecimal.ZERO);
            operators.add(operator);
        } else {
            operators.set(operators.size() - 1, operator);
        }
        return true;
    }

    /**
     * Toggles the sign of the number being typed (or of the last result).
     *
     * @return false while an error is displayed
     */
    public boolean toggleSign() {
        if (errorMessage != null) {
            return false;
        }
        adoptResult();
        if (entry.isEmpty()) {
            entry = "-0";
        } else if (entry.startsWith("-")) {
            entry = entry.substring(1);
        } else {
            entry = "-" + entry;
        }
        return true;
    }

    /**
     * Applies the percent function to the number being typed.
     *
     * @return false if there is no number or an error is displayed
     */
    public boolean percent() {
        if (errorMessage != null) {
            return false;
        }
        adoptResult();
        if (entry.isEmpty()) {
            return false;
        }
        BigDecimal fraction = parse(entry).movePointLeft(2);
        BigDecimal converted = fraction;

        if (!operators.isEmpty()) {
            Operator pending = operators.get(operators.size() - 1);
            if (!pending.isMultiplicative()) {
                // "200 + 10 %" means 10 percent of 200.
                List<BigDecimal> baseValues = new ArrayList<>(operands);
                List<Operator> baseOperators =
                        new ArrayList<>(operators.subList(0, operators.size() - 1));
                try {
                    converted = evaluate(baseValues, baseOperators).multiply(fraction);
                } catch (ArithmeticException ex) {
                    return fail(buildExpression(operands, operators), ex.getMessage());
                }
            }
        }
        entry = format(converted);
        entryLocked = true;
        return true;
    }

    /**
     * Deletes the last typed character. If nothing is being typed, removes the
     * pending operator and restores the number before it.
     *
     * @return false if there was nothing to delete
     */
    public boolean backspace() {
        if (errorMessage != null) {
            clear();
            return true;
        }
        adoptResult();
        entryLocked = false;
        if (!entry.isEmpty()) {
            entry = entry.substring(0, entry.length() - 1);
            if (entry.equals("-")) {
                entry = "";
            }
            return true;
        }
        if (!operators.isEmpty()) {
            operators.remove(operators.size() - 1);
            entry = format(operands.remove(operands.size() - 1));
            return true;
        }
        return false;
    }

    /**
     * Evaluates the current expression.
     *
     * @return false if the calculation produced an error
     */
    public boolean calculate() {
        if (errorMessage != null) {
            return false;
        }
        if (evaluated) {
            return true;
        }
        List<BigDecimal> values = new ArrayList<>(operands);
        List<Operator> ops = new ArrayList<>(operators);
        if (!entry.isEmpty()) {
            values.add(parse(entry));
        } else if (!ops.isEmpty()) {
            ops.remove(ops.size() - 1); // ignore a dangling operator
        }
        if (values.isEmpty()) {
            return true; // nothing to calculate
        }

        String expression = buildExpression(values, ops) + " =";
        try {
            BigDecimal result = evaluate(values, ops);
            if (result.abs().compareTo(OVERFLOW_LIMIT) >= 0) {
                throw new ArithmeticException(ERROR_OVERFLOW);
            }
            resultText = format(result);
            completedExpression = expression;
            operands.clear();
            operators.clear();
            entry = "";
            entryLocked = false;
            evaluated = true;
            return true;
        } catch (ArithmeticException ex) {
            return fail(expression, ex.getMessage());
        }
    }

    /** @return the large main display text */
    public String getDisplayText() {
        if (errorMessage != null) {
            return errorMessage;
        }
        if (evaluated) {
            return resultText;
        }
        if (!entry.isEmpty()) {
            return entry;
        }
        if (!operands.isEmpty()) {
            return format(operands.get(operands.size() - 1));
        }
        return "0";
    }

    /** @return the small expression line shown above the main display */
    public String getExpressionText() {
        if (errorMessage != null || evaluated) {
            return completedExpression;
        }
        return buildExpression(operands, operators);
    }

    /** @return true while an error message is displayed */
    public boolean hasError() {
        return errorMessage != null;
    }

    // ------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------

    /** Starts a fresh calculation if an error or a result is on screen. */
    private void prepareForNewEntry() {
        if (errorMessage != null || evaluated) {
            clear();
        }
        if (entryLocked) {
            entry = "";
            entryLocked = false;
        }
    }

    /** Turns a displayed result into the number being edited. */
    private void adoptResult() {
        if (!evaluated) {
            return;
        }
        entry = resultText;
        operands.clear();
        operators.clear();
        completedExpression = "";
        evaluated = false;
        entryLocked = false;
    }

    private boolean fail(String expression, String message) {
        operands.clear();
        operators.clear();
        entry = "";
        entryLocked = false;
        evaluated = false;
        completedExpression = expression;
        errorMessage = message;
        return false;
    }

    /** Evaluates with precedence. Both lists are modified, so pass copies. */
    private static BigDecimal evaluate(List<BigDecimal> values, List<Operator> ops) {
        int i = 0;
        while (i < ops.size()) {
            Operator op = ops.get(i);
            if (op.isMultiplicative()) {
                values.set(i, op.apply(values.get(i), values.get(i + 1)));
                values.remove(i + 1);
                ops.remove(i);
            } else {
                i++;
            }
        }
        BigDecimal result = values.get(0);
        for (int k = 0; k < ops.size(); k++) {
            result = ops.get(k).apply(result, values.get(k + 1));
        }
        return result;
    }

    private static String buildExpression(List<BigDecimal> values, List<Operator> ops) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            sb.append(format(values.get(i)));
            if (i < ops.size()) {
                sb.append(' ').append(ops.get(i).getSymbol()).append(' ');
            }
        }
        return sb.toString().trim();
    }

    private static int countDigits(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (Character.isDigit(text.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    private static BigDecimal parse(String text) {
        String cleaned = text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
        return new BigDecimal(cleaned);
    }

    /** Rounds to 12 decimals and removes trailing zeros (no exponent notation). */
    private static String format(BigDecimal value) {
        BigDecimal rounded = value.setScale(RESULT_SCALE, RoundingMode.HALF_UP);
        if (rounded.signum() == 0) {
            return "0";
        }
        return rounded.stripTrailingZeros().toPlainString();
    }
}