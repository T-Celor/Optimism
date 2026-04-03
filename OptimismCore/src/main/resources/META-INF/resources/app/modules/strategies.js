// app/modules/strategies.js – Unified Strategy Module Engine
import { UI } from '../../shared/common.js';

// ─────────────────────────────────────────────────────────────────────────────
// CONSTANTS
// ─────────────────────────────────────────────────────────────────────────────

/** Centralised hex palette – reference by key, never inline */
const AssetColors = {
    EQUITIES:    '#3b82f6',
    BONDS:       '#10b981',
    GOLD:        '#eab308',
    CASH:        '#64748b',
    INFLATION:   '#ef4444',
    SPREAD:      '#3b82f6',
    REAL_YIELD:  '#10b981',
    PURPLE:      '#a855f7',
    RED_ACCENT:  '#ef4444',
    YELLOW_ACCENT:'#facc15',
    ORANGE:      '#f97316',
};

/**
 * Strategies whose indicator page exists.
 * Add a new entry here when a new strategy gets a dedicated indicator.
 */
const INDICATOR_STRATEGIES = new Set(['threeyield', 'quadrant', 'trendtimed', 'macroregime']);

/**
 * Strategies that expose a leverage selector.
 * Drives both the template column count and the controls render path.
 */
const LEVERAGE_STRATEGIES = new Set(['almat100', 'barbell', 'trendtimed', 'almat100-btcsim']);

// ─────────────────────────────────────────────────────────────────────────────
// STRATEGY UI HELPERS
// ─────────────────────────────────────────────────────────────────────────────

