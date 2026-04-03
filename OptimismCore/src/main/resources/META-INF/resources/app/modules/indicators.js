// app/modules/indicators.js – Economic Indicators Module
import { UI } from '../../shared/common.js';
import { QuadrantModule } from './quadrant.js';

export const IndicatorUI = {
    getLayout(title, subtitle, strategyPath) {
        return `
            <div class="flex items-center justify-between mb-8">
                <div>
                    <h1 class="text-2xl font-bold text-white uppercase tracking-tight">${title}</h1>
                    <p class="text-[10px] text-emerald-500 font-bold uppercase tracking-[0.2em] mt-0.5">${subtitle}</p>
                </div>
                <div class="flex items-center gap-3">
                    <a href="${strategyPath}" class="px-5 py-2 rounded-lg text-[10px] font-black uppercase tracking-widest bg-emerald-600 text-black hover:bg-emerald-500 transition-all active:scale-95 shadow-lg shadow-emerald-500/20">
                        View Strategy
                    </a>
                </div>
            </div>
            <div id="indicator-content"></div>
        `;
    },

    calcReg(v) {
        if (!v || v.length < 2) return null;
        const n = v.length;
        const x = Array.from({length:n}, (_, i)=>i);
        const y = v.map(val => Math.log(Math.max(val, 0.0001)));
        let sX=0, sY=0, sXY=0, sXX=0;
        for(let i=0; i<n; i++) {
            sX+=x[i]; sY+=y[i]; sXY+=x[i]*y[i]; sXX+=x[i]*x[i];
        }
        const slope = (n*sXY - sX*sY) / (n*sXX - sX*sX);
        const intercept = (sY - slope*sX) / n;
        const trend = [];
        let sumSqResiduals = 0;
        for(let i=0; i<n; i++) {
            const pred = intercept + slope * i;
            sumSqResiduals += Math.pow(y[i] - pred, 2);
        }
        const stdDev = Math.sqrt(sumSqResiduals / n);
        for(let i=0; i<n; i++) {
            const lt = intercept + slope*i;
            trend.push({
                val: Math.exp(lt),
                upper: Math.exp(lt + 2 * stdDev),
                lower: Math.exp(lt - 2 * stdDev)
            });
        }
        return trend;
    },

    calcSMA(data, period) {
        let results = [];
        for (let i = 0; i < data.length; i++) {
            if (i < period - 1) {
                results.push(null);
            } else {
                let sum = 0;
                for (let j = 0; j < period; j++) {
                    sum += data[i - j];
                }
                results.push(sum / period);
            }
        }
        return results;
    }
};

