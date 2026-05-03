package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.util.CsvUtil;

class CsvUtilTest {

    @Test
    void parseLine_simpleCommaSeparatedLine_returnsFields() {
        String[] result = CsvUtil.parseLine("a,b,c");

        assertArrayEquals(new String[]{"a", "b", "c"}, result);
    }

    @Test
    void parseLine_quotedComma_keepsCommaInsideField() {
        String[] result = CsvUtil.parseLine("id1,\"Hallo, Welt\",EXPENSE");

        assertArrayEquals(new String[]{"id1", "Hallo, Welt", "EXPENSE"}, result);
    }

    @Test
    void parseLine_escapedQuotes_decodesQuotes() {
        String[] result = CsvUtil.parseLine("\"Er sagte \"\"Hallo\"\"\"");

        assertArrayEquals(new String[]{"Er sagte \"Hallo\""}, result);
    }

    @Test
    void parseLine_emptyString_returnsEmptyArray() {
        assertEquals(0, CsvUtil.parseLine("").length);
    }

    @Test
    void parseLine_null_returnsEmptyArray() {
        assertEquals(0, CsvUtil.parseLine(null).length);
    }

    @Test
    void escapeField_plainText_returnsSameText() {
        assertEquals("Hallo", CsvUtil.escapeField("Hallo"));
    }

    @Test
    void escapeField_null_returnsEmptyString() {
        assertEquals("", CsvUtil.escapeField(null));
    }

    @Test
    void escapeField_withComma_wrapsInQuotes() {
        assertEquals("\"Hallo, Welt\"", CsvUtil.escapeField("Hallo, Welt"));
    }

    @Test
    void escapeField_withQuotes_escapesQuotes() {
        assertEquals("\"Er sagte \"\"Ja\"\"\"", CsvUtil.escapeField("Er sagte \"Ja\""));
    }

    @Test
    void buildLine_escapesSpecialFields() {
        String result = CsvUtil.buildLine("id1", "Hallo, Welt", "Er sagte \"Ja\"");

        assertEquals("id1,\"Hallo, Welt\",\"Er sagte \"\"Ja\"\"\"", result);
    }
}