const StrategyUI = {

    // ── Asset registry ────────────────────────────────────────────────────────
    assetMap: {
        'GLDSIM':  { name: 'Gold',                      color: 'INFLATION'   },
        'GOLD':    { name: 'Gold',                      color: 'GOLD'        },
        'TLTSIM':  { name: 'Long-Term US Bond',         color: 'REAL_YIELD'  },
        'QQQSIM':  { name: 'Nasdaq',                    color: 'EQUITIES'    },
        'SHYSIM':  { name: 'Short-Term US Bond',        color: 'CASH'        },
        'SHY':     { name: 'Short-Term US Bond',        color: 'CASH'        },
        'KMLMSIM': { name: 'Managed Fund (Trend)',      color: 'BONDS'       },
        'KMLM':    { name: 'Managed Fund (Trend)',      color: 'BONDS'       },
        'TMFSIM':  { name: '3× Long-Term US Bond',      color: 'RED_ACCENT'  },
        'TMF':     { name: '3× Long-Term US Bond',      color: 'RED_ACCENT'  },
        'TQQQSIM': { name: '3× Nasdaq',                 color: 'EQUITIES'    },
        'TQQQ':    { name: '3× Nasdaq',                 color: 'EQUITIES'    },
        'SBRSIM':  { name: 'Energy / Royalty',          color: 'PURPLE'      },
        'SBR':     { name: 'Energy / Royalty',          color: 'PURPLE'      },
        'CASH':    { name: 'Liquidity',                 color: 'CASH'        },
        'SPY':     { name: 'S&P500',                    color: 'EQUITIES'    },
        'GLD':     { name: 'Gold',                      color: 'GOLD'        },
        'OIL':     { name: 'Oil',                       color: 'INFLATION'   },
        'VTISIM':  { name: 'S&P500',                    color: 'EQUITIES'    },
        'XLKSIM':  { name: 'Technology (XLK)',          color: 'EQUITIES'    },
        'XLVSIM':  { name: 'Health Care (XLV)',         color: 'EQUITIES'    },
        'XLPSIM':  { name: 'Consumer Staples (XLP)',    color: 'EQUITIES'    },
        'TECL':    { name: '3× Tech',                   color: 'EQUITIES'    },
        'UPRO':    { name: '3× S&P',                    color: 'EQUITIES'    },
        'SQQQ':    { name: 'Short Tech',                color: 'INFLATION'   },
        'TLT':     { name: 'Long-Term US Bond',         color: 'BONDS'       },
        'UVXY':    { name: '2× VIX',                    color: 'INFLATION'   },
        'BTCSIM':  { name: 'Bitcoin',                   color: 'ORANGE'      },
    },

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Strip "SIM" suffix for human-readable display */
    getTickerDisplayName: ticker => ticker ? ticker.replace('SIM', '') : '',

    /** Resolve a hex color from an asset ticker, falling back to CASH */
    colorForTicker(ticker) {
        const key = (this.assetMap[ticker]?.color) ?? 'CASH';
        return AssetColors[key] ?? AssetColors.CASH;
    },

    /** Format a unix-second timestamp to locale date string */
    fmtDate: ts => new Date(ts * 1000).toLocaleDateString(),

    // ── Custom Chart.js plugin: center text for doughnut ─────────────────────
    centerTextPlugin: {
        id: 'centerText',
        beforeDraw(chart) {
            const cfg = chart.config.options.plugins.centerText;
            if (!cfg?.display) return;
            const { ctx, chartArea: { left, top, right, bottom } } = chart;
            ctx.save();
            ctx.font        = cfg.font  ?? 'bold 20px system-ui, sans-serif';
            ctx.fillStyle   = cfg.color ?? '#e2e8f0';
            ctx.textAlign   = 'center';
            ctx.textBaseline = 'middle';
            ctx.fillText(cfg.text, (left + right) / 2, (top + bottom) / 2);
            ctx.restore();
        },
    },

    // ── Pillar card ───────────────────────────────────────────────────────────
    pillar(name, ticker, colorKey) {
        const hex    = AssetColors[colorKey] ?? AssetColors.CASH;
        const border = `${hex}20`;
        return `
            <div class="p-5 bg-slate-950 border rounded-xl transition-all hover:scale-[1.02] pillar-card overflow-hidden"
                 style="border-color:${border};">
                <div class="text-[9px] font-black uppercase tracking-[0.2em] mb-1 truncate" style="color:${hex};">${name}</div>
                <div class="text-xl font-bold text-white truncate">${this.getTickerDisplayName(ticker)}</div>
            </div>`;
    },

    renderPillars(elId, d) {
        const row = document.getElementById(elId);
        if (!row || !d?.distribution?.length) return;
        const latest  = d.distribution.at(-1);
        const tickers = Object.keys(latest)
            .filter(k => k !== 'timestamp')
            .sort((a, b) => latest[b] - latest[a]);
        row.innerHTML = tickers.map(t => {
            const info = this.assetMap[t] ?? { name: t, color: 'CASH' };
            return this.pillar(info.name, t, info.color);
        }).join('');
    },

    // ── Performance metrics strip ─────────────────────────────────────────────
    renderMetrics(elId, d) {
        const row = document.getElementById(elId);
        if (!row) return;
        if (!d) {
            const skeleton = `<div class="h-6 bg-slate-800 rounded w-16 animate-pulse"></div>`;
            row.innerHTML = Array(4).fill(UI.metric('…', skeleton, 'text-slate-700')).join('');
            return;
        }
        const fmt1 = n => (+(n) || 0).toFixed(1);
        const fmt2 = n => (+(n) || 0).toFixed(2);
        row.innerHTML = `
            ${UI.metric('Return',   fmt1(d.totalReturn) + '%',       'text-emerald-400')}
            ${UI.metric('CAGR',     fmt1(d.cagr)        + '%',       'text-yellow-400')}
            ${UI.metric('Drawdown', '-' + fmt1(d.drawdown) + '%',    'text-rose-400')}
            ${UI.metric('Sharpe',   fmt2(d.sharpeRatio),             'text-blue-400')}
        `;
    },

    // ── Overlay loader ────────────────────────────────────────────────────────
    /**
     * @param {boolean} loading
     * @param {boolean} isUpdateOnly  When true, skip pillar / explanation areas
     */
    setSyncState(loading, isUpdateOnly = false) {
        const full    = ['pillarArea', 'metricsArea', 'chartArea', 'mcMetricsArea',
                         'mcChartArea', 'journalArea', 'currentAllocationPieChartContainer',
                         'macroHistoryArea'];
        const partial = ['metricsArea', 'chartArea', 'mcMetricsArea', 'mcChartArea',
                         'journalArea', 'currentAllocationPieChartContainer', 'macroHistoryArea'];
        const targets = isUpdateOnly ? partial : full;

        targets.forEach(id => {
            const el = document.getElementById(id);
            if (!el) return;
            let loader = el.querySelector('.sync-loader');
            if (loading) {
                if (!loader) {
                    loader = document.createElement('div');
                    loader.className =
                        'sync-loader absolute inset-0 flex items-center justify-center ' +
                        'bg-slate-900/90 z-50 rounded-xl border border-emerald-500/10 backdrop-blur-[1px]';
                    loader.innerHTML = `
                        <div class="flex flex-col items-center gap-2">
                            <div class="w-5 h-5 border-2 border-emerald-500 border-t-transparent rounded-full animate-spin"></div>
                            <span class="text-[8px] font-bold text-emerald-500 uppercase tracking-widest">SYNC</span>
                        </div>`;
                    el.classList.add('relative');
                    el.appendChild(loader);
                }
                loader.classList.remove('hidden');
            } else {
                loader?.classList.add('hidden');
            }
        });

        document.getElementById('signalBadge')
            ?.classList[loading ? 'add' : 'remove']('animate-pulse');
    },

    // ── Charts ────────────────────────────────────────────────────────────────

    /** Shared axis/scale factory – keeps chart config DRY */
    _baseChartOptions({ isLog = false, stacked = false, yCallback = null } = {}) {
        return {
            responsive: true,
            maintainAspectRatio: false,
            animation: false,
            plugins: { legend: { display: false } },
            scales: {
                x: {
                    grid: { display: false },
                    ticks: { color: '#475569', font: { size: 8 } },
                },
                y: {
                    type: isLog ? 'logarithmic' : 'linear',
                    stacked,
                    min: stacked ? 0 : undefined,
                    max: stacked ? 100 : undefined,
                    grid: { color: 'rgba(255,255,255,0.02)' },
                    ticks: {
                        color: '#475569',
                        font: { size: 8 },
                        callback: yCallback ?? (v => '$' + v.toLocaleString()),
                    },
                },
            },
        };
    },

    renderEquityChart(ctx, d, isLog, isReg, chartObj) {
        if (chartObj) chartObj.destroy();
        if (!d?.timestamps?.length) return null;

        const labels   = d.timestamps.map(this.fmtDate);
        const datasets = [
            {
                label: 'Strategy',
                data: d.values,
                borderColor: AssetColors.REAL_YIELD,
                borderWidth: 2,
                pointRadius: 0,
                fill: true,
                backgroundColor: `${AssetColors.REAL_YIELD}0D`,
            },
            {
                label: 'Benchmark',
                data: d.benchmarkValues,
                borderColor: 'rgba(255,255,255,0.1)',
                borderWidth: 1,
                pointRadius: 0,
            },
        ];

        if (isReg) {
            const r = this.calcReg(d.values);
            datasets.push(
                { label: 'Trend',     data: r.trend, borderColor: 'rgba(255,255,255,0.3)', borderDash: [5, 5], borderWidth: 1, pointRadius: 0 },
                { label: 'Lower Std', data: r.lower, borderColor: 'transparent', pointRadius: 0, fill: false },
                { label: 'Upper Std', data: r.upper, borderColor: 'transparent', pointRadius: 0, fill: '-1', backgroundColor: 'rgba(255,255,255,0.03)' },
            );
        }

        return new Chart(ctx, {
            type: 'line',
            data: { labels, datasets },
            options: this._baseChartOptions({ isLog }),
        });
    },

    renderAllocationChart(ctx, d, chartObj) {
        if (chartObj) chartObj.destroy();
        if (!d?.distribution?.length) return null;

        const tickers = Object.keys(d.distribution[0] || {}).filter(k => k !== 'timestamp');
        const labels  = d.timestamps.map(this.fmtDate);

        const datasets = tickers.map(t => ({
            label: t,
            data: d.distribution.map(h => (h[t] || 0) * 100),
            fill: true,
            pointRadius: 0,
            backgroundColor: `${this.colorForTicker(t)}99`,
            stack: 'stack0',
        }));

        return new Chart(ctx, {
            type: 'line',
            data: { labels, datasets },
            options: {
                ...this._baseChartOptions({ stacked: true, yCallback: v => v + '%' }),
                plugins: {
                    legend: {
                        labels: { color: '#475569', font: { size: 8, weight: 'bold' }, boxWidth: 8 },
                    },
                },
            },
        });
    },

    renderCurrentAllocationPieChart(ctx, d, chartObj) {
        if (chartObj) chartObj.destroy();
        if (!d?.distribution?.length) return null;

        const latest = d.distribution.at(-1);
        const labels = [], data = [], backgroundColors = [], borderColors = [];

        for (const [ticker, raw] of Object.entries(latest)) {
            if (ticker === 'timestamp') continue;
            const pct = raw * 100;
            if (pct <= 0) continue;
            const info = this.assetMap[ticker] ?? { name: ticker, color: 'CASH' };
            labels.push(info.name);
            data.push(pct);
            backgroundColors.push(this.colorForTicker(ticker));
            borderColors.push('#0f172a');
        }

        return new Chart(ctx, {
            type: 'doughnut',
            data: { labels, datasets: [{ data, backgroundColor: backgroundColors, borderColor: borderColors, borderWidth: 1, hoverOffset: 8, borderAlign: 'inner' }] },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                animation: { animateRotate: true, animateScale: true },
                cutout: '70%',
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        callbacks: { label: ctx => `${ctx.label}: ${ctx.parsed.toFixed(1)}%` },
                        backgroundColor: 'rgba(30,41,59,0.9)',
                        titleColor: '#e2e8f0',
                        bodyColor: '#e2e8f0',
                        borderColor: '#334155',
                        borderWidth: 1,
                    },
                    centerText: {
                        display: true,
                        text: '',
                        font: 'bold 20px system-ui, sans-serif',
                        color: '#ffffff',
                    },
                },
            },
            plugins: [this.centerTextPlugin],
        });
    },

    // ── Macro history sparklines ──────────────────────────────────────────────
    /**
     * Renders the macroHistory data (from BacktestResponseDTO) as small
     * stacked-area sparklines, one per macro indicator key.
     */
    renderMacroHistory(elId, d) {
        const el = document.getElementById(elId);
        if (!el || !d?.macroHistory?.length || !d?.timestamps?.length) {
            if (el) el.innerHTML = '<p class="text-[9px] text-slate-600 text-center py-4">No macro data available.</p>';
            return;
        }

        const keys    = Object.keys(d.macroHistory[0] ?? {}).filter(k => k !== 'timestamp');
        const labels  = d.timestamps.map(this.fmtDate);

        // Build one mini-chart per key
        el.innerHTML = `
            <div class="grid grid-cols-2 md:grid-cols-3 gap-4">
                ${keys.map(k => `
                    <div class="bg-slate-950 rounded-xl p-3 border border-slate-800">
                        <div class="text-[8px] font-black uppercase tracking-widest text-slate-500 mb-2">${k}</div>
                        <div class="relative h-20">
                            <canvas id="macro-chart-${k}"></canvas>
                        </div>
                    </div>`).join('')}
            </div>`;

        keys.forEach(k => {
            const canvas = document.getElementById(`macro-chart-${k}`);
            if (!canvas) return;
            const values = d.macroHistory.map(h => h[k] ?? null);
            const color  = AssetColors.REAL_YIELD;
            new Chart(canvas.getContext('2d'), {
                type: 'line',
                data: {
                    labels,
                    datasets: [{
                        data: values,
                        borderColor: color,
                        borderWidth: 1.5,
                        pointRadius: 0,
                        fill: true,
                        backgroundColor: `${color}15`,
                        spanGaps: true,
                    }],
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    animation: false,
                    plugins: { legend: { display: false }, tooltip: { enabled: false } },
                    scales: {
                        x: { display: false },
                        y: { display: false, grid: { display: false } },
                    },
                },
            });
        });
    },

    // ── Regression helper ─────────────────────────────────────────────────────
    calcReg(v) {
        const n = v.length;
        const x = Array.from({ length: n }, (_, i) => i);
        const y = v.map(Math.log);
        let sX = 0, sY = 0, sXY = 0, sXX = 0;
        for (let i = 0; i < n; i++) { sX += x[i]; sY += y[i]; sXY += x[i] * y[i]; sXX += x[i] * x[i]; }
        const slope     = (n * sXY - sX * sY) / (n * sXX - sX * sX);
        const intercept = (sY - slope * sX) / n;
        let sumSq = 0;
        for (let i = 0; i < n; i++) sumSq += (y[i] - (intercept + slope * i)) ** 2;
        const std = Math.sqrt(sumSq / n);
        const trend = [], upper = [], lower = [];
        for (let i = 0; i < n; i++) {
            const lt = intercept + slope * i;
            trend.push(Math.exp(lt));
            upper.push(Math.exp(lt + 2 * std));
            lower.push(Math.exp(lt - 2 * std));
        }
        return { trend, upper, lower };
    },

    // ── Rotation / rebalance journal grid ─────────────────────────────────────
    renderRotationGrid(elId, rotations) {
        const el = document.getElementById(elId);
        if (!el) return;
        el.innerHTML = '';
        agGrid.createGrid(el, {
            rowData: [...(rotations ?? [])].reverse(),
            columnDefs: [
                { field: 'date',    headerName: 'Date',           flex: 1, cellClass: 'text-[10px]' },
                { field: 'reason',  headerName: 'Trigger',        flex: 1, cellClass: 'font-bold uppercase text-[10px] text-emerald-500' },
                { field: 'details', headerName: 'Details',        flex: 2, cellClass: 'text-[10px] text-slate-400 font-medium' },
                { field: 'value',   headerName: 'Portfolio Value', flex: 1, valueFormatter: p => '$' + Math.round(p.value).toLocaleString(), cellClass: 'text-right font-bold text-[10px]' },
            ],
            defaultColDef: { sortable: true, filter: true, headerClass: 'text-[9px] font-bold uppercase text-slate-500' },
        });
    },

    // ── Monte Carlo ───────────────────────────────────────────────────────────
    renderMonteCarlo(d, mcView = 'cagr', module) {
        if (!d?.monteCarlo) return;
        const raw    = mcView === 'cagr' ? d.monteCarlo.cagrs : d.monteCarlo.drawdowns;
        const ctx    = document.getElementById('mcChart')?.getContext('2d');
        if (!ctx) return;
        if (module.mcChartObj) module.mcChartObj.destroy();

        const sorted  = [...raw].sort((a, b) => a - b);
        const BINS    = 40;
        const min     = sorted[0], max = sorted.at(-1), range = max - min, binSize = range / BINS;
        const hist    = new Array(BINS).fill(0);
        sorted.forEach(v => { const b = Math.min(BINS - 1, Math.floor((v - min) / binSize)); hist[b]++; });
        const sign    = mcView === 'cagr' ? '' : '-';
        const barColor = mcView === 'cagr' ? `${AssetColors.PURPLE}70` : `${AssetColors.INFLATION}70`;

        module.mcChartObj = new Chart(ctx, {
            type: 'bar',
            data: {
                labels: hist.map((_, i) => sign + (Math.round((min + i * binSize) * 100)) + '%'),
                datasets: [{ data: hist, backgroundColor: barColor, borderRadius: 4 }],
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                animation: false,
                plugins: { legend: { display: false } },
                scales: {
                    x: { grid: { display: false }, ticks: { color: '#475569', font: { size: 8 } } },
                    y: { grid: { display: false }, ticks: { display: false } },
                },
            },
        });
    },

    renderMonteCarloMetrics(d, mcView) {
        const grid = document.getElementById('mcMetricGrid');
        if (!grid || !d?.monteCarlo) return;
        const m  = d.monteCarlo;
        const p  = v => (v * 100).toFixed(2) + '%';
        const C  = AssetColors;

        grid.innerHTML = mcView === 'cagr'
            ? `${this.mcMetric('P5 (Stress)',   p(m.p5Cagr),   C.INFLATION)}
               ${this.mcMetric('P50 (Median)',  p(m.p50Cagr),  C.REAL_YIELD)}
               ${this.mcMetric('P95 (Best)',    p(m.p95Cagr),  C.EQUITIES)}
               ${this.mcMetric('Avg CAGR',      p(m.meanCagr), C.GOLD)}`
            : `${this.mcMetric('P5 (Min DD)',   p(m.p5Drawdown),   C.EQUITIES)}
               ${this.mcMetric('P50 (Med DD)',  p(m.p50Drawdown),  C.REAL_YIELD)}
               ${this.mcMetric('P95 (Worst)',   p(m.p95Drawdown),  C.INFLATION)}
               ${this.mcMetric('Avg DD',        p(m.meanDrawdown), C.GOLD)}`;
    },

    mcMetric: (label, val, color) => `
        <div class="flex items-center justify-between border-b border-slate-800 pb-2">
            <span class="text-[9px] font-bold text-slate-500 uppercase">${label}</span>
            <span class="text-xs font-bold" style="color:${color};">${val}</span>
        </div>`,

    // ── Strategy explanation + header ─────────────────────────────────────────
    renderExplanation(d, strategyType) {
        const textEl       = document.getElementById('explanationText');
        const headerTitle  = document.getElementById('strategyHeaderTitle');
        const headerSub    = document.getElementById('strategyHeaderSubtitle');
        const expHeader    = document.getElementById('explanationHeader');
        const linkContainer = document.getElementById('indicatorLinkContainer');
        const leverageContainer = document.getElementById('leverageContainer');

        if (!textEl || !d?.strategy) return;
        const s = d.strategy;

        if (headerTitle) headerTitle.textContent = s.name;
        if (headerSub)   headerSub.textContent   = s.subtitle;
        if (expHeader)   expHeader.textContent   = `${s.name} Insight`;

        // Indicator link — rendered once
        if (linkContainer && !linkContainer.hasChildNodes() && INDICATOR_STRATEGIES.has(strategyType)) {
            linkContainer.innerHTML = `
                <a href="/indicator/${strategyType}"
                   class="px-5 py-2 rounded-lg text-[10px] font-black uppercase tracking-widest
                          bg-emerald-600 text-black hover:bg-emerald-500 transition-all
                          active:scale-95 shadow-lg shadow-emerald-500/20">
                    View Indicator
                </a>`;
        }

        // Leverage selector — rendered once for strategies that support it
        if (leverageContainer && !leverageContainer.hasChildNodes() && LEVERAGE_STRATEGIES.has(strategyType)) {
            leverageContainer.innerHTML = UI.select(
                'levSelect', '',
                [{ value: '1', text: '×1' }, { value: '2', text: '×2' }, { value: '3', text: '×3' }],
                'w-20',
            );
            document.getElementById('levSelect').onchange =
                () => window.activeStrategyModule.fetchData(true);
        }

        // Use all StrategyDescriptionDTO fields including `action`
        textEl.innerHTML = `
            <div class="mb-4">
                <span class="font-bold text-emerald-400">STATUS:</span>
                ${s.currentStatus}
            </div>
            ${s.action ? `
            <div class="mb-4 px-4 py-2 bg-emerald-500/10 border border-emerald-500/30 rounded-lg">
                <span class="font-bold text-emerald-400 uppercase tracking-tighter text-[9px] block mb-1">Suggested Action</span>
                <span class="text-emerald-200 text-[10px] font-medium">${s.action}</span>
            </div>` : ''}
            <div class="mb-4">
                <span class="font-bold text-white uppercase tracking-tighter block mb-1">Primary Goal:</span>
                ${s.goals}
            </div>
            <div class="grid grid-cols-2 gap-8">
                <div>
                    <span class="font-bold text-emerald-500 uppercase tracking-tighter block mb-1">Strengths:</span>
                    <p class="text-[10px]">${s.pros}</p>
                </div>
                <div>
                    <span class="font-bold text-rose-500 uppercase tracking-tighter block mb-1">Risks:</span>
                    <p class="text-[10px]">${s.cons}</p>
                </div>
            </div>`;
    },

    // ── Layout template ───────────────────────────────────────────────────────
    getLayoutTemplate(strategyType) {
        const isWide = LEVERAGE_STRATEGIES.has(strategyType);
        const isNarrow = strategyType === 'threeyield' || strategyType === 'macroregime';
        const cols = isNarrow ? 3 : isWide ? 7 : 4;

        return `
            <!-- ── Header ── -->
            <div class="flex items-center justify-between mb-8">
                <div>
                    <h1 id="strategyHeaderTitle" class="text-2xl font-bold text-white uppercase tracking-tight">…</h1>
                    <p  id="strategyHeaderSubtitle" class="text-[10px] text-emerald-500 font-bold uppercase tracking-[0.2em] mt-0.5">…</p>
                </div>
                <div id="indicatorLinkContainer"></div>
            </div>

            <div class="space-y-6 pb-12">

                <!-- ── Core Assets ── -->
                <div class="bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg">
                    <h2 class="text-xs font-bold text-white uppercase tracking-widest mb-4">Core Assets</h2>
                    <div id="pillarArea" class="relative min-h-[100px]">
                        <div id="pillarRow" class="grid grid-cols-2 md:grid-cols-${cols} gap-4"></div>
                    </div>
                </div>

                <!-- ── Performance + Allocation ── -->
                <div class="grid grid-cols-1 lg:grid-cols-4 gap-6">
                    <div class="col-span-3">
                        <div class="bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg min-h-[500px]">
                            <h2 class="text-xs font-bold text-white uppercase tracking-widest mb-4">Strategy Performance</h2>
                            <div id="metricsArea" class="relative mb-6">
                                <div id="metricsRow" class="grid grid-cols-2 md:grid-cols-4 gap-4 transition-all duration-300"></div>
                            </div>
                            <div class="flex items-center justify-between mb-6">
                                <!-- View toggle -->
                                <div class="flex p-1 bg-slate-950 border border-slate-800 rounded-lg relative w-44 h-9 overflow-hidden">
                                    <div id="viewSlider" class="absolute inset-y-1 left-1 w-[calc(50%-4px)] bg-emerald-600 rounded shadow transition-none"></div>
                                    <button id="btnGrowth" class="relative flex-1 text-[10px] font-bold uppercase z-10 text-black">Growth</button>
                                    <button id="btnDist"   class="relative flex-1 text-[10px] font-bold uppercase z-10 text-slate-500">Allocation</button>
                                </div>
                                <!-- Controls -->
                                <div class="flex items-center gap-3">
                                    <div id="leverageContainer"></div>
                                    <div class="flex gap-1">
                                        <button id="btnLog" class="h-9 px-3 bg-slate-950 border border-slate-800 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white transition-colors">Log</button>
                                        <button id="btnReg" class="h-9 px-3 bg-slate-950 border border-slate-800 text-[9px] font-bold uppercase rounded text-slate-500 hover:text-white transition-colors">Trend</button>
                                    </div>
                                </div>
                            </div>
                            <div id="chartArea" class="flex-1 relative min-h-[300px]">
                                <canvas id="mainChart"></canvas>
                            </div>
                        </div>
                    </div>

                    <!-- ── Current Allocation Pie ── -->
                    <div class="col-span-1">
                        <div id="currentAllocationPieChartContainer"
                             class="bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg min-h-[500px] flex flex-col justify-between">
                            <div>
                                <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">
                                    Current Portfolio Allocation
                                </h3>
                                <div class="relative h-48 mb-6">
                                    <canvas id="currentAllocationPieChart"></canvas>
                                    <div class="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
                                        <span class="text-xl font-black text-white">100%</span>
                                        <span class="text-[9px] font-bold text-slate-500 uppercase tracking-widest">Allocated</span>
                                    </div>
                                </div>
                                <div id="portfolio-details" class="text-sm"></div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- ── Monte Carlo ── -->
                <div class="grid grid-cols-1 md:grid-cols-12 gap-6">
                    <div class="md:col-span-4 bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg min-h-[500px]">
                        <div class="text-[10px] text-purple-400 font-bold uppercase mb-6 tracking-widest">Risk Analysis</div>
                        <div id="mcMetricsArea" class="flex-1 relative">
                            <div id="mcMetricGrid" class="space-y-4"></div>
                        </div>
                    </div>
                    <div class="md:col-span-8 bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg min-h-[500px] flex flex-col relative">
                        <div class="flex items-center justify-between mb-6">
                            <div class="text-[10px] text-slate-500 font-bold uppercase tracking-widest">Monte Carlo Distribution</div>
                            <!-- MC toggle -->
                            <div class="flex p-1 bg-slate-950 border border-slate-800 rounded-lg relative w-44 h-9 overflow-hidden">
                                <div id="mcViewSlider" class="absolute inset-y-1 left-1 w-[calc(50%-4px)] bg-purple-600 rounded shadow transition-none"></div>
                                <button id="btnMcCagr" class="relative flex-1 text-[10px] font-bold uppercase z-10 text-white">CAGR</button>
                                <button id="btnMcDD"   class="relative flex-1 text-[10px] font-bold uppercase z-10 text-slate-500">Drawdown</button>
                            </div>
                        </div>
                        <div id="mcChartArea" class="flex-1 relative">
                            <canvas id="mcChart"></canvas>
                        </div>
                    </div>
                </div>

                <!-- ── Macro Regime History ── -->
                <div class="bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg">
                    <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Macro Regime History</h3>
                    <div id="macroHistoryArea" class="relative min-h-[120px]"></div>
                </div>

                <!-- ── Rebalance Journal ── -->
                <div class="bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg">
                    <h3 class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Rebalance Journal</h3>
                    <div id="journalArea" class="relative">
                        <div id="rotationGrid" class="ag-theme-quartz-dark h-[400px]"></div>
                    </div>
                </div>

                <!-- ── Strategy Explanation ── -->
                <div class="bg-slate-900 border border-slate-700 rounded-xl p-6 shadow-lg">
                    <h3 id="explanationHeader" class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Strategy Insight</h3>
                    <div id="explanationText" class="text-[11px] text-slate-400 leading-relaxed"></div>
                </div>

            </div>`;
    },

    // ── Portfolio details legend ───────────────────────────────────────────────
    /**
     * Renders the allocation breakdown list beneath the doughnut.
     * Uses d.date (from BacktestResponseDTO) to show "as of" date.
     */
    renderPortfolioDetails(d) {
        const el = document.getElementById('portfolio-details');
        if (!el || !d?.distribution?.length) return;

        const latest = d.distribution.at(-1);
        const items  = Object.entries(latest)
            .filter(([k]) => k !== 'timestamp')
            .map(([ticker, raw]) => {
                const pct  = raw * 100;
                const info = StrategyUI.assetMap[ticker] ?? { name: ticker, color: 'CASH' };
                return { label: info.name, pct, color: StrategyUI.colorForTicker(ticker) };
            })
            .filter(item => item.pct > 0)
            .sort((a, b) => b.pct - a.pct);

        const asOf = d.date ? `<div class="text-[8px] text-slate-600 uppercase tracking-widest mb-3">As of ${d.date}</div>` : '';
        el.innerHTML = `
            ${asOf}
            <div class="grid grid-cols-6 text-[9px] font-bold text-slate-500 uppercase tracking-widest
                        pb-2 border-b border-slate-800 mb-2">
                <span class="col-span-4">Asset</span>
                <span class="col-span-2 text-right">Alloc.</span>
            </div>
            <div class="space-y-1">
                ${items.map(item => `
                    <div class="grid grid-cols-6 items-center py-1 hover:bg-slate-800 rounded-md
                                px-2 -mx-2 transition-colors duration-200 cursor-default">
                        <div class="col-span-4 flex items-center gap-2">
                            <span class="w-2 h-2 rounded-full flex-shrink-0"
                                  style="background-color:${item.color};"></span>
                            <span class="text-slate-300 font-medium text-[10px] truncate">${item.label}</span>
                        </div>
                        <span class="col-span-2 text-right text-white font-bold text-[10px]">
                            ${item.pct.toFixed(1)}%
                        </span>
                    </div>`).join('')}
            </div>`;
    },
};

