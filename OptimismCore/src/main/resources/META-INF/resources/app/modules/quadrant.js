// app/modules/quadrant.js – Macro Quadrant Module
import { UI } from '../../shared/common.js';

export const QuadrantModule = {
    async init() {
        const container = document.getElementById('app-content');
        container.innerHTML = `
            <style>
                @keyframes pulse-ring {
                    0% { transform: scale(1); box-shadow: 0 0 0 0 rgba(16, 185, 129, 0.4); }
                    70% { transform: scale(1.1); box-shadow: 0 0 0 10px rgba(16, 185, 129, 0); }
                    100% { transform: scale(1); box-shadow: 0 0 0 0 rgba(16, 185, 129, 0); }
                }
                .dot-pure-current {
                    background: #10b981;
                    animation: pulse-ring 2s infinite;
                }
                .dot-pure-event {
                    background: #fbbf24;
                    border: 1px solid rgba(15, 23, 42, 0.8);
                }
                .dot-pure-trail {
                    background: #10b981;
                }
                .quadrant-label {
                    font-size: 12px;
                    font-weight: 900;
                    text-transform: uppercase;
                    letter-spacing: 0.2em;
                    opacity: 0.4;
                    pointer-events: none;
                }
                .event-badge {
                    background: rgba(15, 23, 42, 0.95);
                    border: 1px solid rgba(71, 85, 105, 0.8);
                    backdrop-filter: blur(8px);
                    box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.5);
                }
                .current-dot-wrapper {
                    width: 40px;
                    height: 40px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    transform: translate(-50%, -50%);
                    cursor: pointer;
                    z-index: 200;
                }
            </style>

            ${UI.header('Quadrant', 'Economic Regime Signal')}

            <div id="loadingState" class="text-center py-32 bg-slate-900/50 border border-slate-800 rounded-2xl">
                <div class="flex flex-col items-center gap-4">
                    <div class="w-10 h-10 border-4 border-emerald-500/20 border-t-emerald-500 rounded-full animate-spin"></div>
                    <p class="text-slate-500 text-[10px] font-bold uppercase tracking-[0.2em]">Calculating Regime...</p>
                </div>
            </div>

            <div id="mainContent" class="hidden space-y-12 animate-in fade-in duration-700">

                <!-- Hero Section -->
                <div class="max-w-5xl mx-auto">
                    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-10 text-center shadow-xl relative overflow-hidden">
                        <div id="headerSync" class="absolute inset-0 bg-slate-950/40 flex items-center justify-center z-[200] hidden">
                            <div class="w-5 h-5 border-2 border-emerald-500 border-t-transparent rounded-full animate-spin"></div>
                        </div>

                        <div class="relative z-10">
                            <h2 class="text-[10px] font-black text-slate-500 uppercase tracking-[0.4em] mb-4">Current Regime</h2>
                            <div id="currentQuadrant" class="text-5xl font-black text-white mb-2 uppercase tracking-tight"></div>
                            <div id="currentAction" class="text-[11px] font-bold text-slate-400 mb-10 uppercase tracking-widest max-w-2xl mx-auto"></div>

                            <div class="flex justify-center gap-16 border-t border-slate-800 pt-8">
                                <div class="flex flex-col gap-1">
                                    <span class="text-[9px] font-bold text-slate-600 uppercase tracking-widest">Growth ROC</span>
                                    <span id="growthValueBig" class="text-3xl font-black"></span>
                                </div>
                                <div class="w-px h-10 bg-slate-800"></div>
                                <div class="flex flex-col gap-1">
                                    <span class="text-[9px] font-bold text-slate-600 uppercase tracking-widest">Inflation ROC</span>
                                    <span id="inflationValueBig" class="text-3xl font-black"></span>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                <div class="flex flex-col xl:flex-row gap-12 items-start justify-center max-w-[1400px] mx-auto px-6 pb-20">

                    <!-- Expanded Sidebar Legend -->
                    <div class="w-full xl:w-80 space-y-8 shrink-0 order-2 xl:order-1">
                        <div class="bg-slate-900/40 p-8 rounded-2xl border border-slate-800/50 space-y-8">
                            <h3 class="text-[11px] font-black text-slate-500 uppercase tracking-[0.3em] border-b border-slate-800 pb-4">Visualization Key</h3>
                            <div class="space-y-6">
                                <div class="flex items-center gap-4">
                                    <div class="w-3 h-3 rounded-full bg-emerald-500 shrink-0"></div>
                                    <div class="flex flex-col">
                                        <span class="text-[10px] font-bold text-slate-200 uppercase tracking-wider">Current Market (T)</span>
                                        <span class="text-[9px] text-slate-500 font-medium">Hover for regime details</span>
                                    </div>
                                </div>
                                <div class="flex items-center gap-4">
                                    <div class="w-2.5 h-2.5 rounded-full dot-pure-event shrink-0"></div>
                                    <div class="flex flex-col">
                                        <span class="text-[10px] font-bold text-slate-200 uppercase tracking-wider">Historical Event</span>
                                        <span class="text-[9px] text-slate-500 font-medium">Hover for event title</span>
                                    </div>
                                </div>
                                <div class="flex items-center gap-4">
                                    <div class="flex -space-x-1 shrink-0">
                                        <div class="w-2.5 h-2.5 rounded-full bg-emerald-500/60 z-20"></div>
                                        <div class="w-2.5 h-2.5 rounded-full bg-emerald-500/20 z-10"></div>
                                    </div>
                                    <div class="flex flex-col">
                                        <span class="text-[10px] font-bold text-slate-200 uppercase tracking-wider">LTM Trailing Trail</span>
                                        <span class="text-[9px] text-slate-500 font-medium">Directional momentum (12M)</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>

                    <!-- Matrix Workspace -->
                    <div id="matrixSection" class="flex items-center gap-8 order-1 xl:order-2 relative">
                        <!-- Y-Axis -->
                        <div class="hidden md:flex flex-col justify-between h-[650px] py-12 w-10">
                            <div class="text-[10px] font-bold text-slate-600 uppercase tracking-[0.2em] rotate-180 [writing-mode:vertical-lr] text-center">Accelerating</div>
                            <div class="text-[12px] font-black text-slate-400 uppercase tracking-[0.5em] [writing-mode:vertical-lr] rotate-180 text-center py-6">Inflation</div>
                            <div class="text-[10px] font-bold text-slate-600 uppercase tracking-[0.2em] rotate-180 [writing-mode:vertical-lr] text-center">Decelerating</div>
                        </div>

                        <div class="flex-1 relative">
                            <div id="matrixContainer" class="relative w-[650px] h-[650px] border border-slate-800 rounded-3xl overflow-hidden bg-slate-950 shadow-2xl">
                                <div id="matrixSync" class="absolute inset-0 bg-slate-950/60 flex items-center justify-center z-[500] hidden backdrop-blur-sm">
                                    <div class="w-10 h-10 border-2 border-emerald-500 border-t-transparent rounded-full animate-spin"></div>
                                </div>

                                <!-- Crosshair -->
                                <div class="absolute top-1/2 w-full h-px bg-slate-800 pointer-events-none"></div>
                                <div class="absolute left-1/2 h-full w-px bg-slate-800 pointer-events-none"></div>

                                <!-- Quadrant Tints -->
                                <div class="absolute top-0 right-0 w-1/2 h-1/2 bg-emerald-500/[0.03]"></div>
                                <div class="absolute top-0 left-0 w-1/2 h-1/2 bg-rose-500/[0.03]"></div>
                                <div class="absolute bottom-0 left-0 w-1/2 h-1/2 bg-purple-500/[0.04]"></div>
                                <div class="absolute bottom-0 right-0 w-1/2 h-1/2 bg-blue-500/[0.03]"></div>

                                <!-- Static Quadrant Labels -->
                                <div class="absolute top-10 left-10 quadrant-label text-rose-500">Stagflation</div>
                                <div class="absolute top-10 right-10 quadrant-label text-emerald-500">Inflationary Boom</div>
                                <div class="absolute bottom-10 left-10 quadrant-label text-purple-400">Deflationary Bust</div>
                                <div class="absolute bottom-10 right-10 quadrant-label text-blue-400">Deflationary Boom</div>

                                <div id="pathContainer" class="absolute inset-0 z-10"></div>
                                <div id="trailDotsContainer" class="absolute inset-0 z-20 pointer-events-none"></div>
                                <div id="eventsContainer" class="absolute inset-0 z-[100]"></div>

                                <div id="currentDot" class="absolute current-dot-wrapper group">
                                    <!-- Visual Dot (Pulsing) -->
                                    <div class="w-3 h-3 rounded-full dot-pure-current"></div>

                                    <!-- Tooltip (Stable) -->
                                    <div class="absolute bottom-full left-1/2 -translate-x-1/2 mb-4 px-4 py-3 bg-slate-900 border border-slate-700 rounded-2xl text-[11px] font-black text-white uppercase tracking-widest whitespace-nowrap shadow-[0_20px_50px_rgba(0,0,0,0.5)] opacity-0 group-hover:opacity-100 transition-all pointer-events-none z-[300]">
                                        <span id="tooltipQuadrant" class="text-amber-500 block mb-1.5 text-center"></span>
                                        <span id="tooltipAction" class="text-slate-400 font-bold block opacity-90 text-center"></span>
                                    </div>
                                </div>
                            </div>

                            <!-- X-Axis -->
                            <div class="flex justify-between items-center mt-8 px-16">
                                <div class="text-[10px] font-bold text-slate-600 uppercase tracking-[0.2em]">Decelerating</div>
                                <div class="text-[12px] font-black text-slate-400 uppercase tracking-[0.5em]">Growth Momentum</div>
                                <div class="text-[10px] font-bold text-slate-600 uppercase tracking-[0.2em]">Accelerating</div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `;

        await this.fetchData();
    },

    setSyncState(loading) {
        const headerSync = document.getElementById('headerSync');
        const matrixSync = document.getElementById('matrixSync');
        if (loading) {
            headerSync?.classList.remove('hidden');
            matrixSync?.classList.remove('hidden');
        } else {
            headerSync?.classList.add('hidden');
            matrixSync?.classList.add('hidden');
        }
    },

    async fetchData() {
        const loading = document.getElementById('loadingState');
        const content = document.getElementById('mainContent');

        if (loading && !loading.classList.contains('hidden')) { /* Initial */ }
        else { this.setSyncState(true); }

        try {
            const res = await fetch('/api/indicators/quadrant');
            const data = await res.json();
            const { current, history = [] } = data;

            if (loading) loading.classList.add('hidden');
            if (content) content.classList.remove('hidden');

            document.getElementById('currentQuadrant').textContent = current.quadrant;
            document.getElementById('currentAction').textContent = current.action;

            // Tooltip Update
            document.getElementById('tooltipQuadrant').textContent = current.quadrant;
            document.getElementById('tooltipAction').textContent = current.action;

            const gEl = document.getElementById('growthValueBig');
            const iEl = document.getElementById('inflationValueBig');
            gEl.textContent = (current.deltaGrowth > 0 ? '+' : '') + current.deltaGrowth.toFixed(2);
            iEl.textContent = (current.deltaInflation > 0 ? '+' : '') + current.deltaInflation.toFixed(2);
            gEl.className = `text-3xl font-black ${current.deltaGrowth >= 0 ? 'text-emerald-500' : 'text-rose-500'}`;
            iEl.className = `text-3xl font-black ${current.deltaInflation >= 0 ? 'text-emerald-500' : 'text-rose-500'}`;

            const currentDot = document.getElementById('currentDot');
            if (currentDot) {
                currentDot.style.left = `${current.x}%`;
                currentDot.style.top  = `${current.y}%`;
            }

            // History Trail
            const trailDotsContainer = document.getElementById('trailDotsContainer');
            trailDotsContainer.innerHTML = '';
            const last12 = history.slice(0, 12);
            last12.forEach((p, i) => {
                if (i === 0) return;
                const dot = document.createElement('div');
                dot.className = 'absolute w-1.5 h-1.5 rounded-full dot-pure-trail -translate-x-1/2 -translate-y-1/2';
                dot.style.left = `${p.x}%`;
                dot.style.top = `${p.y}%`;
                dot.style.opacity = (Math.pow(1 - (i / 12), 1.5) * 0.4).toString();
                trailDotsContainer.appendChild(dot);
            });

            // Famous Events - Titles Hidden by Default, Shown on Hover with High Z-Index
            const eventsContainer = document.getElementById('eventsContainer');
            eventsContainer.innerHTML = '';
            history.forEach(p => {
                if (p.eventName) {
                    const group = document.createElement('div');
                    group.className = 'absolute -translate-x-1/2 -translate-y-1/2 flex flex-col items-center group cursor-pointer z-[110]';
                    group.style.left = `${p.x}%`;
                    group.style.top = `${p.y}%`;

                    const dot = document.createElement('div');
                    dot.className = 'w-2.5 h-2.5 rounded-full dot-pure-event transition-transform group-hover:scale-125';

                    const label = document.createElement('div');
                    label.className = 'mt-3 px-3 py-2 event-badge rounded-xl text-[10px] font-black text-yellow-500 uppercase tracking-wider whitespace-nowrap opacity-0 group-hover:opacity-100 transition-all translate-y-2 group-hover:translate-y-0 pointer-events-none z-[120] text-center';
                    label.innerHTML = `${p.eventName}<br/><span class="text-slate-500 font-bold opacity-80">(${p.date.substring(0, 4)})</span>`;

                    group.appendChild(dot);
                    group.appendChild(label);
                    eventsContainer.appendChild(group);
                }
            });

            // Path Line
            const pathContainer = document.getElementById('pathContainer');
            pathContainer.innerHTML = '';
            if (last12.length > 1) {
                const svgNS = "http://www.w3.org/2000/svg";
                const svg = document.createElementNS(svgNS, "svg");
                svg.setAttribute("width", "100%");
                svg.setAttribute("height", "100%");
                svg.style.overflow = "visible";

                const path = document.createElementNS(svgNS, "path");
                let d = "";
                last12.forEach((p, i) => {
                    if (i === 0) d += `M ${p.x}% ${p.y}%`;
                    else d += ` L ${p.x}% ${p.y}%`;
                });

                path.setAttribute("d", d);
                path.setAttribute("stroke", "#10b981");
                path.setAttribute("stroke-width", "1.5");
                path.setAttribute("fill", "none");
                path.setAttribute("stroke-opacity", "0.15");
                pathContainer.appendChild(svg);
                svg.appendChild(path);
            }

        } catch (err) {
            console.error(err);
        } finally {
            this.setSyncState(false);
        }
    }
};
