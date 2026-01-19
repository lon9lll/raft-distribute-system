package com.github.raftimpl.raft.storage;

import com.github.raftimpl.raft.proto.RaftProto;
import com.github.raftimpl.raft.util.RaftFileUtils;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class SnapshotPrac {
    public class SnapshotDataFile {
        private String fileName;
        private RandomAccessFile randomAccessFile;
    }
    private static final Logger LOG = LoggerFactory.getLogger(SnapshotPrac.class);
    private RaftProto.SnapshotMetaData metaData;
    private String snapshotDir;
    private AtomicBoolean isTakingSnapshot = new AtomicBoolean(false);
    private AtomicBoolean isInstallingSnapshot = new AtomicBoolean(false);
    private Lock lock = new ReentrantLock();

    public SnapshotPrac (String raftDataDir) {
        this.snapshotDir = raftDataDir + File.separator + "snapshot";
        String snapshotDataDir = snapshotDir + File.separator + "data";
        File file = new File(snapshotDataDir);
        if (!file.exists()) {
            file.mkdirs();
        }
    }

    private void reload() {
        metaData = this.readMetaData();
        if (metaData == null) {
            metaData = RaftProto.SnapshotMetaData.newBuilder().build();
        }
    }

    public RaftProto.SnapshotMetaData readMetaData() {
        String filename = snapshotDir + File.separator + "metadata";
        File file = new File(filename);
        try(RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r")) {
            RaftProto.SnapshotMetaData metaData = RaftFileUtils.readProtoFromFile(randomAccessFile,
                    RaftProto.SnapshotMetaData.class);
            return metaData;
        } catch (IOException ex) {
            LOG.warn("meta file does not exist, name{}", filename);
            return null;
        }
    }

    public TreeMap<String, SnapshotDataFile> openSnapshotDataFiles() {
        TreeMap<String, SnapshotDataFile> snapshotDataFileMap = new TreeMap<>();
        String filename = snapshotDir + File.separator + "data";
        try {
            Path snapshotDataPath = FileSystems.getDefault().getPath(filename);
            snapshotDataPath = snapshotDataPath.toRealPath();
            filename = snapshotDataPath.toString();
            List<String> filenames = RaftFileUtils.getSortedFilesInDirectory(filename, filename);
            for (String fileName : filenames) {
                RandomAccessFile randomAccessFile = RaftFileUtils.openFile(filename, fileName, "r");
                SnapshotDataFile snapshotDataFile = new SnapshotDataFile();
                snapshotDataFile.fileName = fileName;
                snapshotDataFile.randomAccessFile = randomAccessFile;
                snapshotDataFileMap.put(snapshotDataFile.fileName, snapshotDataFile);
            }
        } catch (IOException ex) {
            LOG.warn("failed to open snapshot data files", ex);
            throw new RuntimeException("failed to open snapshot data files", ex);
        }
        return snapshotDataFileMap;
    }

    public void closeSnapshotDataFiles(TreeMap<String, SnapshotDataFile> snapshotDataFileMap) {
        for (Map.Entry<String, SnapshotDataFile> entry : snapshotDataFileMap.entrySet()) {
            try {
                entry.getValue().randomAccessFile.close();
            } catch (IOException ex) {
                LOG.warn("failed to close snapshot data file {}", entry.getKey(), ex);
            }
        }
    }

    public void updateMetaData(String dir,
                               Long lastIncludedIndex,
                               Long lastIncludedTerm,
                               RaftProto.Configuration configuration) {
        RaftProto.SnapshotMetaData metaData = RaftProto.SnapshotMetaData.newBuilder().setLastIncludedIndex(lastIncludedIndex).
                setLastIncludedTerm(lastIncludedTerm).
                setLastIncludedTerm(lastIncludedTerm).
                setConfiguration(configuration).build();
        String snapshotMetaFile = dir + File.separator + "metadata";
        RandomAccessFile randomAccessFile = null;
        try {
            File dirFile = new File(dir);
            if (!dirFile.exists()) {
                dirFile.mkdirs();
            }
            File file = new File(snapshotMetaFile);
            if (file.exists()) {
                FileUtils.forceDelete(file);
            }
            file.delete();
            randomAccessFile = new RandomAccessFile(file, "rw");
            RaftFileUtils.writeProtoToFile(randomAccessFile, metaData);
        } catch (IOException ex) {
            LOG.warn("failed to open snapshot data file {}", snapshotMetaFile, ex);
        } finally {
            RaftFileUtils.closeFile(randomAccessFile);
        }
    }

    public RaftProto.SnapshotMetaData getMetaData() {
        return metaData;
    }

    public String getSnapshotDir() {
        return snapshotDir;
    }

    public AtomicBoolean getIsInstallSnapshot() {
        return isInstallingSnapshot;
    }

    public AtomicBoolean getIsTakeSnapshot() {
        return isTakingSnapshot;
    }

    public Lock getLock() {
        return lock;
    }





























}
