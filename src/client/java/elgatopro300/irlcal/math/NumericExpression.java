package elgatopro300.irlcal.math;

/**
 * Evaluates the short sums typed in number fields, such as {@code 12/5} or {@code -(3+1.5)*2}.
 */
public final class NumericExpression
{
    private static final int MAX_DEPTH = 32;

    private final String text;
    private int position;
    private int depth;

    /**
     * Result of the expression, or NaN when it is not a complete and finite one.
     */
    public static double evaluate(String text)
    {
        if (text == null)
        {
            return Double.NaN;
        }

        NumericExpression expression = new NumericExpression(text.replace(',', '.').replace(" ", ""));
        double result = expression.sum();

        return expression.position == expression.text.length() && Double.isFinite(result) ? result : Double.NaN;
    }

    /**
     * True for the characters an expression can have.
     */
    public static boolean accepts(char character)
    {
        return character >= '0' && character <= '9' || ".,+-*/%() ".indexOf(character) >= 0;
    }

    private NumericExpression(String text)
    {
        this.text = text;
    }

    private double sum()
    {
        double value = this.product();

        while (true)
        {
            if (this.take('+'))
            {
                value += this.product();
            }
            else if (this.take('-'))
            {
                value -= this.product();
            }
            else
            {
                return value;
            }
        }
    }

    private double product()
    {
        double value = this.factor();

        while (true)
        {
            if (this.take('*'))
            {
                value *= this.factor();
            }
            else if (this.take('/'))
            {
                value /= this.factor();
            }
            else if (this.take('%'))
            {
                value %= this.factor();
            }
            else
            {
                return value;
            }
        }
    }

    private double factor()
    {
        this.depth++;

        double value = this.depth > MAX_DEPTH ? Double.NaN : this.signed();

        this.depth--;

        return value;
    }

    private double signed()
    {
        if (this.take('-'))
        {
            return -this.factor();
        }

        if (this.take('+'))
        {
            return this.factor();
        }

        if (this.take('('))
        {
            double value = this.sum();

            return this.take(')') ? value : Double.NaN;
        }

        return this.number();
    }

    private double number()
    {
        int start = this.position;

        while (this.position < this.text.length() && (Character.isDigit(this.text.charAt(this.position)) || this.text.charAt(this.position) == '.'))
        {
            this.position++;
        }

        try
        {
            return Double.parseDouble(this.text.substring(start, this.position));
        }
        catch (NumberFormatException e)
        {
            return Double.NaN;
        }
    }

    private boolean take(char character)
    {
        if (this.position < this.text.length() && this.text.charAt(this.position) == character)
        {
            this.position++;

            return true;
        }

        return false;
    }
}
