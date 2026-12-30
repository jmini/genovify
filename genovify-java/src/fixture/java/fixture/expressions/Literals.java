package fixture.expressions;

import java.util.Map;
import java.util.concurrent.TimeUnit;

public class Literals {

    public static final String[] STRINGS = {
            "",
            "plain",
            "\"quoted\" 'single'",
            "C:\\new\\users",
            "line\nother\r\n\ttab\b\f\u0000\u0085\u2028",
            "é € 𝄞",
            "ends with a new line\n",
            "\n",
            "\n\n first",
            "  indented\n    more  \n\nspaces at the end  ",
            "\"\"\"triple\"\"\"\"",
            "\\u0041 \\",
            "a\""
    };

    public static final String[] TEXT_BLOCKS = {
            """
                    \
                    """,
            """
                    plain\
                    """,
            """
                    "quoted" 'single'\
                    """,
            """
                    C:\\new\\users\
                    """,
            """
                    line
                    other\r
                    \ttab\b\f\u0000\u0085\u2028\
                    """,
            """
                    é € 𝄞\
                    """,
            """
                    ends with a new line
                    """,
            """

                    """,
            """


                     first\
                    """,
            """
                      indented
                        more \s

                    spaces at the end \s\
                    """,
            """
                    ""\"triple""\""\
                    """,
            """
                    \\u0041 \\\
                    """,
            """
                    a"\
                    """
    };

    public static final Object[] CHARS = { 'a', '\'', '"', '\\', '\n', '\u0000', '€' };

    public static final Object[] INTS = { 0, -1, -2147483648 };

    public static final Object[] LONGS = { 1L, -9223372036854775808L };

    public static final Object[] BYTES = { (byte) -1 };

    public static final Object[] SHORTS = { (short) 300 };

    public static final Object[] BOOLEANS = { true, false };

    public static final Object[] FLOATS = { 1.5f, 1.4E-45f, Float.NaN, Float.NEGATIVE_INFINITY };

    public static final Object[] DOUBLES = { 0.1, 1.0E300, Double.POSITIVE_INFINITY, Double.NaN };

    public static final Object[] OTHERS = { null, TimeUnit.DAYS, Map.Entry.class, int.class, String[].class };

    public static final Object[] NOTHING = {};
}
