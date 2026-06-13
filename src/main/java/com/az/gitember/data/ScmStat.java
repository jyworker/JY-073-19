package com.az.gitember.data;

import java.util.Collections;
import java.util.Date;
import java.util.Map;
import java.util.TreeMap;

public class ScmStat {

    private Date date;
    private Map<String, Integer> totalLines;
    private Map<String, Integer> commits;

    private Map<String, Integer> addedLines;
    private Map<String, Integer> deletedLines;

    private Map<String, FileTypeStat> fileTypeStats;

    private Map<String, DirStat> dirStats;

    private Map<String, Integer> fileChangeFrequency;

    public ScmStat() {
        totalLines = Collections.EMPTY_MAP;
        commits = Collections.EMPTY_MAP;
        addedLines = Collections.EMPTY_MAP;
        deletedLines = Collections.EMPTY_MAP;
        fileTypeStats = Collections.EMPTY_MAP;
        dirStats = Collections.EMPTY_MAP;
        fileChangeFrequency = Collections.EMPTY_MAP;
    }

    public ScmStat(Map<String, Integer> totalLines, Map<String, Integer> logMap) {
        this.totalLines = totalLines;
        this.commits = logMap;
        this.addedLines = new TreeMap<>();
        this.deletedLines = new TreeMap<>();
        this.fileTypeStats = new TreeMap<>();
        this.dirStats = new TreeMap<>();
        this.fileChangeFrequency = new TreeMap<>();
    }

    public Map<String, Integer> getLogMap() {
        return commits;
    }

    public void setLogMap(Map<String, Integer> logMap) {
        this.commits = logMap;
    }


    public Map<String, Integer> getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(Map<String, Integer> totalLines) {
        this.totalLines = totalLines;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    public Map<String, Integer> getAddedLines() {
        return addedLines;
    }

    public void setAddedLines(Map<String, Integer> addedLines) {
        this.addedLines = addedLines;
    }

    public Map<String, Integer> getDeletedLines() {
        return deletedLines;
    }

    public void setDeletedLines(Map<String, Integer> deletedLines) {
        this.deletedLines = deletedLines;
    }

    public Map<String, FileTypeStat> getFileTypeStats() {
        return fileTypeStats;
    }

    public void setFileTypeStats(Map<String, FileTypeStat> fileTypeStats) {
        this.fileTypeStats = fileTypeStats;
    }

    public Map<String, DirStat> getDirStats() {
        return dirStats;
    }

    public void setDirStats(Map<String, DirStat> dirStats) {
        this.dirStats = dirStats;
    }

    public Map<String, Integer> getFileChangeFrequency() {
        return fileChangeFrequency;
    }

    public void setFileChangeFrequency(Map<String, Integer> fileChangeFrequency) {
        this.fileChangeFrequency = fileChangeFrequency;
    }

    public static class FileTypeStat {
        private int files;
        private int totalLines;
        private int addedLines;
        private int deletedLines;
        private int changes;

        public FileTypeStat() {
        }

        public int getFiles() {
            return files;
        }

        public void setFiles(int files) {
            this.files = files;
        }

        public void addFiles(int delta) {
            this.files += delta;
        }

        public int getTotalLines() {
            return totalLines;
        }

        public void setTotalLines(int totalLines) {
            this.totalLines = totalLines;
        }

        public void addTotalLines(int delta) {
            this.totalLines += delta;
        }

        public int getAddedLines() {
            return addedLines;
        }

        public void setAddedLines(int addedLines) {
            this.addedLines = addedLines;
        }

        public void addAddedLines(int delta) {
            this.addedLines += delta;
        }

        public int getDeletedLines() {
            return deletedLines;
        }

        public void setDeletedLines(int deletedLines) {
            this.deletedLines = deletedLines;
        }

        public void addDeletedLines(int delta) {
            this.deletedLines += delta;
        }

        public int getChanges() {
            return changes;
        }

        public void setChanges(int changes) {
            this.changes = changes;
        }

        public void incrementChanges() {
            this.changes++;
        }
    }

    public static class DirStat {
        private int files;
        private int totalLines;
        private int addedLines;
        private int deletedLines;
        private int changes;

        public DirStat() {
        }

        public int getFiles() {
            return files;
        }

        public void setFiles(int files) {
            this.files = files;
        }

        public void addFiles(int delta) {
            this.files += delta;
        }

        public int getTotalLines() {
            return totalLines;
        }

        public void setTotalLines(int totalLines) {
            this.totalLines = totalLines;
        }

        public void addTotalLines(int delta) {
            this.totalLines += delta;
        }

        public int getAddedLines() {
            return addedLines;
        }

        public void setAddedLines(int addedLines) {
            this.addedLines = addedLines;
        }

        public void addAddedLines(int delta) {
            this.addedLines += delta;
        }

        public int getDeletedLines() {
            return deletedLines;
        }

        public void setDeletedLines(int deletedLines) {
            this.deletedLines = deletedLines;
        }

        public void addDeletedLines(int delta) {
            this.deletedLines += delta;
        }

        public int getChanges() {
            return changes;
        }

        public void setChanges(int changes) {
            this.changes = changes;
        }

        public void incrementChanges() {
            this.changes++;
        }
    }
}