export const ThreeYieldIndicatorModule = {
    chart: null, isLog: false, isReg: true, data: null,

    async init() {
        const root = document.getElementById('app-content');
        root.innerHTML = IndicatorUI.getLayout('Three-Yield Indicator', 'Macro Yield Analysis', '/strategy/threeyield');

        const content = document.getElementById('indicator-content');
        content.innerHTML = `
            <div class="bg-slate-900 border border-slate-700 rounded-xl p-8 text-center shadow-lg mb-8">
                <h2 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Current Regime</h2>
                <div id="actionText" class="text-4xl font-black text-white mb-2 uppercase tracking-tight">—</div>
                <div id="signalBadge" class="text-[10px] font-bold uppercase tracking-widest mb-6">Synchronizing...</div>
                <div class="flex justify-center gap-8 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                    <div>Real 20Y: <span id="real20y" class="text-emerald-500 ml-1">--</span></div>
                    <div>10Y-2Y: <span id="spread" class="text-blue-500 ml-1">--</span></div>
                    <div>Inf Prem: <span id="inflation" class="text-rose-500 ml-1">--</span></div>
                </div>
            </div>
            <div id="macroSection" class="bg-slate-900 border border-slate-700 rounded-xl p-6 flex flex-col shadow-lg min-h-[500px]">
                <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Macro Indicators</h3>
                <div class="flex-1 relative"><canvas id="yieldChart"></canvas></div>
            </div>
        `;
        await this.fetchData();
    },

    async fetchData() {
        const res = await fetch('/api/indicators/three-yield?smoothing=5');
        this.data = await res.json();
        this.renderChart();
    },

    renderChart() {
        const d = this.data;
        if (!d) return;

        if (d.current) {
            document.getElementById('actionText').innerText = d.current.signal;
            const badge = document.getElementById('signalBadge');
            badge.innerText = `Signal: ${d.current.signal.toUpperCase()}`;

            const signalColorMap = {
                'GOLD': 'text-yellow-500',
                'BONDS': 'text-emerald-500',
                'EQUITIES': 'text-blue-500'
            };
            const signalColor = signalColorMap[d.current.signal] || 'text-slate-500';
            badge.className = `text-[10px] font-bold uppercase tracking-widest mb-6 ${signalColor}`;

            document.getElementById('real20y').innerText = d.current.realYield.toFixed(2)+'%';
            document.getElementById('spread').innerText = d.current.yieldCurve.toFixed(2)+'%';
            document.getElementById('inflation').innerText = d.current.inflationExpectation.toFixed(2)+'%';
        }

        const ctxY = document.getElementById('yieldChart').getContext('2d');
        if (this.chart) this.chart.destroy();

        const labels = d.history.map(p => new Date(p.date).toLocaleDateString());
        const datasets = [
            { label:'Inf Prem', data:d.history.map(p=>p.inflationExpectation), borderColor:'#ef4444', borderWidth:1.5, pointRadius:0, tension:0.3 },
            { label:'Real 20Y', data:d.history.map(p=>p.realYield), borderColor:'#10b981', borderWidth:1.5, pointRadius:0, tension:0.3 },
            { label:'10Y-2Y', data:d.history.map(p=>p.yieldCurve), borderColor:'#3b82f6', borderWidth:1.5, pointRadius:0, tension:0.3 }
        ];

        const smaInf = IndicatorUI.calcSMA(d.history.map(p=>p.inflationExpectation), 21);
        const smaReal = IndicatorUI.calcSMA(d.history.map(p=>p.realYield), 21);
        const smaSpread = IndicatorUI.calcSMA(d.history.map(p=>p.yieldCurve), 21);

        datasets.push({ label:'Inf SMA', data:smaInf, borderColor:'rgba(239, 68, 68, 0.4)', borderWidth:1, pointRadius:0, tension:0.2 });
        datasets.push({ label:'Real SMA', data:smaReal, borderColor:'rgba(16, 185, 129, 0.4)', borderWidth:1, pointRadius:0, tension:0.2 });
        datasets.push({ label:'Spread SMA', data:smaSpread, borderColor:'rgba(59, 130, 246, 0.4)', borderWidth:1, pointRadius:0, tension:0.2 });

        if (this.isReg) {
             const regInf = IndicatorUI.calcReg(d.history.map(p=>p.inflationExpectation));
             if (regInf) datasets.push({ label:'Inf Trend', data:regInf.map(r=>r.val), borderColor:'rgba(239, 68, 68, 0.3)', borderDash:[5,5], borderWidth:1, pointRadius:0 });
        }

        this.chart = new Chart(ctxY, {
            type: 'line', data: { labels, datasets },
            options: {
                responsive:true, maintainAspectRatio:false, animation:false,
                plugins:{legend:{labels:{color:'#475569',font:{size:8},boxWidth:10}}},
                scales:{
                    x:{grid:{display:false},ticks:{color:'#475569',font:{size:8}}},
                    y:{type: this.isLog ? 'logarithmic' : 'linear', grid:{color:'rgba(255,255,255,0.02)'},ticks:{color:'#475569',font:{size:8}}}
                }
            }
        });
    }
};

