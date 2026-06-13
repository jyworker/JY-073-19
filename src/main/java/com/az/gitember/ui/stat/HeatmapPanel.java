package com.az.gitember.ui.stat;

import com.az.gitember.data.ScmStat;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class HeatmapPanel extends JPanel {

    private static final int PAD_LEFT   = 16;
    private static final int PAD_RIGHT  = 16;
    private static final int PAD_TOP    = 36;
    private static final int PAD_BOTTOM = 32;
    private static final int CELL_GAP   = 2;

    public enum HeatmapMode {
        FILES, DIRECTORIES
    }

    private HeatmapMode mode = HeatmapMode.DIRECTORIES;

    private List<HeatmapCell> cells = Collections.emptyList();
    private int maxValue = 1;

    private int hoveredIndex = -1;
    private int rows = 0;
    private int cols = 0;
    private int cellW = 0;
    private int cellH = 0;

    public HeatmapPanel() {
        setPreferredSize(new Dimension(800, 300));
        setToolTipText("");
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int hit = findHoveredCell(e.getX(), e.getY());
                if (hit != hoveredIndex) { hoveredIndex = hit; repaint(); }
            }
        });
    }

    public void setMode(HeatmapMode mode) {
        this.mode = mode;
    }

    public HeatmapMode getMode() {
        return mode;
    }

    public void setData(ScmStat stat) {
        if (stat == null) {
            cells = Collections.emptyList();
            maxValue = 1;
            repaint();
            return;
        }

        List<HeatmapCell> cellList = new ArrayList<>();

        if (mode == HeatmapMode.FILES) {
            Map<String, Integer> freq = stat.getFileChangeFrequency();
            for (Map.Entry<String, Integer> e : freq.entrySet()) {
                cellList.add(new HeatmapCell(e.getKey(), e.getValue()));
            }
        } else {
            Map<String, ScmStat.DirStat> dirs = stat.getDirStats();
            for (Map.Entry<String, ScmStat.DirStat> e : dirs.entrySet()) {
                cellList.add(new HeatmapCell(e.getKey(), e.getValue().getChanges()));
            }
        }

        cellList.sort((a, b) -> Integer.compare(b.value, a.value));

        if (cellList.isEmpty()) {
            cells = Collections.emptyList();
            maxValue = 1;
        } else {
            cells = cellList;
            maxValue = cellList.get(0).value;
            if (maxValue == 0) maxValue = 1;
        }

        computeLayout();
        repaint();
    }

    private void computeLayout() {
        if (cells.isEmpty()) {
            rows = 0;
            cols = 0;
            cellW = 0;
            cellH = 0;
            return;
        }

        int w = getWidth() - PAD_LEFT - PAD_RIGHT;
        int h = getHeight() - PAD_TOP - PAD_BOTTOM;
        int n = cells.size();

        double sqrt = Math.sqrt(n);
        cols = Math.max(1, (int) Math.ceil(sqrt * (w / (double) h)));
        rows = (n + cols - 1) / cols;

        cellW = Math.max(8, (w - (cols - 1) * CELL_GAP) / cols);
        cellH = Math.max(8, (h - (rows - 1) * CELL_GAP) / rows);
    }

    @Override
    public void doLayout() {
        super.doLayout();
        computeLayout();
    }

    private int findHoveredCell(int mx, int my) {
        if (cells.isEmpty() || cellW <= 0 || cellH <= 0) return -1;

        int x0 = PAD_LEFT;
        int y0 = PAD_TOP;

        if (mx < x0 || mx > x0 + cols * (cellW + CELL_GAP) - CELL_GAP) return -1;
        if (my < y0 || my > y0 + rows * (cellH + CELL_GAP) - CELL_GAP) return -1;

        int col = (mx - x0) / (cellW + CELL_GAP);
        int row = (my - y0) / (cellH + CELL_GAP);

        int idx = row * cols + col;
        if (idx >= 0 && idx < cells.size()) {
            int cellX = x0 + col * (cellW + CELL_GAP);
            int cellY = y0 + row * (cellH + CELL_GAP);
            if (mx >= cellX && mx < cellX + cellW && my >= cellY && my < cellY + cellH) {
                return idx;
            }
        }
        return -1;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (hoveredIndex >= 0 && hoveredIndex < cells.size()) {
            HeatmapCell cell = cells.get(hoveredIndex);
            String type = (mode == HeatmapMode.FILES) ? "File" : "Directory";
            return String.format("%s: %s\nChanges: %d", type, cell.label, cell.value);
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (cells.isEmpty()) {
            paintEmpty(g);
            return;
        }

        computeLayout();

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int x0 = PAD_LEFT;
        int y0 = PAD_TOP;

        for (int i = 0; i < cells.size(); i++) {
            int row = i / cols;
            int col = i % cols;
            int x = x0 + col * (cellW + CELL_GAP);
            int y = y0 + row * (cellH + CELL_GAP);

            HeatmapCell cell = cells.get(i);
            Color color = getHeatColor(cell.value);

            if (i == hoveredIndex) {
                g2.setColor(color.brighter());
                g2.fillRect(x - 1, y - 1, cellW + 2, cellH + 2);
                g2.setColor(getForeground());
                g2.drawRect(x - 1, y - 1, cellW + 2, cellH + 2);
            }

            g2.setColor(color);
            g2.fillRect(x, y, cellW, cellH);
        }

        drawTitle(g2);
        drawLegend(g2);

        g2.dispose();
    }

    private Color getHeatColor(int value) {
        float ratio = (float) value / maxValue;
        ratio = Math.min(1.0f, Math.max(0.0f, ratio));

        int r = (int) (220 - ratio * 170);
        int g = (int) (235 - ratio * 100);
        int b = (int) (245 - ratio * 180);

        return new Color(
                Math.max(30, Math.min(255, r)),
                Math.max(80, Math.min(255, g)),
                Math.max(180, Math.min(255, b))
        );
    }

    private void drawTitle(Graphics2D g2) {
        String title = (mode == HeatmapMode.FILES)
                ? "File Change Frequency"
                : "Directory Change Frequency";
        g2.setColor(getForeground());
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 12f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, PAD_LEFT, PAD_TOP - 12);
    }

    private void drawLegend(Graphics2D g2) {
        int w = getWidth();
        int legendW = 160;
        int legendH = 12;
        int x = w - PAD_RIGHT - legendW;
        int y = getHeight() - PAD_BOTTOM / 2 - legendH / 2;

        int steps = 10;
        int stepW = legendW / steps;

        for (int i = 0; i < steps; i++) {
            int val = maxValue * i / (steps - 1);
            Color c = getHeatColor(val);
            g2.setColor(c);
            g2.fillRect(x + i * stepW, y, stepW + 1, legendH);
        }

        g2.setColor(getForeground());
        g2.setFont(g2.getFont().deriveFont(10f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("0", x, y - 2);
        String maxLabel = String.valueOf(maxValue);
        g2.drawString(maxLabel, x + legendW - fm.stringWidth(maxLabel), y - 2);

        g2.drawRect(x, y, legendW - 1, legendH - 1);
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

    private static class HeatmapCell {
        String label;
        int value;

        HeatmapCell(String label, int value) {
            this.label = label;
            this.value = value;
        }
    }
}
