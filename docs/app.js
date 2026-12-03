const TRAIN_META = [
    { name: "EXP-T1", color: "#38bdf8" },
    { name: "LOC-T2", color: "#f472b6" },
    { name: "FRT-T3", color: "#a78bfa" },
    { name: "MET-T4", color: "#34d399" }
];

const LANE_Y = {
    2: [95, 265],
    3: [65, 180, 295],
    4: [48, 136, 224, 312]
};

// Client-Side Automata Engine (mirrors Java AutomataEngine.java for static hosting)
const engine = {
    trainCount: 2,
    trainStates: [],
    signals: [],
    interlockingActive: true,
    statusMessage: "",
    alertLevel: "SAFE",
    transitionLog: [],

    getInitialBlock(i) { return `P${i}_PLATFORM`; },

    getNextBlock(i, current) {
        const p = `P${i}_PLATFORM`, a = `A${i}_APPROACH`, e = `E${i}_EXIT`;
        if (current === p) return a;
        if (current === a) return "SHARED_BRIDGE";
        if (current === "SHARED_BRIDGE") return e;
        if (current === e) return p;
        return current;
    },

    configureTrains(count) {
        this.trainCount = Math.max(2, Math.min(4, Number(count)));
        this.trainStates = [];
        this.signals = [];
        for (let i = 1; i <= this.trainCount; i++) {
            this.trainStates.push(this.getInitialBlock(i));
            this.signals.push("RED");
        }
        this.interlockingActive = true;
        this.alertLevel = "SAFE";
        this.statusMessage = `CONFIGURED FOR ${this.trainCount} TRAINS: Product Automaton (Q1 x ... x Q${this.trainCount}) ready.`;
        this.transitionLog = [];
        this.updateSignals();
        this.logTransition(`INIT_${this.trainCount}T`, this.getProductState());
    },

    toggleInterlocking(active) {
        this.interlockingActive = active;
        this.alertLevel = active ? "SAFE" : "WARNING";
        this.statusMessage = active
            ? "INTERLOCKING ENABLED: Formal safety invariants enforced."
            : "INTERLOCKING OVERRIDDEN: Unsafe transitions permitted!";
        this.updateSignals();
    },

    stepTrain(trainIndex) {
        const idx = trainIndex - 1;
        const current = this.trainStates[idx];
        const next = this.getNextBlock(trainIndex, current);

        const candidateStates = [...this.trainStates];
        candidateStates[idx] = next;

        // 1. Pairwise Mutual Exclusion Verification
        let collisionRisk = false;
        for (let i = 0; i < this.trainCount; i++) {
            for (let j = i + 1; j < this.trainCount; j++) {
                if (candidateStates[i] === candidateStates[j]) {
                    collisionRisk = true;
                    break;
                }
            }
        }

        // 2. Approach Deadlock Detection
        const approachCount = candidateStates.filter(s => s.endsWith("_APPROACH")).length;
        const deadlockState = approachCount >= 2;

        if (this.interlockingActive && collisionRisk) {
            this.alertLevel = "BLOCKED";
            this.statusMessage = `INTERLOCKING BLOCKED T${trainIndex}: Transition (${current} -> ${next}) violates mutual exclusion on ${next}!`;
            this.logTransition(`BLOCK_T${trainIndex}`, this.getProductState());
            return;
        }

        this.trainStates[idx] = next;
        this.updateSignals();

        if (collisionRisk) {
            this.alertLevel = "UNSAFE";
            this.statusMessage = `CRITICAL COLLISION DETECTED: Unsafe Product State ${this.getProductState()}!`;
        } else if (deadlockState) {
            this.alertLevel = "DEADLOCK";
            this.statusMessage = `DEADLOCK RISK: ${approachCount} trains holding approach blocks simultaneously!`;
        } else {
            this.alertLevel = "SAFE";
            this.statusMessage = `SAFE TRANSITION: T${trainIndex} moved ${current} -> ${next}`;
        }

        this.logTransition(`T${trainIndex}_STEP`, this.getProductState());
    },

    updateSignals() {
        const bridgeOccupied = this.trainStates.includes("SHARED_BRIDGE");
        const firstApproachingIdx = this.trainStates.findIndex(s => s.endsWith("_APPROACH"));

        for (let i = 0; i < this.trainCount; i++) {
            if (!this.interlockingActive) {
                this.signals[i] = "GREEN";
            } else if (bridgeOccupied) {
                this.signals[i] = "RED";
            } else if (firstApproachingIdx !== -1 && firstApproachingIdx !== i) {
                this.signals[i] = "RED";
            } else {
                this.signals[i] = "GREEN";
            }
        }
    },

    getProductState() {
        return `(${this.trainStates.join(" x ")})`;
    },

    logTransition(event, state) {
        const time = new Date().toTimeString().split(" ")[0];
        this.transitionLog.unshift(`[${time}] ${event.padEnd(9, " ")} -> ${state}`);
        if (this.transitionLog.length > 8) this.transitionLog.pop();
    }
};

