//package com.github.raftimpl.raft.example.server.machine;
//
//import btree4j.BTree;
//import btree4j.BTreeException;
//import com.github.raftimpl.raft.RaftNode;
//import com.github.raftimpl.raft.StateMachine;
//import com.github.raftimpl.raft.example.server.service.ExampleProto;
//import com.github.raftimpl.raft.proto.RaftProto;
//import com.github.raftimpl.raft.storage.SegmentedLog;
//import org.apache.commons.io.FileUtils;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//
//import java.io.File;
//import java.io.IOException;
//
//public class BplusTreeStateMachine implements StateMachine {
//    private static final Logger LOG = LoggerFactory.getLogger(BplusTreeStateMachine.class);
//    private BTree<byte[], byte[]> bTree;
//    private String raftDataDir;
//
//    public BplusTreeStateMachine(String raftDataDir) {
//        this.raftDataDir = raftDataDir;
//    }
//
//    @Override
//    public void writeSnapshot(String snapshotDir, String tmpSnapshotDataDir, RaftNode raftNode, long localLastAppliedIndex) {
//        try {
//            File snapshotData = new File(snapshotDir + File.separator + "data");
//            File tempSnapshotData = new File(tmpSnapshotDataDir);
//            FileUtils.copyFile(snapshotData, tempSnapshotData);
//
//            bTree = new BTree<>(4);
//            SegmentedLog raftLog = raftNode.getRaftLog();
//            for (long index = raftNode.getSnapshot().getMetaData().getLastIncludedIndex() + 1;
//            index <= localLastAppliedIndex; index++) {
//                RaftProto.LogEntry logEntry = raftLog.getEntry(index);
//                if (logEntry.getType() == RaftProto.EntryType.ENTRY_TYPE_DATA) {
//                    ExampleProto.SetRequest request = ExampleProto.SetRequest.parseFrom(logEntry.getData().toByteArray());
//                    bTree.put(request.getKey().getBytes(), request.getValue().getBytes());
//                }
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//    }
//
//    @Override
//    public void readSnapshot(String snapshotDir) {
//        try {
//            File dataFile = new File(raftDataDir + File.separator + "bplus_data");
//            FileUtils.deleteDirectory(dataFile);
//            FileUtils.copyDirectory(new File(snapshotDir), dataFile);
//
//            bTree = new BTree<>(4);
//            for (File file : dataFile.listFiles()) {
//                String key = file.getName().split("\\.")[0];
//                String value = FileUtils.readFileToString(file, "UTF-8");
//                bTree.put(key.getBytes(), value.getBytes());
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//    }
//
//    @Override
//    public void apply(byte[] dataBytes) {
//        if (bTree == null) {
//            return;
//        }
//        ExampleProto.SetRequest request = ExampleProto.SetRequest.parseFrom(dataBytes);
//        bTree.put(request.getKey().getBytes(), request.getValue().getBytes());
//    }
//
//    @Override
//    public byte[] get(byte[] dataBytes) {
//        if (bTree == null) {
//            return null;
//        }
//        return bTree.get(dataBytes);
//    }
//}