export const QuadrantIndicatorModule = {
    portfolioChart: null, // To hold the Chart.js instance for the doughnut chart

    async init() {
        const root = document.getElementById('app-content');
        root.innerHTML = IndicatorUI.getLayout('Quadrant', 'Economic Regime Signal', '/strategy/quadrant');

        const content = document.getElementById('indicator-content');
        content.innerHTML = `
            <div class="grid grid-cols-1 lg:grid-cols-4 gap-6 pb-12">
                <div class="col-span-3">
                    <div id="quadrant-wrapper-main" class="bg-slate-900 border border-slate-700 rounded-xl p-6 flex flex-col shadow-lg min-h-[500px]"></div>
                </div>
                <div class="col-span-1">
                    <div id="quadrant-wrapper-side" class="bg-slate-900 border border-slate-700 rounded-xl p-6 flex flex-col justify-between shadow-lg min-h-[500px]">
                        <div>
                            <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Portfolio Summary</h3>
                            <div class="mb-6 space-y-2 border-b border-slate-800 pb-4">
                                <div class="flex justify-between items-center text-sm">
                                    <span class="text-slate-400">Total Value:</span>
                                    <span class="font-bold text-white text-base">$1,234,567.89</span>
                                </div>
                                <div class="flex justify-between items-center text-sm">
                                    <span class="text-slate-400">Daily Change:</span>
                                    <span class="font-bold text-emerald-500 text-base">+1.25% ($15,000)</span>
                                </div>
                                <div class="flex justify-between items-center text-sm">
                                    <span class="text-slate-400">Total Allocation:</span>
                                    <span class="font-bold text-white">100%</span>
                                </div>
                            </div>

                            <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Current Portfolio Allocation</h3>
                            <div class="relative h-48 mb-6">
                                <canvas id="portfolioAllocationChart"></canvas>
                                <div id="portfolio-center-text" class="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
                                    <span class="text-xl font-black text-white">100%</span>
                                    <span class="text-[9px] font-bold text-slate-500 uppercase tracking-widest">Allocated</span>
                                </div>
                            </div>
                            <div id="portfolio-details" class="text-sm">
                                <!-- Allocation details will be rendered here -->
                            </div>
                        </div>
                        <button class="mt-6 w-full px-4 py-2 rounded-md text-[10px] font-black uppercase tracking-widest bg-slate-800 text-emerald-500 hover:bg-slate-700 transition-all active:scale-95">
                            Manage Portfolio
                        </button>
                    </div>
                </div>
            </div>
        `;

        const mainDiv = document.getElementById('quadrant-wrapper-main');
        const realGet = document.getElementById;
        document.getElementById = (id) => (id === 'app-content') ? mainDiv : realGet.call(document, id);

        await QuadrantModule.init();

        document.getElementById = realGet;

        const header = mainDiv.querySelector('div:first-child');
        if (header && (header.innerHTML.includes('Macro Quadrant') || header.innerHTML.includes('Gavekal Matrix') || header.innerHTML.includes('Quadrant'))) header.remove();

        this.renderPortfolioAllocation(); // Render the new doughnut chart
    },

    renderPortfolioAllocation() {
        const ctx = document.getElementById('portfolioAllocationChart').getContext('2d');
        if (this.portfolioChart) {
            this.portfolioChart.destroy();
        }

        const allocationData = [
            { label: 'Equities', value: 40, color: '#3b82f6', amount: 493827.15, change: 0.85 }, // Blue
            { label: 'Bonds', value: 30, color: '#10b981', amount: 370370.37, change: -0.12 },    // Emerald
            { label: 'Gold', value: 20, color: '#eab308', amount: 246913.58, change: 1.50 },     // Amber
            { label: 'Cash', value: 10, color: '#64748b', amount: 123456.79, change: 0.00 }      // Slate
        ];

        const labels = allocationData.map(item => item.label);
        const dataValues = allocationData.map(item => item.value);
        const backgroundColors = allocationData.map(item => item.color);

        const data = {
            labels: labels,
            datasets: [{
                data: dataValues,
                backgroundColor: backgroundColors,
                borderColor: '#0f172a', // Dark background color for borders
                borderWidth: 2, // Subtle border between segments
                hoverOffset: 8, // Slightly larger hover effect
            }]
        };

        this.portfolioChart = new Chart(ctx, {
            type: 'doughnut',
            data: data,
            options: {
                responsive: true,
                maintainAspectRatio: false,
                cutout: '70%', // Make it a doughnut chart
                plugins: {
                    legend: {
                        display: false, // Hide default legend, we'll create a custom one
                    },
                    tooltip: {
                        backgroundColor: '#0f172a', // bg-slate-900
                        titleColor: '#f8fafc', // text-slate-50
                        bodyColor: '#cbd5e1', // text-slate-300
                        borderColor: '#334155', // border-slate-700
                        borderWidth: 1,
                        cornerRadius: 6,
                        padding: 10,
                        displayColors: true,
                        callbacks: {
                            label: function(context) {
                                let label = context.label || '';
                                if (label) {
                                    label += ': ';
                                }
                                if (context.parsed !== null) {
                                    label += context.parsed + '%';
                                }
                                return label;
                            }
                        }
                    }
                },
                animation: {
                    animateRotate: true,
                    animateScale: true,
                    duration: 1000, // Smooth animation duration
                    easing: 'easeOutQuart'
                }
            }
        });

        // Populate portfolio details list
        const portfolioDetailsEl = document.getElementById('portfolio-details');
        portfolioDetailsEl.innerHTML = `
            <div class="grid grid-cols-10 text-[9px] font-bold text-slate-500 uppercase tracking-widest pb-2 border-b border-slate-800 mb-2">
                <span class="col-span-4">Asset</span>
                <span class="col-span-2 text-right">Alloc.</span>
                <span class="col-span-2 text-right">Value</span>
                <span class="col-span-2 text-right">Change</span>
            </div>
            <div id="portfolio-items" class="space-y-1"></div>
        `; // Clear previous content and add header and container for items

        const portfolioItemsContainer = document.getElementById('portfolio-items');

        allocationData.forEach(item => {
            const detailItem = document.createElement('div');
            detailItem.className = 'grid grid-cols-10 items-center py-1 hover:bg-slate-800 rounded-md px-2 -mx-2 transition-colors duration-200 cursor-pointer'; // Added hover effect
            detailItem.innerHTML = `
                <div class="col-span-4 flex items-center gap-2">
                    <span class="w-2 h-2 rounded-full" style="background-color: ${item.color};"></span>
                    <span class="text-slate-300 font-medium">${item.label}</span>
                </div>
                <span class="col-span-2 text-right text-white font-bold">${item.value}%</span>
                <span class="col-span-2 text-right text-[10px] text-slate-400">$${item.amount.toLocaleString(undefined, {minimumFractionDigits: 2, maximumFractionDigits: 2})}</span>
                <span class="col-span-2 text-right text-[10px] ${item.change >= 0 ? 'text-emerald-500' : 'text-rose-500'}">
                    ${item.change > 0 ? '▲' : (item.change < 0 ? '▼' : '')} ${item.change >= 0 ? '+' : ''}${item.change.toFixed(2)}%
                </span>
            `;
            portfolioItemsContainer.appendChild(detailItem);
        });
    }
};

