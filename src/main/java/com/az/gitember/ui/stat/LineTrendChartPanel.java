package com.az.gitember.ui.stat;

import com.az.gitember.data.ScmStat;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class LineTrendChartPanel extends JPanel {

    private static final int PAD_LEFT   = 70;
    private static final int PAD_RIGHT  = 16;
    private static final int PAD_TOP    = 24;
    private static final int PAD_BOTTOM = 64;
    private static final int Y_TICKS    = 6;

    private static final Color COLOR_ADDED   = new Color(46, 160, 67);
    private static final Color COLOR_DELETED = new Color(248, 81, 73);
    private static final Color COLOR_NET     = new Color(59, 130, 246);

    private List<ScmStat> monthly  = Collections.emptyList();
    private List<String>  labels   = Collections.emptyList();

    private int hoveredIndex = -1;

    private final List<Integer> addedValues   = new ArrayList<>();
    private final List<Integer> deletedValues = new ArrayList<>();
    private final List<Integer> netValues     = new ArrayList<>();

    private long maxAbsValue = 1;

    private static final SimpleDateFormat LABEL_FMT = new SimpleDateFormat("yyyy-MM");

    public LineTrendChartPanel() {
        setPreferredSize(new Dimension(800, 260));
        setToolTipText("");
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int hit = findHoveredIndex(e.getX());
                if (hit != hoveredIndex) { hoveredIndex = hit; repaint(); }
            }
        });
    }

    public void setData(List<ScmStat> stats) {
        this.monthly = stats != null ? stats : Collections.emptyList();

        labels = new ArrayList<>();
        addedValues.clear();
        deletedValues.clear();
        netValues.clear();
        maxAbsValue = 1;

        for (ScmStat s : monthly) {
            String label = s.getDate() != null ? LABEL_FMT.format(s.getDate()) : "";
            labels.add(label);

            Map<String, Integer> added = s.getAddedLines();
            Map<String, Integer> deleted = s.getDeletedLines();

            int totalAdded = added.values().stream().mapToInt(Integer::intValue).sum();
            int totalDeleted = deleted.values().stream().mapToInt(Integer::intValue).sum();

            addedValues.add(totalAdded);
            deletedValues.add(totalDeleted);
            netValues.add(totalAdded - totalDeleted);

            maxAbsValue = Math.max(maxAbsValue, Math.abs(totalAdded));
            maxAbsValue = Math.max(maxAbsValue, Math.abs(totalDeleted));
            maxAbsValue = Math.max(maxAbsValue, Math.abs(totalAdded - totalDeleted));
        }

        maxAbsValue = (long) Math.ceil(maxAbsValue * 1.1);

        repaint();
    }

    private int findHoveredIndex(int mouseX) {
        if (monthly.isEmpty()) return -1;
        int w = getWidth();
        int chartW = w - PAD_LEFT - PAD_RIGHT;
        int n = monthly.size();
        if (n < 2) return -1;

        double stepX = (double) chartW / (n - 1);
        int idx = (int) Math.round((mouseX - PAD_LEFT) / stepX);
        idx = Math.max(0, Math.min(n - 1, idx));

        double pointX = PAD_LEFT + idx * stepX;
        if (Math.abs(mouseX - pointX) < stepX * 0.5) {
            return idx;
        }
        return -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (hoveredIndex >= 0 && hoveredIndex < monthly.size()) {
            String date = labels.get(hoveredIndex);
            int added = addedValues.get(hoveredIndex);
            int deleted = deletedValues.get(hoveredIndex);
            int net = netValues.get(hoveredIndex);
            return String.format("%s: +%d / -%d (net %+d)", date, added, deleted, net);
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (monthly.isEmpty()) {
            paintEmpty(g);
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int chartW = w - PAD_LEFT - PAD_RIGHT;
        int chartH = h - PAD_TOP - PAD_BOTTOM;
        int midY = PAD_TOP + chartH / 2;

        g2.setFont(g2.getFont().deriveFont(10f));
        FontMetrics fm = g2.getFontMetrics();

        drawYAxis(g2, fm, chartW, chartH, midY);
        drawZeroLine(g2, chartW, midY);
        drawGridLines(g2, fm, chartW, chartH, midY);

        drawFilledArea(g2, addedValues, COLOR_ADDED, chartW, chartH, midY, true);
        drawFilledArea(g2, deletedValues, COLOR_DELETED, chartW, chartH, midY, false);
        drawLine(g2, netValues, COLOR_NET, chartW, chartH, midY, 2.0f);

        drawXAxisLabels(g2, fm, chartW, chartH);
        drawLegend(g2, fm, chartW);

        if (hoveredIndex >= 0) {
            drawHoverMarker(g2, chartW, chartH, midY);
        }

        g2.dispose();
    }

    private void drawYAxis(Graphics2D g2, FontMetrics fm, int chartW, int chartH, int midY) {
        g2.setColor(getForeground());
        g2.drawLine(PAD_LEFT, PAD_TOP, PAD_LEFT, PAD_TOP + chartH);
    }

    private void drawZeroLine(Graphics2D g2, int chartW, int midY) {
        g2.setColor(new Color(128, 128, 128, 120));
        g2.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                0, new float[]{4, 4}, 0));
        g2.drawLine(PAD_LEFT, midY, PAD_LEFT + chartW, midY);
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void drawGridLines(Graphics2D g2, FontMetrics fm, int chartW, int chartH, int midY) {
        int halfH = chartH / 2;

        for (int i = 0; i <= Y_TICKS / 2; i++) {
            if (i == 0) continue;
            long tickVal = maxAbsValue * i / (Y_TICKS / 2);

            int yPos = midY - (int) ((double) tickVal / maxAbsValue * halfH);
            int yNeg = midY + (int) ((double) tickVal / maxAbsValue * halfH);

            g2.setColor(new Color(128, 128, 128, 40));
            g2.drawLine(PAD_LEFT, yPos, PAD_LEFT + chartW, yPos);
            g2.drawLine(PAD_LEFT, yNeg, PAD_LEFT + chartW, yNeg);

            g2.setColor(getForeground());
            String labelPos = "+" + formatCount(tickVal);
            String labelNeg = "-" + formatCount(tickVal);
            g2.drawString(labelPos, PAD_LEFT - fm.stringWidth(labelPos) - 4,
                    yPos + fm.getAscent() / 2);
            g2.drawString(labelNeg, PAD_LEFT - fm.stringWidth(labelNeg) - 4,
                    yNeg + fm.getAscent() / 2);
        }

        g2.setColor(getForeground());
        String zeroLabel = "0";
        g2.drawString(zeroLabel, PAD_LEFT - fm.stringWidth(zeroLabel) - 4,
                midY + fm.getAscent() / 2);
    }

    private void drawFilledArea(Graphics2D g2, List<Integer> values, Color color,
                                int chartW, int chartH, int midY, boolean positive) {
        if (values.size() < 2) return;

        Path2D path = new Path2D.Double();
        int n = values.size();
        double stepX = (double) chartW / (n - 1);
        double halfH = chartH / 2.0;

        for (int i = 0; i < n; i++) {
            double x = PAD_LEFT + i * stepX;
            double y;
            if (positive) {
                y = midY - ((double) values.get(i) / maxAbsValue) * halfH;
                y = Math.min(y, midY);
            } else {
                y = midY + ((double) values.get(i) / maxAbsValue) * halfH;
                y = Math.max(y, midY);
            }

            if (i == 0) {
                path.moveTo(x, midY);
                path.lineTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }

        path.lineTo(PAD_LEFT + (n - 1) * stepX, midY);
        path.closePath();

        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 50));
        g2.fill(path);
    }

    private void drawLine(Graphics2D g2, List<Integer> values, Color color,
                          int chartW, int chartH, int midY, float strokeWidth) {
        if (values.size() < 2) return;

        Path2D path = new Path2D.Double();
        int n = values.size();
        double stepX = (double) chartW / (n - 1);
        double halfH = chartH / 2.0;

        for (int i = 0; i < n; i++) {
            double x = PAD_LEFT + i * stepX;
            double y = midY - ((double) values.get(i) / maxAbsValue) * halfH;

            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }

        g2.setColor(color);
        g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);
        g2.setStroke(new BasicStroke(1.0f));

        for (int i = 0; i < n; i++) {
            double x = PAD_LEFT + i * stepX;
            double y = midY - ((double) values.get(i) / maxAbsValue) * halfH;

            int dotSize = (i == hoveredIndex) ? 6 : 3;
            g2.fillOval((int) x - dotSize / 2, (int) y - dotSize / 2, dotSize, dotSize);
        }
    }

    private void drawXAxisLabels(Graphics2D g2, FontMetrics fm, int chartW, int chartH) {
        int n = labels.size();
        if (n == 0) return;

        double stepX = (double) chartW / (n - 1);
        int labelY = PAD_TOP + chartH + 6;

        int maxLabels = Math.min(n, 12);
        int step = n > maxLabels ? n / maxLabels : 1;

        for (int i = 0; i < n; i += step) {
            double x = PAD_LEFT + i * stepX;
            drawRotatedLabel(g2, labels.get(i), (int) x, labelY);
        }
    }

    private void drawRotatedLabel(Graphics2D g2, String text, int cx, int baseY) {
        FontMetrics fm = g2.getFontMetrics();
        AffineTransform old = g2.getTransform();
        g2.translate(cx, baseY);
        g2.rotate(Math.toRadians(45));
        g2.setColor(getForeground());
        g2.drawString(text, 2, fm.getAscent() / 2);
        g2.setTransform(old);
    }

    private void drawLegend(Graphics2D g2, FontMetrics fm, int chartW) {
        String[] labels = {"Added lines", "Deleted lines", "Net change"};
        Color[] colors = {COLOR_ADDED, COLOR_DELETED, COLOR_NET};

        int x = PAD_LEFT;
        int y = 8;
        int gap = 20;

        for (int i = 0; i < labels.length; i++) {
            g2.setColor(colors[i]);
            g2.fillRect(x, y - fm.getAscent() + 2, 12, 12);
            g2.setColor(getForeground());
            g2.drawRect(x, y - fm.getAscent() + 2, 12, 12);
            g2.drawString(labels[i], x + 16, y + 1);
            x += 16 + fm.stringWidth(labels[i]) + gap;
        }
    }

    private void drawHoverMarker(Graphics2D g2, int chartW, int chartH, int midY) {
        int n = monthly.size();
        double stepX = (double) chartW / (n - 1);
        double x = PAD_LEFT + hoveredIndex * stepX;

        g2.setColor(new Color(128, 128, 128, 100));
        g2.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                0, new float[]{3, 3}, 0));
        g2.drawLine((int) x, PAD_TOP, (int) x, PAD_TOP + chartH);
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void paintEmpty(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(getForeground());
        String msg = "No data";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2,
                (getHeight() + fm.getAscent()) / 2);
        g2.dispose();
    }

    private static String formatCount(long v) {
        if (v >= 1_000_000) return String.format("%.1fM", v / 1_000_000.0);
        if (v >= 1_000)     return String.format("%.0fk", v / 1_000.0);
        return String.valueOf(v);
    }
}
