package ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.Transaction;
import ch.zhaw.zh.budget.pm3fs26it24ta_winteam5.model.TransactionType;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/**
 * Generates a PDF financial report from a list of transactions.
 *
 * <p>Sections: header banner, KPIs, visual charts (pie + budget bar),
 * category table, transaction listing, footer.</p>
 *
 * @author Team 5
 * @version 1.0
 * @since 04.05.2026
 */
public class FinancialReportPdfExporter {

    /** Page margin in points applied to all four sides. */
    private static final float MARGIN    = 50f;
    /** Full A4 page width in points. */
    private static final float PAGE_W    = PDRectangle.A4.getWidth();
    /** Full A4 page height in points. */
    private static final float PAGE_H    = PDRectangle.A4.getHeight();
    /** Usable content width (page width minus both margins). */
    private static final float CONTENT_W = PAGE_W - 2 * MARGIN;

    /** Date formatter for transaction dates in the transaction table. */
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d.M.yyyy");
    /** Date formatter for the report generation date in the header and footer. */
    private static final DateTimeFormatter NOW_FMT  = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    // Named colours (R, G, B in 0..1)
    /** Accent blue used for header, KPI cards, and section underlines. */
    private static final float[] BLUE   = {0.231f, 0.510f, 0.965f};
    /** Light grey used for table row shading and bar chart tracks. */
    private static final float[] GRAY   = {0.898f, 0.910f, 0.922f};
    /** Green used for income and positive balance values. */
    private static final float[] GREEN  = {0.086f, 0.639f, 0.290f};
    /** Red used for expense and negative balance values. */
    private static final float[] RED    = {0.863f, 0.149f, 0.149f};
    /** Near-black used for body text. */
    private static final float[] DARK   = {0.067f, 0.094f, 0.153f};
    /** Pure white used for text on coloured backgrounds. */
    private static final float[] WHITE  = {1f, 1f, 1f};
    /** Off-white background used for KPI cards. */
    private static final float[] LIGHT  = {0.976f, 0.980f, 0.984f};
    /** Muted grey used for secondary labels. */
    private static final float[] MUTED  = {0.42f,  0.45f,  0.50f};
    /** Purple accent used for the approved-budget KPI card. */
    private static final float[] PURPLE = {0.545f, 0.361f, 0.965f};

    /** Colour wheel cycled when filling pie chart slices. */
    private static final float[][] PIE_COLORS = {
        {0.231f, 0.510f, 0.965f},  // blue
        {0.961f, 0.620f, 0.044f},  // orange
        {0.545f, 0.361f, 0.965f},  // purple
        {0.067f, 0.757f, 0.698f},  // teal
        {0.965f, 0.384f, 0.231f},  // coral
        {0.341f, 0.451f, 0.565f},  // steel
        {0.800f, 0.200f, 0.600f},  // pink
        {0.400f, 0.700f, 0.200f},  // lime
    };

    /** The PDFBox document being built. */
    private PDDocument         doc;
    /** The active content stream for the current page. */
    private PDPageContentStream cs;
    /** Current vertical drawing position in points (decreases as content is added). */
    private float              y;

    /** Private constructor — use {@link #export} to create and run an instance. */
    private FinancialReportPdfExporter() {}

    /**
     * Entry point: creates a new exporter instance and writes the PDF to the given file.
     *
     * @param file           target file to write the PDF to
     * @param selectedPlan   display label of the selected plan (shown in header and file name)
     * @param transactions   non-cancelled transactions to include in the report
     * @param approvedBudget total approved budget for the selected scope
     * @throws IOException if the PDF cannot be created or written
     */
    public static void export(File file, String selectedPlan,
                              List<Transaction> transactions, BigDecimal approvedBudget)
            throws IOException {
        new FinancialReportPdfExporter()
                .generate(file, selectedPlan, transactions, approvedBudget);
    }

    // -------------------------------------------------------------------------
    // Top-level orchestration
    // -------------------------------------------------------------------------