export const RatioIndicatorModule = {
    charts: {}, isLog: true, isReg: true, dataStore: {},

    async init() {
        const root = document.getElementById('app-content');
        root.innerHTML = IndicatorUI.getLayout('Ratio Indicators', 'Market Relative Analysis', '/home');

        const content = document.getElementById('indicator-content');
        content.innerHTML = `
            <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 pb-12">
                ${this.renderChartContainer('goldOilChart', 'Gold / Oil Ratio')}
                ${this.renderChartContainer('vtiGoldChart', 'VTI / Gold Ratio')}
                ${this.renderChartContainer('vtiOilChart', 'VTI / Oil Ratio')}
                ${this.renderChartContainer('vixChart', 'VIX Index')}
            </div>
        `;

        await Promise.all([
            this.fetchData('/api/indicators/ratios/gold-oil', 'goldOilChart', '#eab308'),
            this.fetchData('/api/indicators/ratios/vti-gold', 'vtiGoldChart', '#3b82f6'),
            this.fetchData('/api/indicators/ratios/vti-oil', 'vtiOilChart', '#10b981'),
            this.fetchData('/api/indicators/ratios/vix', 'vixChart', '#ef4444')
        ]);
    },

    renderChartContainer(id, title) {
        return `
            <div class="bg-slate-900 border border-slate-700 rounded-xl p-6 flex flex-col shadow-lg min-h-[400px]">
                <div class="flex justify-between items-center mb-4">
                    <div>
                        <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest">${title}</h3>
                        <div id="${id}-sma" class="text-[9px] text-slate-400 font-bold uppercase mt-0.5">SMA (21M): --</div>
                    </div>
                    <div id="${id}-current" class="text-xs font-black text-white">--</div>
                </div>
                <div class="flex-1 relative">
                    <canvas id="${id}"></canvas>
                </div>
            </div>
        `;
    },

    async fetchData(url, chartId, color) {
        try {
            const res = await fetch(url);
            const data = await res.json();
            this.dataStore[chartId] = { data, color };
            this.renderChart(chartId);
        } catch (err) { console.error(err); }
    },

    renderChart(chartId) {
        const { data, color } = this.dataStore[chartId];
        if (!data || data.length === 0) return;

        const current = data[0];
        document.getElementById(`${chartId}-current`).innerText = current.ratioValue.toFixed(2);

        // Use 21-period SMA for display
        const history = [...data].reverse();
        const smaValues = IndicatorUI.calcSMA(history.map(p => p.ratioValue), 21);
        const lastSma = smaValues[smaValues.length - 1];
        document.getElementById(`${chartId}-sma`).innerText = `SMA (21M): ${lastSma ? lastSma.toFixed(2) : '--'}`;

        if (current.change !== 0) {
            const changeEl = document.createElement('span');
            changeEl.className = `ml-2 ${current.change >= 0 ? 'text-emerald-500' : 'text-rose-500'}`;
            changeEl.innerText = `${current.change >= 0 ? '+' : ''}${current.change.toFixed(2)}%`;
            document.getElementById(`${chartId}-current`).appendChild(changeEl);
        }

        const ctx = document.getElementById(chartId).getContext('2d');
        const labels = history.map(p => new Date(p.date).toLocaleDateString(undefined, { year: 'numeric', month: 'short' }));

        const datasets = [
            {
                label: 'Value',
                data: history.map(p => p.ratioValue),
                borderColor: color,
                borderWidth: 2,
                pointRadius: 0,
                tension: 0.2,
                fill: true,
                backgroundColor: color + '10' // Use the base color with 10% opacity
            },
            {
                label: '21M SMA',
                data: smaValues,
                borderColor: 'rgba(255,255,255,0.7)',
                borderWidth: 1.5,
                borderDash: [3, 3],
                pointRadius: 0,
                tension: 0.2
            }
        ];

        if (this.isReg) {
            const reg = IndicatorUI.calcReg(history.map(p => p.ratioValue));
            if (reg) datasets.push({ label: 'Trend', data: reg.map(r => r.val), borderColor: 'rgba(255,255,255,0.3)', borderDash: [5, 5], borderWidth: 1, pointRadius: 0 });
        }

        if (this.charts[chartId]) this.charts[chartId].destroy();

        this.charts[chartId] = new Chart(ctx, {
            type: 'line',
            data: { labels, datasets },
            options: {
                responsive: true, maintainAspectRatio: false, animation: false,
                interaction: { intersect: false, mode: 'index' },
                plugins: {
                    legend: {
                        display: true, // Re-enabled legend for professionalism
                        position: 'bottom', // Position legend at the bottom
                        labels: {
                            color: '#94a3b8', // text-slate-400 for legend labels
                            font: { size: 10 },
                            boxWidth: 10,
                            padding: 10
                        }
                    },
                    tooltip: { backgroundColor: '#0f172a', titleFont: { size: 10 }, bodyFont: { size: 10 }, borderWidth: 1, borderColor: '#334155' }
                },
                scales: {
                    x: { grid: { display: false }, ticks: { color: '#475569', font: { size: 8 }, maxRotation: 0, autoSkip: true, maxTicksLimit: 8 } },
                    y: { type: this.isLog ? 'logarithmic' : 'linear', grid: { color: 'rgba(255,255,255,0.03)' }, ticks: { color: '#475569', font: { size: 8 } } }
                }
            }
        });
    }
};