// Register the custom plugin once, globally
Chart.register(StrategyUI.centerTextPlugin);

// ─────────────────────────────────────────────────────────────────────────────
// BASE MODULE  (all strategy modules inherit from this via spread)
// ─────────────────────────────────────────────────────────────────────────────

const BaseModule = {
    // state
    chart: null,
    mcChartObj: null,
    currentAllocationPieChartObj: null,
    data: null,
    isLog: false,
    isReg: false,
    view: 'growth',      // 'growth' | 'dist'
    mcView: 'cagr',      // 'cagr'   | 'drawdown'
    signal: null,

    // ── Data fetching ──────────────────────────────────────────────────────────
    async fetchData(isUpdateOnly = false) {
        StrategyUI.setSyncState(true, isUpdateOnly);
        try {
            const res  = await fetch(this.getFetchUrl(), { signal: this.signal });
            if (!res.ok) throw new Error(`HTTP ${res.status}`);
            this.data  = await res.json();
            this.renderUI(isUpdateOnly);
        } catch (e) {
            if (e.name !== 'AbortError') console.error('[Strategy]', e);
        } finally {
            StrategyUI.setSyncState(false, isUpdateOnly);
        }
    },

    // ── Full render ────────────────────────────────────────────────────────────
    renderUI(isUpdateOnly = false) {
        const d = this.data;
        if (!isUpdateOnly) {
            StrategyUI.renderPillars('pillarRow', d);
            StrategyUI.renderExplanation(d, this.strategyType);
        }
        StrategyUI.renderMetrics('metricsRow', d);
        this.updateCharts();
        StrategyUI.renderRotationGrid('rotationGrid', d.rotations);
        StrategyUI.renderMonteCarloMetrics(d, this.mcView);
        StrategyUI.renderMonteCarlo(d, this.mcView, this);

        // Pie chart + details
        const pieCanvas = document.getElementById('currentAllocationPieChart');
        if (pieCanvas) {
            this.currentAllocationPieChartObj = StrategyUI.renderCurrentAllocationPieChart(
                pieCanvas.getContext('2d'), d, this.currentAllocationPieChartObj,
            );
            StrategyUI.renderPortfolioDetails(d);
        }

        // Macro history (uses d.macroHistory from the DTO)
        StrategyUI.renderMacroHistory('macroHistoryArea', d);
    },

    // ── Chart updates ──────────────────────────────────────────────────────────
    updateCharts() {
        const canvas = document.getElementById('mainChart');
        if (!canvas || !this.data) return;
        const ctx = canvas.getContext('2d');
        this.chart = this.view === 'growth'
            ? StrategyUI.renderEquityChart(ctx, this.data, this.isLog, this.isReg, this.chart)
            : StrategyUI.renderAllocationChart(ctx, this.data, this.chart);
    },

    // ── Event binding ──────────────────────────────────────────────────────────
    /**
     * Activates a segmented-control button and slides the indicator bar.
     * @param {HTMLElement} slider      The sliding pill element
     * @param {HTMLElement} active      Button to mark active
     * @param {HTMLElement} inactive    Button to mark inactive
     * @param {'left'|'right'} side     Which side to slide to
     * @param {string}      activeClass Tailwind text class for active state
     */
    _activateTab(slider, active, inactive, side, activeClass = 'text-black') {
        slider.style.left = side === 'left' ? '4px' : 'calc(50%)';
        active.classList.add(activeClass);
        active.classList.remove('text-slate-500');
        inactive.classList.remove(activeClass);
        inactive.classList.add('text-slate-500');
    },

    bindCommonEvents() {
        window.activeStrategyModule = this;

        // Log / Trend toggles
        document.getElementById('btnLog')?.addEventListener('click', () => {
            this.isLog = !this.isLog;
            this.updateCharts();
        });
        document.getElementById('btnReg')?.addEventListener('click', () => {
            this.isReg = !this.isReg;
            this.updateCharts();
        });

        // Growth / Allocation view
        const viewSlider = document.getElementById('viewSlider');
        const gBtn       = document.getElementById('btnGrowth');
        const dBtn       = document.getElementById('btnDist');
        gBtn?.addEventListener('click', () => {
            this.view = 'growth';
            this._activateTab(viewSlider, gBtn, dBtn, 'left', 'text-black');
            this.updateCharts();
        });
        dBtn?.addEventListener('click', () => {
            this.view = 'dist';
            this._activateTab(viewSlider, dBtn, gBtn, 'right', 'text-black');
            this.updateCharts();
        });

        // Monte Carlo CAGR / Drawdown view
        const mcSlider = document.getElementById('mcViewSlider');
        const mcCBtn   = document.getElementById('btnMcCagr');
        const mcDBtn   = document.getElementById('btnMcDD');
        mcCBtn?.addEventListener('click', () => {
            this.mcView = 'cagr';
            this._activateTab(mcSlider, mcCBtn, mcDBtn, 'left', 'text-white');
            StrategyUI.renderMonteCarloMetrics(this.data, 'cagr');
            StrategyUI.renderMonteCarlo(this.data, 'cagr', this);
        });
        mcDBtn?.addEventListener('click', () => {
            this.mcView = 'drawdown';
            this._activateTab(mcSlider, mcDBtn, mcCBtn, 'right', 'text-white');
            StrategyUI.renderMonteCarloMetrics(this.data, 'drawdown');
            StrategyUI.renderMonteCarlo(this.data, 'drawdown', this);
        });
    },

    // ── Init ───────────────────────────────────────────────────────────────────
    async init(signal) {
        this.signal = signal;
        document.getElementById('app-content').innerHTML =
            StrategyUI.getLayoutTemplate(this.strategyType);
        StrategyUI.renderMetrics('metricsRow', null);   // skeleton
        this.bindCommonEvents();
        await this.fetchData();
    },
};

