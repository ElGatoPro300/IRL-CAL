package elgatopro300.irlcal.ui.elements.trackpad;

import elgatopro300.irlcal.math.NumericExpression;

/**
 * Text being typed in a trackpad. It starts selected, so typing replaces the old number.
 */
public final class TrackpadEditor
{
    private static final int MAX_LENGTH = 48;

    private final String original;
    private String text;
    private int cursor;
    private boolean selected = true;

    public TrackpadEditor(String text)
    {
        this.original = text;
        this.text = text;
        this.cursor = text.length();
    }

    public String getText()
    {
        return this.text;
    }

    public int getCursor()
    {
        return this.cursor;
    }

    public boolean isSelected()
    {
        return this.selected;
    }

    /**
     * Typed number, or NaN when it is wrong or was not changed: the shown text is rounded, so reading it back
     * would change the value.
     */
    public double getResult()
    {
        return this.text.equals(this.original) ? Double.NaN : NumericExpression.evaluate(this.text);
    }

    public void type(char character)
    {
        if (!NumericExpression.accepts(character))
        {
            return;
        }

        this.deleteSelection();

        if (this.text.length() < MAX_LENGTH)
        {
            this.text = this.text.substring(0, this.cursor) + character + this.text.substring(this.cursor);
            this.cursor++;
        }
    }

    public void selectAll()
    {
        this.selected = !this.text.isEmpty();
        this.cursor = this.text.length();
    }

    public void moveTo(int index)
    {
        this.selected = false;
        this.cursor = Math.max(0, Math.min(this.text.length(), index));
    }

    public void move(int offset)
    {
        if (this.selected)
        {
            this.moveTo(offset < 0 ? 0 : this.text.length());
        }
        else
        {
            this.moveTo(this.cursor + offset);
        }
    }

    /**
     * Deletes the character before the cursor, or the one after it.
     */
    public void delete(boolean before)
    {
        if (this.deleteSelection())
        {
            return;
        }

        int from = before ? this.cursor - 1 : this.cursor;

        if (from >= 0 && from < this.text.length())
        {
            this.text = this.text.substring(0, from) + this.text.substring(from + 1);
            this.cursor = from;
        }
    }

    private boolean deleteSelection()
    {
        if (!this.selected)
        {
            return false;
        }

        this.text = "";
        this.cursor = 0;
        this.selected = false;

        return true;
    }
}