    /**
     * Builds all report sections in sequence and saves the document.
     *
     * @param file           target file
     * @param selectedPlan   display label of the selected plan
     * @param transactions   transactions to include
     * @param approvedBudget total approved budget
     * @throws IOException if any PDF operation fails
     */
    private void generate(File file, String selectedPlan,
                          List<Transaction> transactions, BigDecimal approvedBudget)
            throws IOException {
        doc = new PDDocument();
        newPage();

        drawPageHeader(selectedPlan);
        drawKpiSection(transactions, approvedBudget);
        drawChartsSection(transactions, approvedBudget);
        drawCategorySection(transactions);
        drawTransactionSection(transactions);
        drawFooter();

        closeStream();
        doc.save(file);
        doc.close();
    }

    // -------------------------------------------------------------------------
    // Page management
    // -------------------------------------------------------------------------

    /** Closes the current content stream, adds a new A4 page, and resets {@link #y}. */
    private void newPage() throws IOException {
        if (cs != null) closeStream();
        PDPage page = new PDPage(PDRectangle.A4);
        doc.addPage(page);
        cs = new PDPageContentStream(doc, page);
        y = PAGE_H - MARGIN;
    }

    /** Closes the current page content stream if one is open. */
    private void closeStream() throws IOException {
        if (cs != null) { cs.close(); cs = null; }
    }

    /**
     * Starts a new page if the remaining vertical space is insufficient.
     *
     * @param needed minimum vertical space required in points
     * @throws IOException if starting a new page fails
     */
    private void ensureSpace(float needed) throws IOException {
        if (y - needed < MARGIN + 30) newPage();
    }

    // -------------------------------------------------------------------------
    // Sections
    // -------------------------------------------------------------------------

    /**
     * Draws the blue banner header with the report title, creation date, and plan label.
     *
     * @param selectedPlan display label of the selected plan shown in the banner
     * @throws IOException if any drawing operation fails
     */
    private void drawPageHeader(String selectedPlan) throws IOException {
        fillRect(MARGIN, y - 60, CONTENT_W, 60, BLUE);
        setFill(WHITE);
        drawText("Globaler Finanzbericht", PDType1Font.HELVETICA_BOLD, 18, MARGIN + 12, y - 24);
        drawText("Erstellt am " + LocalDate.now().format(NOW_FMT),
                PDType1Font.HELVETICA, 9, MARGIN + 12, y - 42);
        String label = "Plan: " + selectedPlan;
        drawText(label, PDType1Font.HELVETICA, 9,
                MARGIN + CONTENT_W - textWidth(label, PDType1Font.HELVETICA, 9) - 8, y - 42);
        y -= 72;
    }

    /**
     * Draws the KPI summary row with income, expense, balance, transaction count, and budget cards.
     *
     * @param transactions   transactions to aggregate for the KPI values
     * @param approvedBudget total approved budget for the current scope
     * @throws IOException if any drawing operation fails
     */
    private void drawKpiSection(List<Transaction> transactions, BigDecimal approvedBudget)
            throws IOException {
        BigDecimal income  = sum(transactions, TransactionType.INCOME);
        BigDecimal expense = sum(transactions, TransactionType.EXPENSE);
        BigDecimal balance = income.subtract(expense);
        long   count   = transactions.size();

        ensureSpace(120);
        sectionTitle("Kennzahlen");

        float cardW = (CONTENT_W - 9) / 4f;
        float cardH = 46;

        kpiCard(MARGIN,                    y, cardW, cardH, "Einnahmen",     fmt(income),          GREEN);
        kpiCard(MARGIN + (cardW + 3),      y, cardW, cardH, "Ausgaben",      fmt(expense),         RED);
        kpiCard(MARGIN + (cardW + 3) * 2,  y, cardW, cardH, "Bilanz",        fmt(balance),         balance.compareTo(BigDecimal.ZERO) >= 0 ? GREEN : RED);
        kpiCard(MARGIN + (cardW + 3) * 3,  y, cardW, cardH, "Transaktionen", String.valueOf(count), BLUE);
        y -= cardH + 6;

        kpiCard(MARGIN, y, CONTENT_W, cardH,
                "Genehmigtes Budget (bewilligter Gesamtbetrag)", fmt(approvedBudget), PURPLE);
        y -= cardH + 14;
    }

