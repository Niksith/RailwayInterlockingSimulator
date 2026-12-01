package com.railway;

import java.util.*;

public class AutomataEngine {
    private int trainCount = 2;
    private final List<String> trainStates = new ArrayList<>();
    private final List<TrackTopology.SignalAspect> signals = new ArrayList<>();
    private boolean interlockingActive = true;
    private String statusMessage = "SYSTEM READY: Product Automaton Initialized.";
    private String alertLevel = "SAFE"; // SAFE, BLOCKED, UNSAFE, DEADLOCK
    private final List<String> transitionLog = new ArrayList<>();

    public AutomataEngine() {
        configureTrains(2);
    }

    public synchronized void configureTrains(int count) {
        this.trainCount = Math.max(2, Math.min(4, count));
        trainStates.clear();
        signals.clear();
        for (int i = 1; i <= trainCount; i++) {
            trainStates.add(TrackTopology.getInitialBlock(i));
            signals.add(TrackTopology.SignalAspect.RED);
        }
        interlockingActive = true;
        alertLevel = "SAFE";
        statusMessage = "CONFIGURED FOR " + trainCount + " TRAINS: Product Automaton (Q1 x ... x Q" + trainCount + ") ready.";
        transitionLog.clear();
        updateSignals();
        logTransition("INIT_" + trainCount + "T", getProductState());
    }

    public synchronized void toggleInterlocking(boolean active) {
        this.interlockingActive = active;
        this.alertLevel = active ? "SAFE" : "WARNING";
        this.statusMessage = active
            ? "INTERLOCKING ENABLED: Formal safety invariants enforced."
            : "INTERLOCKING OVERRIDDEN: Unsafe transitions permitted!";
        updateSignals();
    }

    public synchronized void stepTrain(int trainIndex) {
        if (trainIndex < 1 || trainIndex > trainCount) return;
        int idx = trainIndex - 1;
        String current = trainStates.get(idx);
        String next = TrackTopology.getNextBlock(trainIndex, current);

        // Build candidate product state tuple
        List<String> candidateStates = new ArrayList<>(trainStates);
        candidateStates.set(idx, next);

        // 1. Safety Verification: Check if any two trains occupy the same block
        boolean collisionRisk = false;
        for (int i = 0; i < trainCount; i++) {
            for (int j = i + 1; j < trainCount; j++) {
                if (candidateStates.get(i).equals(candidateStates.get(j))) {
                    collisionRisk = true;
                    break;
                }
            }
        }

        // 2. Deadlock Check: Count how many trains are simultaneously waiting at Approach blocks
        int approachCount = 0;
        for (String s : candidateStates) {
            if (s.endsWith("_APPROACH")) approachCount++;
        }
        boolean deadlockState = (approachCount >= 2);

        if (interlockingActive && collisionRisk) {
            alertLevel = "BLOCKED";
            statusMessage = String.format(
                "INTERLOCKING BLOCKED T%d: Transition (%s -> %s) violates mutual exclusion on %s!",
                trainIndex, current, next, next
            );
            logTransition("BLOCK_T" + trainIndex, getProductState());
            return;
        }

        // Commit transition
        trainStates.set(idx, next);
        updateSignals();

        if (collisionRisk) {
            alertLevel = "UNSAFE";
            statusMessage = "CRITICAL COLLISION DETECTED: Unsafe Product State " + getProductState() + "!";
        } else if (deadlockState) {
            alertLevel = "DEADLOCK";
            statusMessage = String.format("DEADLOCK RISK: %d trains holding approach blocks simultaneously!", approachCount);
        } else {
            alertLevel = "SAFE";
            statusMessage = String.format("SAFE TRANSITION: T%d moved %s -> %s", trainIndex, current, next);
        }

        logTransition("T" + trainIndex + "_STEP", getProductState());
    }

    private void updateSignals() {
        boolean bridgeOccupied = trainStates.contains("SHARED_BRIDGE");
        int firstApproachingIdx = -1;
        for (int i = 0; i < trainCount; i++) {
            if (trainStates.get(i).endsWith("_APPROACH")) {
                firstApproachingIdx = i;
                break;
            }
        }

        for (int i = 0; i < trainCount; i++) {
            if (!interlockingActive) {
                signals.set(i, TrackTopology.SignalAspect.GREEN);
            } else if (bridgeOccupied) {
                signals.set(i, TrackTopology.SignalAspect.RED);
            } else if (firstApproachingIdx != -1 && firstApproachingIdx != i) {
                // Priority arbitration: grant green only to lowest-index waiting train
                signals.set(i, TrackTopology.SignalAspect.RED);
            } else {
                signals.set(i, TrackTopology.SignalAspect.GREEN);
            }
        }
    }

    public String getProductState() {
        return "(" + String.join(" x ", trainStates) + ")";
    }

    private void logTransition(String event, String state) {
        transitionLog.add(0, String.format("[%tT] %-9s -> %s", new Date(), event, state));
        if (transitionLog.size() > 8) transitionLog.remove(transitionLog.size() - 1);
    }

    public synchronized String toJson() {
        updateSignals();
        return String.format(
            "{\"trainCount\":%d,\"states\":%s,\"signals\":%s," +
            "\"interlocking\":%b,\"alert\":\"%s\",\"message\":\"%s\"," +
            "\"productState\":\"%s\",\"logs\":%s}",
            trainCount,
            toJsonArray(trainStates),
            toJsonArray(signals.stream().map(Enum::name).toList()),
            interlockingActive,
            alertLevel,
            statusMessage,
            getProductState(),
            toJsonArray(transitionLog)
        );
    }

    private String toJsonArray(List<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            sb.append("\"").append(items.get(i)).append("\"");
            if (i < items.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }
}