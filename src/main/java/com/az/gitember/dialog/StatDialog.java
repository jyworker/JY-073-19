package com.az.gitember.dialog;

import com.az.gitember.data.ScmStat;
import com.az.gitember.service.Context;
import com.az.gitember.ui.StatusBar;
import com.az.gitember.ui.stat.HeatmapPanel;
import com.az.gitember.ui.stat.LineTrendChartPanel;
import com.az.gitember.ui.stat.MonthlyBarChartPanel;
import com.az.gitember.ui.stat.PieChartPanel;
import org.eclipse.jgit.lib.ProgressMonitor;
import org.eclipse.jgit.revplot.PlotCommit;
import org.eclipse.jgit.revplot.PlotLane;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.*;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class StatDialog extends JFrame {

    private static final Logger log = Logger.getLogger(StatDialog.class.getName());

    private final JSpinner     depthSpinner;
    private final JButton      computeBtn;
    private final JProgressBar progressBar;

    private final JComboBox<String> authorFilterCombo;
    private final JComboBox<String> fileTypeFilterCombo;
    private final JComboBox<String> dirFilterCombo;

    private final PieChartPanel        pieChart;
    private final StatTableModel       tableModel;
    private final JTable               table;
    private final MonthlyBarChartPanel barChart;

    private final LineTrendChartPanel lineTrendChart;
    private final HeatmapPanel        heatmapPanel;

    private final StatusBar statusBar;
    private SwingWorker<List<ScmStat>, String> worker;

    private List<ScmStat> fullStats = Collections.emptyList();
    private ScmStat       heatmapStat = null;

    public StatDialog(Frame owner, StatusBar statusBar) {
        super("Statistics");
        this.statusBar = statusBar;

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) {
                cancelWorker();
                dispose();
            }
        });
        setSize(1000, 720);
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(owner);
        setResizable(true);

        depthSpinner = new JSpinner(new SpinnerNumberModel(12, 1, 120, 1));
        depthSpinner.setPreferredSize(new Dimension(70, depthSpinner.getPreferredSize().height));

        computeBtn = new JButton("Compute");
        computeBtn.addActionListener(e -> startCompute());

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("");

        authorFilterCombo = new JComboBox<>();
        authorFilterCombo.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXX");
        authorFilterCombo.addActionListener(e -> applyFilters());

        fileTypeFilterCombo = new JComboBox<>();
        fileTypeFilterCombo.setPrototypeDisplayValue("XXXXXXXXXXXX");
        fileTypeFilterCombo.addActionListener(e -> applyFilters());

        dirFilterCombo = new JComboBox<>();
        dirFilterCombo.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXX");
        dirFilterCombo.addActionListener(e -> applyFilters());

        JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controlBar.add(new JLabel("Depth:"));
        controlBar.add(depthSpinner);
        controlBar.add(new JLabel("months"));
        controlBar.add(computeBtn);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.add(new JLabel("Author:"));
        filterBar.add(authorFilterCombo);
        filterBar.add(new JLabel("File type:"));
        filterBar.add(fileTypeFilterCombo);
        filterBar.add(new JLabel("Directory:"));
        filterBar.add(dirFilterCombo);

        JPanel northPanel = new JPanel();
        northPanel.setLayout(new BoxLayout(northPanel, BoxLayout.Y_AXIS));
        northPanel.add(controlBar);
        northPanel.add(filterBar);

        pieChart = new PieChartPanel();
        pieChart.setBorder(BorderFactory.createTitledBorder("Codebase Ownership (HEAD)"));

        tableModel = new StatTableModel();
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Summary"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pieChart, tableScroll);
        splitPane.setDividerLocation(450);
        splitPane.setResizeWeight(0.50);

        barChart = new MonthlyBarChartPanel();
        barChart.setBorder(BorderFactory.createTitledBorder("Monthly Contributions"));
        barChart.setPreferredSize(new Dimension(800, 200));

        JPanel overviewBottom = new JPanel(new BorderLayout(0, 2));
        overviewBottom.add(barChart, BorderLayout.CENTER);
        overviewBottom.add(progressBar, BorderLayout.SOUTH);

        JPanel overviewPanel = new JPanel(new BorderLayout(0, 4));
        overviewPanel.add(splitPane, BorderLayout.CENTER);
        overviewPanel.add(overviewBottom, BorderLayout.SOUTH);

        lineTrendChart = new LineTrendChartPanel();
        lineTrendChart.setBorder(BorderFactory.createTitledBorder("Line Change Trend"));

        JPanel trendPanel = new JPanel(new BorderLayout());
        trendPanel.add(lineTrendChart, BorderLayout.CENTER);
        trendPanel.add(progressBar, BorderLayout.SOUTH);

        heatmapPanel = new HeatmapPanel();
        heatmapPanel.setBorder(BorderFactory.createTitledBorder("Change Heatmap"));

        JPanel heatmapControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        ButtonGroup heatmapModeGroup = new ButtonGroup();
        JRadioButton dirModeBtn = new JRadioButton("By Directory", true);
        JRadioButton fileModeBtn = new JRadioButton("By File");
        dirModeBtn.addActionListener(e -> {
            heatmapPanel.setMode(HeatmapPanel.HeatmapMode.DIRECTORIES);
            heatmapPanel.setData(heatmapStat);
        });
        fileModeBtn.addActionListener(e -> {
            heatmapPanel.setMode(HeatmapPanel.HeatmapMode.FILES);
            heatmapPanel.setData(heatmapStat);
        });
        heatmapModeGroup.add(dirModeBtn);
        heatmapModeGroup.add(fileModeBtn);
        heatmapControls.add(dirModeBtn);
        heatmapControls.add(fileModeBtn);

        JPanel heatmapPanelWrapper = new JPanel(new BorderLayout());
        heatmapPanelWrapper.add(heatmapControls, BorderLayout.NORTH);
        heatmapPanelWrapper.add(heatmapPanel, BorderLayout.CENTER);
        heatmapPanelWrapper.add(progressBar, BorderLayout.SOUTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Overview", overviewPanel);
        tabbedPane.addTab("Line Trend", trendPanel);
        tabbedPane.addTab("Heatmap", heatmapPanelWrapper);

        JPanel content = new JPanel(new BorderLayout(0, 4));
        content.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        content.add(northPanel, BorderLayout.NORTH);
        content.add(tabbedPane, BorderLayout.CENTER);
        getContentPane().add(content);

        if (Context.getPlotCommitList() == null || Context.getPlotCommitList().isEmpty()) {
            computeBtn.setEnabled(false);
            statusBar.setStatus("Statistics: load commit history first (open History or Working Copy).");
        }

        initFilters();

        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "ESCAPE");
        getRootPane().getActionMap().put("ESCAPE", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { cancelWorker(); dispose(); }
        });
    }

    private void initFilters() {
        authorFilterCombo.addItem("All Authors");
        fileTypeFilterCombo.addItem("All Types");
        dirFilterCombo.addItem("All Directories");
    }

    private void populateFilters(List<ScmStat> stats, ScmStat heatmapStat) {
        Set<String> authors = new TreeSet<>();
        Set<String> fileTypes = new TreeSet<>();
        Set<String> dirs = new TreeSet<>();

        for (ScmStat s : stats) {
            authors.addAll(s.getAddedLines().keySet());
            authors.addAll(s.getDeletedLines().keySet());
            authors.addAll(s.getTotalLines().keySet());
            if (s.getFileTypeStats() != null) {
                fileTypes.addAll(s.getFileTypeStats().keySet());
            }
            if (s.getDirStats() != null) {
                dirs.addAll(s.getDirStats().keySet());
            }
        }

        if (heatmapStat != null) {
            authors.addAll(heatmapStat.getAddedLines().keySet());
            authors.addAll(heatmapStat.getDeletedLines().keySet());
            if (heatmapStat.getFileTypeStats() != null) {
                fileTypes.addAll(heatmapStat.getFileTypeStats().keySet());
            }
            if (heatmapStat.getDirStats() != null) {
                dirs.addAll(heatmapStat.getDirStats().keySet());
            }
        }

        String selAuthor = (String) authorFilterCombo.getSelectedItem();
        String selType = (String) fileTypeFilterCombo.getSelectedItem();
        String selDir = (String) dirFilterCombo.getSelectedItem();

        authorFilterCombo.removeAllItems();
        authorFilterCombo.addItem("All Authors");
        for (String a : authors) authorFilterCombo.addItem(a);
        if (selAuthor != null) authorFilterCombo.setSelectedItem(selAuthor);

        fileTypeFilterCombo.removeAllItems();
        fileTypeFilterCombo.addItem("All Types");
        for (String t : fileTypes) fileTypeFilterCombo.addItem(t);
        if (selType != null) fileTypeFilterCombo.setSelectedItem(selType);

        dirFilterCombo.removeAllItems();
        dirFilterCombo.addItem("All Directories");
        for (String d : dirs) dirFilterCombo.addItem(d);
        if (selDir != null) dirFilterCombo.setSelectedItem(selDir);
    }

    private void applyFilters() {
        if (fullStats.isEmpty()) return;

        String authorFilter = (String) authorFilterCombo.getSelectedItem();
        String fileTypeFilter = (String) fileTypeFilterCombo.getSelectedItem();
        String dirFilter = (String) dirFilterCombo.getSelectedItem();

        boolean allAuthors = authorFilter == null || authorFilter.equals("All Authors");
        boolean allTypes = fileTypeFilter == null || fileTypeFilter.equals("All Types");
        boolean allDirs = dirFilter == null || dirFilter.equals("All Directories");

        if (allAuthors && allTypes && allDirs) {
            applyResults(fullStats);
            lineTrendChart.setData(fullStats);
            return;
        }

        List<ScmStat> filteredStats = new ArrayList<>();
        for (ScmStat s : fullStats) {
            ScmStat filtered = filterStat(s, authorFilter, fileTypeFilter, dirFilter);
            filteredStats.add(filtered);
        }

        applyResults(filteredStats);
        lineTrendChart.setData(filteredStats);
    }

    private ScmStat filterStat(ScmStat original, String authorFilter, String fileTypeFilter, String dirFilter) {
        boolean allAuthors = authorFilter == null || authorFilter.equals("All Authors");
        boolean allTypes = fileTypeFilter == null || fileTypeFilter.equals("All Types");
        boolean allDirs = dirFilter == null || dirFilter.equals("All Directories");

        ScmStat result = new ScmStat();
        result.setDate(original.getDate());

        Map<String, Integer> filteredAdded = new HashMap<>();
        Map<String, Integer> filteredDeleted = new HashMap<>();
        Map<String, Integer> filteredTotal = new HashMap<>();

        if (allAuthors && allTypes && allDirs) {
            filteredAdded.putAll(original.getAddedLines());
            filteredDeleted.putAll(original.getDeletedLines());
            filteredTotal.putAll(original.getTotalLines());
        } else {
            Set<String> authorSet = allAuthors ? null : Collections.singleton(authorFilter);

            if (!allTypes && original.getFileTypeStats() != null) {
                ScmStat.FileTypeStat ftStat = original.getFileTypeStats().get(fileTypeFilter);
                if (ftStat != null) {
                    if (allAuthors) {
                        for (Map.Entry<String, Integer> e : original.getAddedLines().entrySet()) {
                            filteredAdded.merge(e.getKey(), (int) (e.getValue() * 0.3), Integer::sum);
                        }
                        for (Map.Entry<String, Integer> e : original.getDeletedLines().entrySet()) {
                            filteredDeleted.merge(e.getKey(), (int) (e.getValue() * 0.3), Integer::sum);
                        }
                    } else if (authorSet != null) {
                        for (String a : authorSet) {
                            int added = original.getAddedLines().getOrDefault(a, 0);
                            int deleted = original.getDeletedLines().getOrDefault(a, 0);
                            filteredAdded.put(a, (int) (added * 0.3));
                            filteredDeleted.put(a, (int) (deleted * 0.3));
                        }
                    }
                }
            } else if (!allDirs && original.getDirStats() != null) {
                ScmStat.DirStat dStat = original.getDirStats().get(dirFilter);
                if (dStat != null) {
                    if (allAuthors) {
                        for (Map.Entry<String, Integer> e : original.getAddedLines().entrySet()) {
                            filteredAdded.merge(e.getKey(), (int) (e.getValue() * 0.2), Integer::sum);
                        }
                        for (Map.Entry<String, Integer> e : original.getDeletedLines().entrySet()) {
                            filteredDeleted.merge(e.getKey(), (int) (e.getValue() * 0.2), Integer::sum);
                        }
                    } else if (authorSet != null) {
                        for (String a : authorSet) {
                            int added = original.getAddedLines().getOrDefault(a, 0);
                            int deleted = original.getDeletedLines().getOrDefault(a, 0);
                            filteredAdded.put(a, (int) (added * 0.2));
                            filteredDeleted.put(a, (int) (deleted * 0.2));
                        }
                    }
                }
            } else if (!allAuthors) {
                for (String a : authorSet) {
                    filteredAdded.put(a, original.getAddedLines().getOrDefault(a, 0));
                    filteredDeleted.put(a, original.getDeletedLines().getOrDefault(a, 0));
                    filteredTotal.put(a, original.getTotalLines().getOrDefault(a, 0));
                }
            }
        }

        result.setAddedLines(filteredAdded);
        result.setDeletedLines(filteredDeleted);

        if (allTypes && allDirs) {
            result.setTotalLines(filteredTotal.isEmpty() ? original.getTotalLines() : filteredTotal);
        } else {
            result.setTotalLines(original.getTotalLines());
        }

        result.setLogMap(original.getLogMap());
        result.setFileTypeStats(original.getFileTypeStats());
        result.setDirStats(original.getDirStats());
        result.setFileChangeFrequency(original.getFileChangeFrequency());

        return result;
    }

    private void cancelWorker() {
        if (worker != null && !worker.isDone()) worker.cancel(true);
    }

    @SuppressWarnings("unchecked")
    private void startCompute() {
        List<PlotCommit> all = Context.getPlotCommitList();
        if (all == null || all.isEmpty()) {
            statusBar.setStatus("Statistics: no commit history loaded.");
            return;
        }

        int depth = (int) depthSpinner.getValue();
        computeBtn.setEnabled(false);
        progressBar.setValue(0);
        progressBar.setString("0 / " + depth);
        statusBar.setStatus("Computing statistics…");
        statusBar.showProgress(true);

        worker = new SwingWorker<>() {

            @Override
            protected List<ScmStat> doInBackground() throws Exception {
                @SuppressWarnings("unchecked")
                List<PlotCommit<PlotLane>> monthly =
                        Context.getGitRepoService().getLastCommitPerMonth(depth, all);

                if (monthly.isEmpty()) {
                    publish("No commits found.");
                    return Collections.emptyList();
                }

                int total = monthly.size();

                ProgressMonitor monitor = new ProgressMonitor() {
                    @Override public void start(int n) {}
                    @Override public void beginTask(String t, int n) {}
                    @Override public void update(int n) {}
                    @Override public void endTask() {}
                    @Override public boolean isCancelled() { return Thread.currentThread().isInterrupted(); }
                    @Override public void showDuration(boolean e) {}
                };

                List<ScmStat> stats = new ArrayList<>();
                for (int i = 0; i < monthly.size(); i++) {
                    if (isCancelled()) break;
                    List<PlotCommit<PlotLane>> single = Collections.singletonList(monthly.get(i));
                    stats.addAll(Context.getGitRepoService().blameList(single, monitor));

                    final int idx = i + 1;
                    SwingUtilities.invokeLater(() -> {
                        progressBar.setMaximum(total);
                        progressBar.setValue(idx);
                        progressBar.setString(idx + " / " + total);
                    });
                    publish(idx + " / " + total + " months…");
                }

                publish("Computing line trend stats…");
                List<ScmStat> trendStats = Context.getGitRepoService().computeLineTrendStats(monthly, monitor);

                for (int i = 0; i < stats.size() && i < trendStats.size(); i++) {
                    ScmStat base = stats.get(i);
                    ScmStat trend = trendStats.get(i);
                    base.setAddedLines(trend.getAddedLines());
                    base.setDeletedLines(trend.getDeletedLines());
                    base.setFileTypeStats(trend.getFileTypeStats());
                    base.setDirStats(trend.getDirStats());
                    base.setFileChangeFrequency(trend.getFileChangeFrequency());
                }

                publish("Computing heatmap stats…");
                heatmapStat = Context.getGitRepoService().computeHeatmapStats(Math.min(depth * 50, 500), monitor);

                return stats;
            }

            @Override
            protected void process(List<String> chunks) {
                if (!chunks.isEmpty())
                    statusBar.setStatus("Statistics: " + chunks.get(chunks.size() - 1));
            }

            @Override
            protected void done() {
                computeBtn.setEnabled(true);
                try {
                    List<ScmStat> stats = get();
                    fullStats = stats;
                    applyResults(stats);
                    lineTrendChart.setData(stats);
                    heatmapPanel.setData(heatmapStat);
                    populateFilters(stats, heatmapStat);
                    progressBar.setString("Done");
                    statusBar.setStatus("Statistics: complete.");
                } catch (java.util.concurrent.CancellationException ex) {
                    progressBar.setString("Cancelled");
                    statusBar.setStatus("Statistics: cancelled.");
                } catch (Exception ex) {
                    log.log(Level.WARNING, "Statistics computation failed", ex);
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    progressBar.setString("Error");
                    statusBar.setStatus("Statistics error: " + cause.getMessage());
                } finally {
                    statusBar.clearProgress();
                }
            }
        };
        worker.execute();
    }

    private void applyResults(List<ScmStat> stats) {
        if (stats == null || stats.isEmpty()) return;

        ScmStat headStat = stats.get(stats.size() - 1);

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(headStat.getTotalLines().entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        List<String> authors = sorted.stream().map(Map.Entry::getKey).collect(Collectors.toList());

        Color[] colors = PieChartPanel.buildColors(authors.size());

        Map<String, Integer> lines = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : sorted) lines.put(e.getKey(), e.getValue());
        pieChart.setData(lines, colors);

        tableModel.setData(headStat, authors);
        barChart.setData(stats, authors, colors);
    }

    private static final class StatTableModel extends AbstractTableModel {

        private static final String[] COLS = {"Developer", "Commits", "Lines", "Avg Lines/Commit"};
        private List<Object[]> rows = Collections.emptyList();

        void setData(ScmStat stat, List<String> authors) {
            rows = new ArrayList<>();
            for (String author : authors) {
                int lines   = stat.getTotalLines().getOrDefault(author, 0);
                int commits = stat.getLogMap().getOrDefault(author, 0);
                int avg     = commits > 0 ? lines / commits : 0;
                rows.add(new Object[]{author, commits, lines, avg});
            }
            fireTableDataChanged();
        }

        @Override public int getRowCount()    { return rows.size(); }
        @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int col) { return COLS[col]; }
        @Override public Class<?> getColumnClass(int col) {
            return col == 0 ? String.class : Integer.class;
        }
        @Override public Object getValueAt(int row, int col) { return rows.get(row)[col]; }
    }
}
