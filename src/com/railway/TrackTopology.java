package com.railway;

public class TrackTopology {
    public enum SignalAspect { RED, GREEN }

    public static String getInitialBlock(int trainIndex) {
        return "P" + trainIndex + "_PLATFORM";
    }

    public static String getNextBlock(int trainIndex, String currentBlock) {
        String p = "P" + trainIndex + "_PLATFORM";
        String a = "A" + trainIndex + "_APPROACH";
        String e = "E" + trainIndex + "_EXIT";

        if (currentBlock.equals(p)) return a;
        if (currentBlock.equals(a)) return "SHARED_BRIDGE";
        if (currentBlock.equals("SHARED_BRIDGE")) return e;
        if (currentBlock.equals(e)) return p;
        return currentBlock;
    }
}