let renderedCount = 0;

function setTrainCount(count) { engine.configureTrains(count); render(); }
function stepTrain(idx) { engine.stepTrain(idx); render(); }
function toggleInterlock(enabled) { engine.toggleInterlocking(enabled); render(); }
function resetSim() {
    const count = document.getElementById('trainCountSelect').value;
    engine.configureTrains(count);
    render();
}

function buildScene(count) {
    const svg = document.getElementById('railwaySvg');
    const ys = LANE_Y[count];
    const centerY = 180;
    let markup = '';

    ys.forEach((y, i) => {
        const idx = i + 1;
        markup += `
            <path d="M 60 ${y} L 340 ${y} L 420 ${centerY} L 540 ${centerY} L 620 ${y} L 840 ${y}" class="rail-base" />
            <rect x="60" y="${y - 22}" width="105" height="10" rx="3" class="platform" />
            <text x="112" y="${y - 27}" class="block-label">P${idx} PLATFORM</text>
            <text x="270" y="${y - 12}" class="block-label">A${idx} APPROACH</text>
            <text x="740" y="${y - 12}" class="block-label">E${idx} EXIT</text>

            <g transform="translate(345, ${y - 28})">
                <rect x="0" y="0" width="16" height="26" rx="5" fill="#1e293b" stroke="#475569"/>
                <circle id="sig${idx}Light" cx="8" cy="13" r="5" class="signal-red" />
            </g>
        `;
    });

    markup += `
        <line x1="420" y1="${centerY}" x2="540" y2="${centerY}" class="shared-zone" />
        <text x="480" y="${centerY - 22}" class="zone-label">SHARED SINGLE-TRACK SECTION</text>
    `;

    ys.forEach((y, i) => {
        const idx = i + 1;
        const meta = TRAIN_META[i];
        markup += `
            <g id="train${idx}" class="train-sprite" transform="translate(112, ${y})">
                <rect x="-32" y="-11" width="64" height="22" rx="6" fill="${meta.color}" />
                <text x="0" y="4" text-anchor="middle" fill="#0f172a" font-weight="bold" font-size="11">${meta.name}</text>
            </g>
        `;
    });

    svg.innerHTML = markup;

    const btnContainer = document.getElementById('trainButtons');
    btnContainer.innerHTML = ys.map((_, i) => {
        const idx = i + 1;
        const meta = TRAIN_META[i];
        return `<button class="btn" style="background:${meta.color}" onclick="stepTrain(${idx})">Advance ${meta.name} →</button>`;
    }).join('');

    renderedCount = Number(count);
}

function getBlockCoords(trainIndex, blockName, count) {
    const y = LANE_Y[count][trainIndex - 1];
    if (blockName.endsWith("_PLATFORM")) return { x: 112, y };
    if (blockName.endsWith("_APPROACH")) return { x: 270, y };
    if (blockName === "SHARED_BRIDGE")   return { x: 480, y: 180 };
    if (blockName.endsWith("_EXIT"))     return { x: 740, y };
    return { x: 112, y };
}

function render() {
    if (renderedCount !== engine.trainCount) {
        buildScene(engine.trainCount);
    }

    document.getElementById('trainCountSelect').value = engine.trainCount;
    const subscripts = ["Q₁", "Q₂", "Q₃", "Q₄"].slice(0, engine.trainCount).join(" × ");
    document.getElementById('tupleHeader').textContent = `ACTIVE PRODUCT STATE (${subscripts})`;

    engine.trainStates.forEach((block, i) => {
        const idx = i + 1;
        const pos = getBlockCoords(idx, block, engine.trainCount);
        document.getElementById(`train${idx}`).setAttribute('transform', `translate(${pos.x}, ${pos.y})`);

        const sigEl = document.getElementById(`sig${idx}Light`);
        sigEl.setAttribute('class', engine.signals[i] === 'GREEN' ? 'signal-green' : 'signal-red');
    });

    document.getElementById('productState').textContent = engine.getProductState();
    document.getElementById('statusText').textContent = engine.statusMessage;
    document.getElementById('statusBanner').className = `status-banner ${engine.alertLevel}`;
    document.getElementById('interlockToggle').checked = engine.interlockingActive;

    const logList = document.getElementById('logList');
    logList.innerHTML = engine.transitionLog.map(entry => `<li>${entry}</li>`).join('');
}

// Initialize with 2 trains on page load
engine.configureTrains(2);
render();