    /**
     * Draws a two-column visual section: a category pie chart on the left and a
     * budget-utilisation bar chart on the right.
     *
     * @param transactions   transactions to use for chart data
     * @param approvedBudget total approved budget for the bar chart reference
     * @throws IOException if any drawing operation fails
     */
    private void drawChartsSection(List<Transaction> transactions, BigDecimal approvedBudget)
            throws IOException {
        Map<String, BigDecimal> byCategory = expenseByCategory(transactions);
        BigDecimal totalExpense = sum(transactions, TransactionType.EXPENSE);

        float sectionH = 175f;
        ensureSpace(sectionH + 36);
        sectionTitle("Visuelle Auswertung");

        float colW    = (CONTENT_W - 12) / 2f;
        float startY  = y;

        drawPieColumn(MARGIN, startY, colW, byCategory);
        drawBudgetBarColumn(MARGIN + colW + 12, startY, colW, totalExpense, approvedBudget);

        y = startY - sectionH;
    }

    /**
     * Draws a sortable table of expense totals grouped by category with percentage shares.
     *
     * @param transactions transactions whose expenses are grouped and totalled
     * @throws IOException if any drawing operation fails
     */
    private void drawCategorySection(List<Transaction> transactions) throws IOException {
        Map<String, BigDecimal> byCategory = expenseByCategory(transactions);
        BigDecimal total = byCategory.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        ensureSpace(40 + byCategory.size() * 18 + 10);
        sectionTitle("Ausgaben nach Kategorie");

        float[] cols = {CONTENT_W * 0.65f, CONTENT_W * 0.35f};
        tableHeader(new String[]{"Kategorie", "Betrag"}, cols);

        boolean shade = false;
        for (Map.Entry<String, BigDecimal> e : byCategory.entrySet().stream()
            .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed()).toList()) {
            String pct = total.compareTo(BigDecimal.ZERO) > 0
                ? String.format(Locale.GERMAN, " (%.1f%%)", e.getValue().divide(total, 4, RoundingMode.HALF_UP).doubleValue() * 100) : "";
            tableRow(new String[]{e.getKey() + pct, fmt(e.getValue())}, cols, shade,
                    new boolean[]{false, true});
            shade = !shade;
        }
        y -= 6;
    }

    /**
     * Draws the most recent transactions table (up to 20 rows) sorted by date descending.
     *
     * @param transactions transactions to list (already filtered, sorted here)
     * @throws IOException if any drawing operation fails
     */
    private void drawTransactionSection(List<Transaction> transactions) throws IOException {
        List<Transaction> sorted = transactions.stream()
                .filter(t -> t.getDate() != null)
                .sorted(Comparator.comparing(Transaction::getDate).reversed())
                .limit(20).toList();

        ensureSpace(40 + Math.min(sorted.size(), 6) * 18);
        sectionTitle("Letzte Transaktionen (max. 20)");

        float[] cols = {
            CONTENT_W * 0.13f, CONTENT_W * 0.18f,
            CONTENT_W * 0.40f, CONTENT_W * 0.14f, CONTENT_W * 0.15f
        };
        tableHeader(new String[]{"Datum", "Kategorie", "Beschreibung", "Typ", "Betrag"}, cols);

        boolean shade = false;
        for (Transaction t : sorted) {
            ensureSpace(20);
            tableRow(new String[]{
                t.getDate().format(DATE_FMT),
                truncate(t.getCategory(), 14),
                truncate(t.getDescription(), 32),
                t.getType() == TransactionType.INCOME ? "Einnahme" : "Ausgabe",
                (t.getType() == TransactionType.INCOME ? "+" : "-") + fmt(t.getAmount())
            }, cols, shade, new boolean[]{false, false, false, false, true});
            shade = !shade;
        }
        y -= 6;
    }

    /** Draws a thin separator line and the report footer with app name and date. */
    private void drawFooter() throws IOException {
        setFill(GRAY);
        cs.addRect(MARGIN, MARGIN - 4, CONTENT_W, 1);
        cs.fill();
        setFill(DARK);
        drawText("BudgetPlan · Globaler Finanzbericht · " + LocalDate.now().format(NOW_FMT),
                PDType1Font.HELVETICA, 8, MARGIN, MARGIN - 16);
    }

    // -------------------------------------------------------------------------
    // Chart columns
    // -------------------------------------------------------------------------

    /**
     * Draws a donut pie chart with a colour-coded legend in the given column area.
     *
     * @param x          left edge of the column in points
     * @param startY     top y coordinate of the column
     * @param colW       width of the column in points
     * @param byCategory expense amounts keyed by category name
     * @throws IOException if any drawing operation fails
     */
    private void drawPieColumn(float x, float startY, float colW,
                               Map<String, BigDecimal> byCategory) throws IOException {
        columnLabel("Ausgaben nach Kategorie", x, startY);

        if (byCategory.isEmpty()) {
            setFill(MUTED);
            drawText("Keine Ausgaben vorhanden", PDType1Font.HELVETICA, 8, x, startY - 20);
            return;
        }

        float radius  = 58f;
        float cx      = x + radius + 2;
        float cy      = startY - 20 - radius;     // centre of pie
        double total  = byCategory.values().stream().map(BigDecimal::doubleValue).mapToDouble(Double::doubleValue).sum();

        // Draw slices (clockwise from 12 o'clock)
        double angle = Math.PI / 2.0;
        int colorIdx = 0;
        for (BigDecimal value : byCategory.values()) {
            double sweep = -(value.doubleValue() / total) * 2.0 * Math.PI; // negative = clockwise
            drawPieSlice(cx, cy, radius, (float) angle, (float) sweep,
                         PIE_COLORS[colorIdx % PIE_COLORS.length]);
            angle += sweep;
            colorIdx++;
        }

        // White centre circle → donut effect
        fillCircle(cx, cy, radius * 0.42f, WHITE);

        // Legend (right of pie)
        float legendX = cx + radius + 10;
        float legendY = startY - 20;
        colorIdx = 0;
        for (Map.Entry<String, BigDecimal> e : byCategory.entrySet()) {
            if (legendY < cy - radius) break;
            float[] col = PIE_COLORS[colorIdx % PIE_COLORS.length];
            fillRect(legendX, legendY - 7, 8, 8, col);
            setFill(DARK);
                double pct = e.getValue().doubleValue() / total * 100;
            drawText(String.format(Locale.GERMAN, "%s  %.1f%%",
                        truncate(e.getKey(), 13), pct),
                     PDType1Font.HELVETICA, 7.5f, legendX + 11, legendY - 6);
            legendY -= 14;
            colorIdx++;
        }
    }

    /**
     * Draws a budget-utilisation bar chart in the given column area.
     *
     * <p>Shows three horizontal bars:
     * <ol>
     *   <li>Genehmigtes Budget — full-width reference bar</li>
     *   <li>Ausgaben gebucht — proportional red bar</li>
     *   <li>Verbleibend — remainder bar (green or red if over-budget)</li>
     * </ol>
     */
    private void drawBudgetBarColumn(float x, float startY, float colW,
                                     BigDecimal expense, BigDecimal approvedBudget) throws IOException {
        columnLabel("Budget-Auslastung", x, startY);

        float barH     = 22f;
        float labelW   = 95f;
        float barX     = x + labelW;
        float barW     = colW - labelW - 4f;
        float fy       = startY - 24;

        // — Approved budget (reference) —
        budgetBar(x, fy, barX, barW, barH,
            "Genehmigtes Budget", fmt(approvedBudget), GRAY, 1.0f, false);
        fy -= barH + 10;

        // — Expenses —
        double approved = approvedBudget.doubleValue();
        double expenseValue = expense.doubleValue();
        double expRatio = approved > 0 ? Math.min(expenseValue / approved, 1.0) : 1.0;
        boolean overBudget = expense.compareTo(approvedBudget) > 0;
        budgetBar(x, fy, barX, barW, barH,
            "Ausgaben gebucht", fmt(expense), RED, (float) expRatio, false);
        fy -= barH + 10;

        // — Remaining —
        BigDecimal remaining = approvedBudget.subtract(expense);
        double remRatio     = approved > 0
            ? Math.max(0, Math.min(remaining.doubleValue() / approved, 1.0)) : 0.0;
        float[] remColor    = overBudget ? RED : GREEN;
        String  remLabel    = overBudget
            ? "-" + fmt(remaining.abs()) : fmt(remaining);
        budgetBar(x, fy, barX, barW, barH,
                "Verbleibend", remLabel, remColor, (float) remRatio, overBudget);
        fy -= barH + 14;

        // — Percentage summary —
        if (approved > 0) {
            double pct = expenseValue / approved * 100;
            setFill(overBudget ? RED : DARK);
            drawText(String.format(Locale.GERMAN,
                    "Budgetauslastung: %.1f%%  %s",
                    pct, overBudget ? "(Budget ueberschritten)" : ""),
                    PDType1Font.HELVETICA_BOLD, 8.5f, x, fy);
        }
    }

    // -------------------------------------------------------------------------
    // Chart primitives
    // -------------------------------------------------------------------------

    /**
     * Draws a single pie slice as a filled sector using Bézier arc approximation.
     * The sweep is negative for clockwise direction (PDF coordinate space).
     */
    private void drawPieSlice(float cx, float cy, float r,
                               float startAngle, float sweepAngle,
                               float[] color) throws IOException {
        cs.setNonStrokingColor(color[0], color[1], color[2]);
        cs.moveTo(cx, cy);
        cs.lineTo(
            cx + r * (float) Math.cos(startAngle),
            cy + r * (float) Math.sin(startAngle));

        float remaining = Math.abs(sweepAngle);
        float sign      = sweepAngle < 0 ? -1f : 1f;
        float angle     = startAngle;
        float maxSeg    = (float) (Math.PI / 2.0);

        while (remaining > 1e-4f) {
            float seg = sign * Math.min(remaining, maxSeg);
            appendArcSegment(cx, cy, r, angle, seg);
            angle     += seg;
            remaining -= Math.abs(seg);
        }

        cs.lineTo(cx, cy);
        cs.fill();

        // Thin white divider line between slices
        cs.setStrokingColor(1f, 1f, 1f);
        cs.setLineWidth(0.8f);
        cs.moveTo(cx, cy);
        cs.lineTo(
            cx + r * (float) Math.cos(startAngle),
            cy + r * (float) Math.sin(startAngle));
        cs.stroke();
    }

    /**
     * Appends a single arc segment (≤ 90°) to the current path using a cubic Bézier.
     * Works for both positive (CCW) and negative (CW) sweep angles.
     */
    private void appendArcSegment(float cx, float cy, float r,
                                   float startAngle, float sweepAngle) throws IOException {
        float k        = (4f / 3f) * (float) Math.tan(sweepAngle / 4f);
        float endAngle = startAngle + sweepAngle;

        float x1 = cx + r * (float) Math.cos(startAngle);
        float y1 = cy + r * (float) Math.sin(startAngle);
        float x4 = cx + r * (float) Math.cos(endAngle);
        float y4 = cy + r * (float) Math.sin(endAngle);

        cs.curveTo(
            x1 - k * r * (float) Math.sin(startAngle),
            y1 + k * r * (float) Math.cos(startAngle),
            x4 + k * r * (float) Math.sin(endAngle),
            y4 - k * r * (float) Math.cos(endAngle),
            x4, y4);
    }

    /**
     * Fills a circle using four cubic Bézier segments (used to punch the donut hole).
     *
     * @param cx    centre x coordinate
     * @param cy    centre y coordinate
     * @param r     radius in points
     * @param color RGB fill colour
     * @throws IOException if any drawing operation fails
     */
    private void fillCircle(float cx, float cy, float r, float[] color) throws IOException {
        cs.setNonStrokingColor(color[0], color[1], color[2]);
        float k = (4f / 3f) * (float) Math.tan(Math.PI / 8f); // quarter-circle k
        // Approximate full circle with 4 Bézier segments
        cs.moveTo(cx + r, cy);
        cs.curveTo(cx + r, cy + k * r,  cx + k * r, cy + r,  cx,     cy + r);
        cs.curveTo(cx - k * r, cy + r,  cx - r, cy + k * r,  cx - r, cy);
        cs.curveTo(cx - r, cy - k * r,  cx - k * r, cy - r,  cx,     cy - r);
        cs.curveTo(cx + k * r, cy - r,  cx + r, cy - k * r,  cx + r, cy);
        cs.fill();
    }

    /**
     * Draws one horizontal budget bar with a left label and an inset value.
     *
     * @param labelX    left edge for the label text
     * @param fy        top y of the bar
     * @param barX      left edge of the bar area
     * @param barW      total bar width
     * @param barH      bar height
     * @param label     row label (left of bar)
     * @param valueText text to show inside the filled area
     * @param color     fill colour for the filled portion
     * @param ratio     filled fraction (0..1)
     * @param strikeout draw a thin over-budget indicator line
     */
    private void budgetBar(float labelX, float fy, float barX, float barW, float barH,
                            String label, String valueText, float[] color,
                            float ratio, boolean strikeout) throws IOException {
        // Label
        setFill(DARK);
        drawText(label, PDType1Font.HELVETICA, 8f, labelX, fy - barH / 2f + 3f);

        // Track (background)
        fillRect(barX, fy - barH, barW, barH, new float[]{0.92f, 0.93f, 0.94f});

        // Filled portion
        float fillW = barW * ratio;
        if (fillW > 0) fillRect(barX, fy - barH, fillW, barH, color);

        // Value label inside filled area (or after it if too narrow)
        String valStr = sanitize(valueText);
        float  valTW  = textWidth(valStr, PDType1Font.HELVETICA_BOLD, 7.5f);
        boolean inside = fillW > valTW + 8;
        setFill(inside ? WHITE : DARK);
        float valX = inside ? barX + fillW - valTW - 4 : barX + fillW + 4;
        drawText(valStr, PDType1Font.HELVETICA_BOLD, 7.5f, valX, fy - barH / 2f + 3f);

        // Optional over-budget marker
        if (strikeout) {
            cs.setStrokingColor(RED[0], RED[1], RED[2]);
            cs.setLineWidth(1f);
            cs.moveTo(barX, fy - barH / 2f);
            cs.lineTo(barX + barW, fy - barH / 2f);
            cs.stroke();
        }
    }

    // -------------------------------------------------------------------------
    // Layout helpers
    // -------------------------------------------------------------------------

    /**
     * Draws a bold section title with a thin blue underline and advances {@link #y}.
     *
     * @param title section heading text
     * @throws IOException if any drawing operation fails
     */
    private void sectionTitle(String title) throws IOException {
        ensureSpace(22);
        setFill(DARK);
        drawText(title, PDType1Font.HELVETICA_BOLD, 12, MARGIN, y);
        y -= 6;
        setFill(BLUE);
        cs.addRect(MARGIN, y, CONTENT_W, 1.5f);
        cs.fill();
        y -= 8;
    }

    /**
     * Draws a muted sub-heading label above a chart column.
     *
     * @param title  label text
     * @param x      left edge in points
     * @param startY top y coordinate of the column
     * @throws IOException if any drawing operation fails
     */
    private void columnLabel(String title, float x, float startY) throws IOException {
        setFill(MUTED);
        drawText(title, PDType1Font.HELVETICA_BOLD, 9f, x, startY - 2f);
    }

    /**
     * Draws a KPI card with a coloured left border, a muted label, and a bold value.
     *
     * @param x      left edge of the card in points
     * @param y      top y coordinate of the card
     * @param w      card width in points
     * @param h      card height in points
     * @param label  muted label text displayed above the value
     * @param value  bold primary value displayed inside the card
     * @param accent RGB colour applied as a narrow left-border strip
     * @throws IOException if any drawing operation fails
     */
    private void kpiCard(float x, float y, float w, float h,
                          String label, String value, float[] accent) throws IOException {
        fillRect(x, y - h, w, h, LIGHT);
        fillRect(x, y - h, 3, h, accent);
        setFill(MUTED);
        drawText(label, PDType1Font.HELVETICA, 8, x + 8, y - 16);
        setFill(DARK);
        drawText(value, PDType1Font.HELVETICA_BOLD, 13, x + 8, y - 34);
    }

    /**
     * Draws a dark-background header row for a data table.
     *
     * @param headers    column header labels in left-to-right order
     * @param colWidths  width of each column in points (must match {@code headers.length})
     * @throws IOException if any drawing operation fails
     */
    private void tableHeader(String[] headers, float[] colWidths) throws IOException {
        float rowH = 18;
        fillRect(MARGIN, y - rowH, CONTENT_W, rowH, new float[]{0.243f, 0.318f, 0.431f});
        setFill(WHITE);
        float cx = MARGIN + 4;
        for (int i = 0; i < headers.length; i++) {
            drawText(headers[i], PDType1Font.HELVETICA_BOLD, 8, cx, y - 12);
            cx += colWidths[i];
        }
        y -= rowH;
    }

    /**
     * Draws a single data row, optionally with a grey shade and per-column right-alignment.
     *
     * @param cells       cell text values in column order
     * @param colWidths   width of each column in points
     * @param shaded      {@code true} to draw a light grey background behind the row
     * @param rightAlign  per-column flag; {@code true} right-aligns the cell text
     * @throws IOException if any drawing operation fails
     */
    private void tableRow(String[] cells, float[] colWidths,
                           boolean shaded, boolean[] rightAlign) throws IOException {
        float rowH = 16;
        if (shaded) fillRect(MARGIN, y - rowH, CONTENT_W, rowH, GRAY);
        setFill(DARK);
        float cx = MARGIN + 4;
        for (int i = 0; i < cells.length; i++) {
            String text = cells[i] != null ? cells[i] : "";
            if (rightAlign != null && rightAlign[i]) {
                float tw = textWidth(text, PDType1Font.HELVETICA, 8);
                drawText(text, PDType1Font.HELVETICA, 8, cx + colWidths[i] - 8 - tw, y - 11);
            } else {
                drawText(text, PDType1Font.HELVETICA, 8, cx, y - 11);
            }
            cx += colWidths[i];
        }
        y -= rowH;
    }

    // -------------------------------------------------------------------------
    // Low-level drawing
    // -------------------------------------------------------------------------

    /**
     * Fills an axis-aligned rectangle with a solid colour.
     *
     * @param x       left edge in points
     * @param yBottom bottom edge in points (PDF coordinate origin is bottom-left)
     * @param w       width in points
     * @param h       height in points
     * @param rgb     RGB fill colour
     * @throws IOException if the drawing operation fails
     */
    private void fillRect(float x, float yBottom, float w, float h, float[] rgb)
            throws IOException {
        cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
        cs.addRect(x, yBottom, w, h);
        cs.fill();
    }

    /**
     * Sets the non-stroking (fill) colour on the current content stream.
     *
     * @param rgb RGB colour components in the range 0..1
     * @throws IOException if the colour operation fails
     */
    private void setFill(float[] rgb) throws IOException {
        cs.setNonStrokingColor(rgb[0], rgb[1], rgb[2]);
    }

    /**
     * Renders a single line of sanitised text at the given position.
     *
     * @param text  text to render
     * @param font  PDF Type-1 font to use
     * @param size  font size in points
     * @param x     left edge of the text baseline in points
     * @param yPos  baseline y position in points
     * @throws IOException if the text operation fails
     */
    private void drawText(String text, PDType1Font font, float size, float x, float yPos)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, yPos);
        cs.showText(sanitize(text));
        cs.endText();
    }

    /**
     * Computes the rendered width of a string in the given font and size.
     *
     * @param text string to measure
     * @param font PDF Type-1 font
     * @param size font size in points
     * @return rendered width in points
     * @throws IOException if the font width lookup fails
     */
    private float textWidth(String text, PDType1Font font, float size) throws IOException {
        return font.getStringWidth(sanitize(text)) / 1000f * size;
    }

    // -------------------------------------------------------------------------
    // Utility
    // -------------------------------------------------------------------------

    /**
     * Groups expense transactions by category and sums their amounts.
     *
     * @param transactions transactions to process
     * @return map from category name to total expense amount, using {@code "Sonstige"} for blank categories
     */
    private Map<String, BigDecimal> expenseByCategory(List<Transaction> transactions) {
        return transactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        t -> (t.getCategory() != null && !t.getCategory().isBlank())
                                ? t.getCategory() : "Sonstige",
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)));
    }

    /**
     * Sums the amounts of all transactions matching the given type.
     *
     * @param transactions list of transactions to aggregate
     * @param type         transaction type to filter by
     * @return sum of matching amounts, or {@link BigDecimal#ZERO} if none
     */
    private BigDecimal sum(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Formats a {@link BigDecimal} as a plain decimal string with two decimal places.
     *
     * @param amount value to format
     * @return formatted string, e.g. {@code "1500.00"}
     */
    private String fmt(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * Truncates a string to a maximum length, appending {@code "..."} if cut.
     *
     * @param s   string to truncate; {@code null} returns an empty string
     * @param max maximum number of characters before truncation
     * @return original string or truncated version ending with {@code "..."}
     */
    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "...";
    }

    /**
     * Replaces characters unsupported by the PDF Type-1 font with ASCII equivalents.
     *
     * @param text input string to sanitise; {@code null} returns an empty string
     * @return sanitised string safe for PDF rendering
     */
    private String sanitize(String text) {
        if (text == null) return "";
        return text.replace("−", "-").replace("…", "...");
    }
}