// ─────────────────────────────────────────────────────────────────────────────
// STRATEGY MODULES
// Each module only declares what makes it unique:
//   • strategyType  → drives layout, indicator link, leverage visibility
//   • getFetchUrl   → the API endpoint
// Everything else is inherited from BaseModule.
// ─────────────────────────────────────────────────────────────────────────────

/** Factory: builds a strategy module from a type + url template */
function makeStrategyModule(strategyType, urlPath) {
    return {
        ...BaseModule,
        strategyType,
        getFetchUrl() {
            const lev = document.getElementById('levSelect')?.value ?? '1';
            return `${urlPath}?leverage=${lev}`;
        },
    };
}

export const YieldStrategyModule         = makeStrategyModule('threeyield',       '/api/strategies/threeyield');
export const QuadrantStrategyModule      = makeStrategyModule('quadrant',         '/api/strategies/quadrant');
export const PermanentPortfolioModule    = makeStrategyModule('harrybrowne',      '/api/strategies/harry-browne');
export const ALMAT100Module              = makeStrategyModule('almat100',         '/api/strategies/almat100');
export const BarbellPortfolioModule      = makeStrategyModule('barbell',          '/api/strategies/barbell-portfolio');
export const MacroRegimeStrategyModule   = makeStrategyModule('macroregime',      '/api/strategies/macro-regime');
export const TrendTimedStrategyModule    = makeStrategyModule('trendtimed',       '/api/strategies/trendtimed');
export const ALMAT100BTCSIMModule        = makeStrategyModule('almat100-btcsim',  '/api/strategies/almat100-btcsim');