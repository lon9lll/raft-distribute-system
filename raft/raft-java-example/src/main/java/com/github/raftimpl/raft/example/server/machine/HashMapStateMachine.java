package com.github.raftimpl.raft.example.server.machine;

import com.github.raftimpl.raft.RaftNode;
import com.github.raftimpl.raft.StateMachine;
import org.apache.commons.io.FileUtils;
import org.rocksdb.Options;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import btree4j.BTreeException;
import com.github.raftimpl.raft.example.server.service.ExampleProto;
import com.github.raftimpl.raft.proto.RaftProto;
import com.github.raftimpl.raft.storage.SegmentedLog;

import java.io.File;

public class HashMapStateMachine implements StateMachine {
    private static final Logger LOG = LoggerFactory.getLogger(HashMapStateMachine.class);
    private Map<byte[], byte[]> hashMap;
    private String raftDataDir;

    public HashMapStateMachine(String raftDataDir) {
        this.raftDataDir = raftDataDir;
    }

    @Override
    public void writeSnapshot(String snapshotDir, String tmpSnapshotDataDir, RaftNode raftNode, long localLastAppliedIndex) {
        try {
            File snapshotData = new File(snapshotDir + File.separator + "data");
            File tmpSnapshotData = new File(tmpSnapshotDataDir);
            FileUtils.copyDirectory(snapshotData, tmpSnapshotData);

            Options options = new Options();
            hashMap = new HashMap<>();

            SegmentedLog raftLog = raftNode.getRaftLog();
            for (long index = raftNode.getSnapshot().getMetaData().getLastIncludedIndex() + 1;
            index <= localLastAppliedIndex; index++) {
                RaftProto.LogEntry logEntry = raftLog.getEntry(index);
                if (logEntry.getType() == RaftProto.EntryType.ENTRY_TYPE_DATA) {
                    ExampleProto.SetRequest request = ExampleProto.SetRequest.parseFrom(logEntry.getData().toByteArray());
                    hashMap.put(request.getKey().getBytes(), request.getValue().getBytes());
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void readSnapshot(String snapshotDir) {
        try {
            File dataFile = new File(raftDataDir + File.separator + "hashmap_data");
            FileUtils.deleteDirectory(dataFile);
            FileUtils.copyDirectory(new File(snapshotDir), dataFile);
            hashMap = new HashMap<>();
            for (File file : dataFile.listFiles()) {
                String key = file.getName().split("\\.")[0];
                String value = FileUtils.readFileToString(file, "UTF-8");
                hashMap.put(key.getBytes(), value.getBytes());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void apply(byte[] dataBytes) {
        try {
            if (hashMap == null) {
                return;
            }
            ExampleProto.SetRequest request = ExampleProto.SetRequest.parseFrom(dataBytes);
            hashMap.put(request.getKey().getBytes(), request.getValue().getBytes());
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    @Override
    public byte[] get(byte[] dataBytes) {
        if (hashMap == null) {
            return null;
        }
        return hashMap.get(dataBytes);
    }
}
