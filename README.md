@'
# PS06 – Automated Railway Interlocking & Collision Prevention

An automata-based railway control simulator demonstrating **Finite State Machines (FSM)**, **Synchronous Product Automata ($Q_1 \times \dots \times Q_N$)**, **Mutual Exclusion Safety Verification**, and **Deadlock Detection** for 2 to 4 trains sharing a single-track bottleneck.

🌐 **Live Interactive Simulator:** [https://niksith.github.io/RailwayInterlockingSimulator/](https://niksith.github.io/RailwayInterlockingSimulator/)

---

## Core Features

- **Dynamic Multi-Train Scaling (2–4 Trains):** Scales the synchronous product automaton tuple $(Q_1 \times \dots \times Q_N)$ and SVG track schematic live for up to 4 concurrent trains (`EXP-T1`, `LOC-T2`, `FRT-T3`, `MET-T4`).
- **Formal Interlocking Guard (Mutual Exclusion):** Performs one-step lookahead verification ($\forall i \neq j,\; q'_i \neq q'_j$) before committing transitions, blocking any move that would place two trains on the `SHARED_BRIDGE` simultaneously.
- **Deadlock Risk Detection:** Detects when two or more trains simultaneously hold approach blocks (`A_i_APPROACH`) while contending for the shared track.
- **Fixed-Priority Signal Arbitration:** Dynamically switches approach signals between `RED` and `GREEN`, granting exclusive right-of-way to the highest-priority waiting train when the bottleneck clears.
- **Safety Override Mode:** Allows toggling the interlocking guard off to simulate unsafe states and collision traps ($q_6$) for verification testing.

---

## Formal Automata Model (2-Train Subsystem)

Let the input alphabet be $\Sigma = \{a, b\}$, where **$a$** advances `EXP-T1` and **$b$** advances `LOC-T2`:

| State | Track Configuration `(T1, T2)` | Input $a$ (`T1`) | Input $b$ (`T2`) | $\varepsilon$-Move | Control Behavior |
| :---: | :--- | :---: | :---: | :---: | :--- |
| **$\rightarrow *q_0$** | `(P1_PLATFORM, P2_PLATFORM)` | $\{q_1\}$ | $\{q_3\}$ | $\emptyset$ | Initial safe state; shared section clear |
| **$q_1$** | `(A1_APPROACH, P2_PLATFORM)` | $\{q_2\}$ | $\{q_5\}$ | $\emptyset$ | `EXP-T1` waiting at upper signal |
| **$q_2$** | `(SHARED_BRIDGE, P2/A2)` | $\{q_0\}$ | $\{q_2, q_6\}$ | $\emptyset$ | `EXP-T1` on bridge; $b$ blocked if Guard = ON |
| **$q_3$** | `(P1_PLATFORM, A2_APPROACH)` | $\{q_5\}$ | $\{q_4\}$ | $\emptyset$ | `LOC-T2` waiting at lower signal |
| **$q_4$** | `(P1/A1, SHARED_BRIDGE)` | $\{q_4, q_6\}$ | $\{q_0\}$ | $\emptyset$ | `LOC-T2` on bridge; $a$ blocked if Guard = ON |
| **$q_5$** | `(A1_APPROACH, A2_APPROACH)` | $\{q_2\}$ | $\{q_4\}$ | $\{q_2, q_4\}$ | Deadlock risk; $\varepsilon$ arbitrates priority |
| **$q_6$** | `(SHARED_BRIDGE, SHARED_BRIDGE)` | $\emptyset$ | $\emptyset$ | $\emptyset$ | Unsafe collision trap state (Unreachable in DFA) |

---

## Project Structure

```text
RailwayInterlockingSimulator/
├── src/
│   └── com/
│       └── railway/
│           ├── Main.java              # Zero-dependency Java HTTP Server & REST API
│           ├── AutomataEngine.java    # N-Train Product Automaton & Safety Verifier
│           └── TrackTopology.java     # Track block transitions & signal aspects
├── docs/
│   ├── index.html                     # Control center UI
│   ├── style.css                      # Glassmorphic styling & signal animations
│   └── app.js                         # SVG schematic renderer & client-side engine
└── README.md