// app/modules/backtest.js – Simple & Pure Backtest Module
import { UI } from '../../shared/common.js';

export const BacktestModule = {
    chart: null,
    mcChart: null,
    lastData: null,
    lastMcData: null,
    isLog: false,
    isReg: false,
    view: 'growth',
    mcView: 'cagr',

    async init() {
        const container = document.getElementById('app-content');
        container.innerHTML = `
            ${UI.header('Strategy Lab', 'Quantitative Simulation Engine')}

            <div class="grid grid-cols-1 lg:grid-cols-12 gap-8">
                <div class="lg:col-span-4 space-y-6">
                    <!-- 01 • Initial Setup -->
                    <div class="bg-slate-900 border border-slate-800 rounded-xl p-6 space-y-6">
                        <div class="text-[10px] text-emerald-500 font-bold tracking-widest uppercase">01 • Capital & Benchmark</div>
                        <div class="grid grid-cols-2 gap-4">
                            ${UI.input('initialCapital', 'Initial Capital', '10000', 'number')}
                            ${UI.input('benchmarkTicker', 'Benchmark', 'VTISIM')}
                        </div>
                        <div class="flex items-end">
                            <label class="flex items-center justify-between w-full px-4 py-2 bg-slate-950 border border-slate-800 rounded-lg cursor-pointer">
                                <span class="text-[10px] font-bold uppercase text-slate-500">Accumulate</span>
                                <input type="checkbox" id="accumulating" checked class="w-4 h-4 accent-emerald-500">
                            </label>
                        </div>
                    </div>

                    <!-- 02 • Rebalancing -->
                    <div class="bg-slate-900 border border-slate-800 rounded-xl p-6 space-y-4">
                        <div class="text-[10px] text-blue-500 font-bold tracking-widest uppercase">02 • Rebalancing Strategy</div>
                        <div class="grid grid-cols-2 gap-4">
                            ${UI.select('rebalanceFrequency', 'Frequency', [
                                {value:'NONE', text:'None'},
                                {value:'MONTHLY', text:'Monthly'},
                                {value:'QUARTERLY', text:'Quarterly'},
                                {value:'YEARLY', text:'Yearly'}
                            ])}
                            ${UI.input('rebalanceThreshold', 'Threshold %', '0', 'number')}
                        </div>

                        <div class="flex flex-col gap-2">
                            <span class="text-[9px] font-bold text-slate-500 uppercase tracking-wider">Threshold Mode</span>
                            <div class="flex bg-slate-950 border border-slate-800 rounded-lg p-1">
                                <button id="btnAbsolute" class="toggle-btn flex-1 py-2 text-[10px] font-bold uppercase rounded transition-all bg-blue-600 text-black">Absolute</button>
                                <button id="btnRelative" class="toggle-btn flex-1 py-2 text-[10px] font-bold uppercase rounded transition-all text-slate-500 hover:text-slate-300">Relative</button>
                            </div>
                        </div>
                    </div>

                    <!-- 03 • Asset Allocation -->
                    <div class="bg-slate-900 border border-slate-800 rounded-xl p-6 space-y-4">
                        <div class="flex justify-between items-center">
                            <div class="text-[10px] text-purple-500 font-bold tracking-widest uppercase">03 • Allocation Steps</div>
                            <button id="addStepBtn" class="text-emerald-500 text-[10px] font-bold uppercase hover:underline">+ New Step</button>
                        </div>
                        <div id="stepsContainer" class="space-y-4 max-h-[400px] overflow-y-auto pr-2 custom-scrollbar"></div>
                    </div>

                    <!-- 04 • Execution Control -->
                    <div class="bg-slate-900 border border-slate-800 rounded-xl p-6 space-y-4">
                        <div class="text-[10px] text-rose-500 font-bold tracking-widest uppercase">04 • Execution Control</div>
                        <div class="grid grid-cols-2 gap-3">
                            ${UI.button('Run Simulation', 'runBtn', 'bg-emerald-600 text-black')}
                            ${UI.button('Monte Carlo', 'mcBtn', 'bg-slate-800 text-purple-400 border border-purple-500/20')}
                            ${UI.button('Export CSV', 'exportBtn', 'bg-slate-800 text-slate-400')}
                            ${UI.button('Reset Engine', 'resetBtn', 'bg-slate-800 text-rose-400')}
                        </div>
                    </div>
                </div>

                <div class="lg:col-span-8 space-y-6">
                    <div id="metricsRow" class="grid grid-cols-2 md:grid-cols-4 gap-4 opacity-0 transition-opacity"></div>

                    <div class="bg-slate-900 border border-slate-800 rounded-xl p-6 h-[600px] flex flex-col">
                        <div class="flex items-center justify-between mb-6">
                            <div class="flex p-1 bg-slate-950 border border-slate-800 rounded-lg relative w-44 h-9">
                                <div id="viewSlider" class="absolute inset-y-1 left-1 w-[calc(50%-4px)] bg-emerald-600 rounded shadow transition-none"></div>
                                <button id="btnGrowth" class="relative flex-1 text-[10px] font-bold uppercase z-10 transition-colors duration-0 text-black">Growth</button>
                                <button id="btnDist" class="relative flex-1 text-[10px] font-bold uppercase z-10 transition-colors duration-0 text-slate-500">Allocation</button>
                            </div>
                            <div class="flex gap-2">
                                <button id="btnLog" class="h-9 px-3 bg-slate-950 border border-slate-800 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white transition-colors">Log</button>
                                <button id="btnReg" class="h-9 px-3 bg-slate-950 border border-slate-800 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white transition-colors">Trend</button>
                            </div>
                        </div>
                        <div class="flex-1 relative">
                            <canvas id="mainChart"></canvas>
                        </div>
                    </div>

                    <div id="mcResults" class="hidden space-y-6">
                        <div class="grid grid-cols-1 md:grid-cols-12 gap-6">
                            <div class="md:col-span-4 bg-slate-900 border border-purple-500/20 rounded-xl p-6">
                                <div class="text-[10px] text-purple-400 font-bold uppercase mb-6 tracking-widest">Risk Analysis</div>
                                <div id="mcMetricGrid" class="space-y-4"></div>
                            </div>
                            <div class="md:col-span-8 bg-slate-900 border border-slate-800 rounded-xl p-6 h-[400px] flex flex-col">
                                <div class="flex items-center justify-between mb-6">
                                    <div class="text-[10px] text-slate-500 font-bold uppercase tracking-widest">Monte Carlo Distribution</div>
                                    <div class="flex gap-2 p-1 bg-slate-950 rounded-lg border border-slate-800">
                                        <button id="btnMcCagr" class="px-3 py-1 text-[9px] font-bold uppercase rounded bg-purple-600 text-white">CAGR</button>
                                        <button id="btnMcDD" class="px-3 py-1 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white">Drawdown</button>
                                    </div>
                                </div>
                                <div class="flex-1 relative">
                                    <canvas id="mcChart"></canvas>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        `;

        this.isRelativeThreshold = false;
        this.bindEvents();
        this.addStep('1800-01-01', [{ticker:'VTISIM', weight:60, leverage:1}, {ticker:'TLTSIM', weight:40, leverage:1}]);
    },

    bindEvents() {
        document.getElementById('runBtn')?.addEventListener('click', () => this.runBacktest());
        document.getElementById('mcBtn')?.addEventListener('click', () => this.runMonteCarlo());
        document.getElementById('exportBtn')?.addEventListener('click', () => this.exportCSV());
        document.getElementById('resetBtn')?.addEventListener('click', () => this.init());
        document.getElementById('addStepBtn')?.addEventListener('click', () => this.addStep());

        const slider = document.getElementById('viewSlider');
        const gBtn = document.getElementById('btnGrowth');
        const dBtn = document.getElementById('btnDist');

        gBtn.onclick = () => {
            this.view = 'growth';
            slider.style.left = '4px';
            gBtn.classList.replace('text-slate-500', 'text-black');
            dBtn.classList.replace('text-black', 'text-slate-500');
            this.updateChart();
        };
        dBtn.onclick = () => {
            this.view = 'dist';
            slider.style.left = 'calc(50% - 0px)';
            dBtn.classList.replace('text-slate-500', 'text-black');
            gBtn.classList.replace('text-black', 'text-slate-500');
            this.updateChart();
        };

        document.getElementById('btnLog')?.addEventListener('click', () => this.toggleLog());
        document.getElementById('btnReg')?.addEventListener('click', () => this.toggleReg());

        document.getElementById('btnMcCagr')?.addEventListener('click', () => this.setMcView('cagr'));
        document.getElementById('btnMcDD')?.addEventListener('click', () => this.setMcView('drawdown'));

        const btnAbs = document.getElementById('btnAbsolute');
        const btnRel = document.getElementById('btnRelative');

        btnAbs?.addEventListener('click', () => {
            this.isRelativeThreshold = false;
            btnAbs.classList.add('bg-blue-600', 'text-black');
            btnAbs.classList.remove('text-slate-500');
            btnRel.classList.remove('bg-blue-600', 'text-black');
            btnRel.classList.add('text-slate-500');
        });

        btnRel?.addEventListener('click', () => {
            this.isRelativeThreshold = true;
            btnRel.classList.add('bg-blue-600', 'text-black');
            btnRel.classList.remove('text-slate-500');
            btnAbs.classList.remove('bg-blue-600', 'text-black');
            btnAbs.classList.add('text-slate-500');
        });

        document.getElementById('stepsContainer')?.addEventListener('click', (e) => {
            const btn = e.target.closest('button');
            if (!btn) return;
            const stepId = btn.closest('.step-node')?.id;
            if (btn.dataset.action === 'clone') this.cloneStep(stepId);
            if (btn.dataset.action === 'remove') btn.closest('.step-node').remove();
            if (btn.dataset.action === 'addAsset') this.addAssetToStep(stepId);
            if (btn.dataset.action === 'removeAsset') {
                btn.closest('.asset-row').remove();
                this.updateStepSum(stepId);
            }
        });
    },

    setSyncState(loading) {
        const mainChart = document.getElementById('mainChart');
        if (mainChart) {
            const parent = mainChart.parentElement;
            let loader = parent.querySelector('.chart-loader');
            if (loading) {
                if (!loader) {
                    loader = document.createElement('div');
                    loader.className = 'chart-loader absolute inset-0 flex items-center justify-center bg-slate-900/60 z-50 backdrop-blur-[2px] rounded-xl';
                    loader.innerHTML = `
                        <div class="flex flex-col items-center gap-3">
                            <div class="w-6 h-6 border-2 border-emerald-500 border-t-transparent rounded-full animate-spin"></div>
                            <span class="text-[10px] font-bold text-emerald-500 uppercase tracking-widest">Simulating...</span>
                        </div>
                    `;
                    parent.appendChild(loader);
                }
                loader.classList.remove('hidden');
            } else if (loader) {
                loader.classList.add('hidden');
            }
        }
        const metricsRow = document.getElementById('metricsRow');
        if (loading) {
            if (metricsRow) metricsRow.classList.add('opacity-30', 'pointer-events-none');
        } else {
            if (metricsRow) metricsRow.classList.remove('opacity-30', 'pointer-events-none');
        }
    },

    setMcView(v) {
        this.mcView = v;
        const btnC = document.getElementById('btnMcCagr'), btnD = document.getElementById('btnMcDD');
        if(v==='cagr') {
            btnC.className = "px-3 py-1 text-[9px] font-bold uppercase rounded bg-purple-600 text-white";
            btnD.className = "px-3 py-1 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white";
        } else {
            btnD.className = "px-3 py-1 text-[9px] font-bold uppercase rounded bg-purple-600 text-white";
            btnC.className = "px-3 py-1 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white";
        }
        this.updateMcChart(this.lastMcData);
        this.displayMcMetrics(this.lastMcData);
    },

    addStep(date = '1800-01-01', assets = [{ticker:'VTISIM', weight:60, leverage:1}]) {
        const stepId = 'step-' + Math.random().toString(36).substr(2, 9);
        const div = document.createElement('div');
        div.id = stepId;
        div.className = 'step-node bg-slate-950 border border-slate-800 p-4 rounded-xl relative';
        div.innerHTML = `
            <div class="absolute top-3 right-3 flex gap-2">
                <button data-action="clone" class="text-slate-600 hover:text-emerald-500 transition-colors">⧉</button>
                <button data-action="remove" class="text-slate-600 hover:text-rose-500 transition-colors">✕</button>
            </div>
            <div class="flex items-center justify-between mb-4 pr-12">
                <input type="date" class="bg-transparent text-emerald-500 font-bold text-xs outline-none" value="${date}">
                <button data-action="addAsset" class="text-[8px] text-emerald-500 font-bold uppercase hover:underline">+ Add</button>
            </div>
            <div class="asset-list space-y-2"></div>
            <div class="flex justify-between items-center mt-4 border-t border-slate-800 pt-3">
                <div class="text-[8px] text-slate-600 font-bold uppercase cash-info">Remaining: 100% Cash</div>
                <div class="text-[9px] font-bold uppercase sum-info text-emerald-500">Sum: 0%</div>
            </div>
        `;
        document.getElementById('stepsContainer').prepend(div);
        assets.forEach(a => this.addAssetToStep(stepId, a.ticker, a.weight, a.leverage));
        this.updateStepSum(stepId);
    },

    cloneStep(stepId) {
        const step = document.getElementById(stepId);
        const date = step.querySelector('input[type="date"]').value;
        const assets = [];
        step.querySelectorAll('.asset-row').forEach(r => {
            assets.push({
                ticker: r.querySelector('.asset-ticker').value,
                weight: parseFloat(r.querySelector('.asset-weight').value) || 0,
                leverage: parseFloat(r.querySelector('.asset-leverage').value) || 1
            });
        });
        this.addStep(date, assets);
    },

    addAssetToStep(stepId, ticker = '', weight = 0, leverage = 1) {
        const container = document.querySelector(`#${stepId} .asset-list`);
        const div = document.createElement('div');
        div.className = 'asset-row grid grid-cols-12 gap-2 items-center';
        div.innerHTML = `
            <div class="col-span-4">
                <input type="text" placeholder="Ticker" class="asset-ticker w-full bg-slate-900 border border-slate-800 rounded px-2 py-1 text-[10px] text-white outline-none focus:border-emerald-500/50 uppercase" value="${ticker}">
            </div>
            <div class="col-span-3">
                <input type="number" placeholder="Weight %" class="asset-weight w-full bg-slate-900 border border-slate-800 rounded px-2 py-1 text-[10px] text-white outline-none focus:border-emerald-500/50 text-center" value="${weight}">
            </div>
            <div class="col-span-3">
                <input type="number" placeholder="Lev" step="0.1" class="asset-leverage w-full bg-slate-900 border border-slate-800 rounded px-2 py-1 text-[10px] text-white outline-none focus:border-emerald-500/50 text-center" value="${leverage}">
            </div>
            <div class="col-span-2 text-right">
                <button data-action="removeAsset" class="text-slate-600 hover:text-rose-500 transition-colors text-[10px]">✕</button>
            </div>
        `;
        container.appendChild(div);
        div.querySelector('.asset-weight').addEventListener('input', () => this.updateStepSum(stepId));
    },

    updateStepSum(stepId) {
        const step = document.getElementById(stepId);
        if (!step) return;
        const weights = Array.from(step.querySelectorAll('.asset-weight')).map(i => parseFloat(i.value) || 0);
        const sum = weights.reduce((a, b) => a + b, 0);
        const info = step.querySelector('.sum-info');
        const cashInfo = step.querySelector('.cash-info');
        info.innerText = `Sum: ${Math.round(sum)}%`;
        info.className = `text-[9px] font-bold uppercase sum-info ${sum > 100.1 ? 'text-rose-500' : 'text-emerald-500'}`;
        if (sum < 99.9) {
            cashInfo.innerText = `Remaining: ${Math.round(100-sum)}% Cash`;
            cashInfo.classList.remove('hidden');
        } else {
            cashInfo.classList.add('hidden');
        }
    },

    getPayload() {
        const steps = [];
        document.querySelectorAll('#stepsContainer > .step-node').forEach(s => {
            const date = s.querySelector('input[type="date"]').value;
            const assets = [];
            s.querySelectorAll('.asset-row').forEach(r => {
                const ticker = r.querySelector('.asset-ticker').value.trim().toUpperCase();
                const weightRaw = parseFloat(r.querySelector('.asset-weight').value) || 0;
                const weight = weightRaw > 1.1 ? weightRaw / 100 : weightRaw;
                const leverage = parseFloat(r.querySelector('.asset-leverage').value) || 1.0;
                if (ticker) assets.push({ ticker, weight, leverage });
            });
            if (assets.length > 0) steps.push({ startDate: date, assets });
        });
        const thresholdRaw = parseFloat(document.getElementById('rebalanceThreshold').value) || 0;
        return {
            initialCapital: parseFloat(document.getElementById('initialCapital').value),
            accumulating: document.getElementById('accumulating').checked,
            benchmarkTicker: document.getElementById('benchmarkTicker').value,
            rebalanceFrequency: document.getElementById('rebalanceFrequency').value,
            rebalanceThreshold: thresholdRaw > 0 ? (thresholdRaw > 1 ? thresholdRaw / 100 : thresholdRaw) : null,
            isRelativeThreshold: this.isRelativeThreshold,
            steps: steps.sort((a, b) => new Date(a.startDate) - new Date(b.startDate))
        };
    },

    async runBacktest() {
        this.setSyncState(true);
        try {
            const res = await fetch('/api/backtest/simulate', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(this.getPayload()) });
            this.lastData = await res.json();
            this.displayMetrics(this.lastData);
            this.updateChart();
        } catch (e) { alert('Simulation failed.'); } finally { this.setSyncState(false); }
    },

    async runMonteCarlo() {
        this.setSyncState(true);
        try {
            const res = await fetch('/api/backtest/monte-carlo?simulations=10000', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(this.getPayload()) });
            this.lastMcData = await res.json();
            document.getElementById('mcResults').classList.remove('hidden');
            this.displayMcMetrics(this.lastMcData);
            this.updateMcChart(this.lastMcData);
            document.getElementById('mcResults').scrollIntoView({ behavior: 'smooth' });
        } catch (e) { alert('Monte Carlo failed.'); } finally { this.setSyncState(false); }
    },

    displayMcMetrics(d) {
        if (this.mcView === 'cagr') {
            document.getElementById('mcMetricGrid').innerHTML = `
                ${this.mcMetric('P5 (Stress)', (d.p5Cagr*100).toFixed(2)+'%', 'text-rose-400')}
                ${this.mcMetric('P50 (Median)', (d.p50Cagr*100).toFixed(2)+'%', 'text-emerald-400')}
                ${this.mcMetric('P95 (Best)', (d.p95Cagr*100).toFixed(2)+'%', 'text-blue-400')}
                ${this.mcMetric('AVG CAGR', (d.meanCagr*100).toFixed(2)+'%', 'text-yellow-400')}
            `;
        } else {
            document.getElementById('mcMetricGrid').innerHTML = `
                ${this.mcMetric('P5 (Min DD)', (d.p5Drawdown*100).toFixed(2)+'%', 'text-blue-400')}
                ${this.mcMetric('P50 (Median DD)', (d.p50Drawdown*100).toFixed(2)+'%', 'text-emerald-400')}
                ${this.mcMetric('P95 (Worst DD)', (d.p95Drawdown*100).toFixed(2)+'%', 'text-rose-400')}
                ${this.mcMetric('AVG DD', (d.meanDrawdown*100).toFixed(2)+'%', 'text-slate-200')}
            `;
        }
    },

    mcMetric: (label, val, color) => `
        <div class="flex items-center justify-between border-b border-slate-800 pb-2">
            <span class="text-[9px] font-bold text-slate-500 uppercase">${label}</span>
            <span class="text-xs font-bold ${color}">${val}</span>
        </div>
    `,

    updateMcChart(d) {
        const ctx = document.getElementById('mcChart').getContext('2d');
        if (this.mcChart) this.mcChart.destroy();
        const data = this.mcView === 'cagr' ? d.cagrs : d.drawdowns;
        const sorted = [...data]; const bins = 40;
        const min = sorted[0], max = sorted[sorted.length-1], range = max - min, binSize = range / bins;
        const histogram = new Array(bins).fill(0);
        sorted.forEach(v => { const b = Math.min(bins - 1, Math.floor((v - min) / binSize)); histogram[b]++; });
        const labels = histogram.map((_, i) => (this.mcView === 'cagr' ? '' : '-') + (Math.round((min + i * binSize) * 100)) + '%');
        this.mcChart = new Chart(ctx, {
            type: 'bar', data: { labels, datasets: [{ data: histogram, backgroundColor: this.mcView==='cagr' ? 'rgba(167, 139, 250, 0.4)' : 'rgba(244, 114, 114, 0.4)', borderRadius: 4 }] },
            options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } }, scales: { x: { grid: { display: false }, ticks: { color: '#475569', font: { size: 8 } } }, y: { grid: { display: false }, ticks: { display: false } } } }
        });
    },

    exportCSV() {
        if (!this.lastData) return;
        let csv = 'Date,Value,Benchmark\n';
        this.lastData.timestamps.forEach((ts, idx) => { csv += `${new Date(ts * 1000).toISOString().split('T')[0]},${this.lastData.values[idx]},${this.lastData.benchmarkValues[idx]}\n`; });
        const blob = new Blob([csv], { type: 'text/csv' });
        const a = document.createElement('a'); a.href = window.URL.createObjectURL(blob); a.download = `backtest-${new Date().getTime()}.csv`; a.click();
    },

    toggleLog() { this.isLog = !this.isLog; this.updateChart(); },
    toggleReg() { this.isReg = !this.isReg; this.updateChart(); },

    displayMetrics(d) {
        const row = document.getElementById('metricsRow');
        if (!row) return;

        // Check if data is valid before displaying
        if (!d || d.totalReturn === undefined) {
            row.classList.add('opacity-0');
            row.innerHTML = ''; // Clear content if no data
            return;
        }

        row.classList.remove('opacity-0');
        row.innerHTML = `
            ${UI.metric('Return', (d.totalReturn || 0).toFixed(1)+'%', 'text-emerald-400')}
            ${UI.metric('CAGR', d.cagr.toFixed(1)+'%', 'text-yellow-400')}
            ${UI.metric('Drawdown', '-'+d.drawdown.toFixed(1)+'%', 'text-rose-400')}
            ${UI.metric('Sharpe', d.sharpeRatio.toFixed(2), 'text-blue-400')}
        `;
    },

    updateChart() {
        if (!this.lastData) return;
        const ctx = document.getElementById('mainChart').getContext('2d');
        if (this.chart) this.chart.destroy();
        const labels = this.lastData.timestamps.map(ts => new Date(ts * 1000).toLocaleDateString());
        let datasets = [];
        if (this.view === 'growth') {
            datasets.push({ label: 'Portfolio', data: this.lastData.values, borderColor: '#10b981', borderWidth: 2, pointRadius: 0, fill: true, backgroundColor: 'rgba(16, 185, 129, 0.05)' });
            datasets.push({ label: 'Benchmark', data: this.lastData.benchmarkValues, borderColor: 'rgba(255,255,255,0.1)', borderWidth: 1, pointRadius: 0 });
            if (this.isReg) {
                const r = this.calcReg(this.lastData.values);
                datasets.push({ label: 'Trend', data: r.trend, borderColor: 'rgba(255,255,255,0.2)', borderDash: [5,5], pointRadius: 0 });
            }
        } else {
            const tickers = Object.keys(this.lastData.distribution[0] || {});
            const colors = ['#10b981', '#3b82f6', '#8b5cf6', '#f59e0b', '#ef4444'];
            tickers.forEach((t, idx) => { datasets.push({ label: t, data: this.lastData.distribution.map(d => (d[t] || 0) * 100), fill: true, pointRadius: 0, backgroundColor: colors[idx % colors.length] + '99', stack: 'stack0' }); });
        }
        this.chart = new Chart(ctx, {
            type: 'line', data: { labels, datasets },
            options: {
                responsive: true, maintainAspectRatio: false, animation: { duration: 500 },
                plugins: { legend: { display: this.view==='dist', labels: {color:'#475569', font:{size:8, weight:'bold'}, boxWidth:8} } },
                scales: {
                    x: { grid: { display: false }, ticks: { color: '#475569', font: { size: 8 } } },
                    y: { type: (this.view==='growth' && this.isLog) ? 'logarithmic' : 'linear', stacked: this.view==='dist', grid: { color: 'rgba(255,255,255,0.02)' }, ticks: { color: '#475569', font: { size: 8 }, callback: v => this.view==='growth' ? '$'+v.toLocaleString() : v+'%' } }
                }
            }
        });
    },

    calcReg(v) {
        const n = v.length; const x = Array.from({length:n}, (_, i)=>i); const y = v.map(Math.log);
        let sX=0, sY=0, sXY=0, sXX=0; for(let i=0; i<n; i++) { sX+=x[i]; sY+=y[i]; sXY+=x[i]*y[i]; sXX+=x[i]*x[i]; }
        const slope = (n*sXY - sX*sY) / (n*sXX - sX*sX); // Corrected denominator
        const intercept = (sY - slope*sX) / n;
        const trend = []; for(let i=0; i<n; i++) { const lt = intercept + slope*i; trend.push(Math.exp(lt)); }
        return { trend };
    }
};