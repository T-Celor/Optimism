// app/modules/screener.js – Simple & Pure Screener Module
import { UI } from '../../shared/common.js';

export const ScreenerModule = {
    gridApi: null,
    allData: [],
    failedStocks: [],
    portfolio: [],
    watchlist: [],
    showOnlyPortfolio: false,
    showOnlyWatchlist: false,
    showOnlyValue: false,
    showOnlyMomentum: false,
    showOnlyQuality: false,
    showAlphaFactor: false,
    selectedSector: null,
    currentUserId: localStorage.getItem('guruUserId'),
    searchTimeout: null,

    async init() {
        const container = document.getElementById('app-content');
        container.innerHTML = `
            ${UI.header('Alpha Scan', 'Multi-Factor Equity Screening', `
                <div class="relative hidden md:block">
                    <input id="search" type="text" placeholder="Search ticker..."
                           class="bg-slate-900 border border-slate-800 rounded-lg pl-4 pr-4 py-2 text-xs text-white outline-none focus:border-emerald-500 w-64 transition-colors">
                </div>
                ${UI.button('Refresh', 'refreshBtn', 'bg-slate-800 text-slate-300 hover:text-white border border-slate-700')}
            `)}

            <div class="flex flex-wrap gap-2 mb-8 p-1 bg-slate-900/50 border border-slate-800 rounded-xl w-fit">
                ${this.filterBtn('portfolioBtn', 'Portfolio', 'blue')}
                ${this.filterBtn('watchlistBtn', 'Watchlist', 'yellow')}
                <div class="w-px h-6 bg-slate-800 mx-1"></div>
                ${this.filterBtn('qualityBtn', 'Quality', 'emerald')}
                ${this.filterBtn('momentumBtn', 'Momentum', 'purple')}
                ${this.filterBtn('valueBtn', 'Value', 'blue')}
                ${this.filterBtn('alphaBtn', 'Alpha', 'emerald')}
            </div>

            <div id="metrics" class="grid grid-cols-2 md:grid-cols-5 gap-4 mb-8"></div>

            <div class="grid grid-cols-12 gap-6">
                <div class="col-span-12 lg:col-span-2">
                    <div id="sectorPanel" class="bg-slate-900/40 border border-slate-800 rounded-xl p-4 sticky top-6"></div>
                </div>

                <div class="col-span-12 lg:col-span-10">
                    <div id="errorSection" class="hidden mb-6 p-4 bg-rose-950/20 border border-rose-500/20 rounded-xl">
                        <div class="flex items-center justify-between mb-4">
                            <span class="text-rose-400 text-[10px] font-bold uppercase tracking-wider"><span id="errorCount">0</span> Assets Failed</span>
                            <button id="retryAllBtn" class="text-[10px] font-bold text-rose-400 hover:text-white uppercase transition-colors">Retry All</button>
                        </div>
                        <div id="errorList" class="grid grid-cols-1 md:grid-cols-2 gap-2 max-h-40 overflow-y-auto"></div>
                    </div>

                    <div class="bg-slate-900 border border-slate-800 rounded-xl overflow-hidden shadow-xl">
                        <div id="myGrid" class="ag-theme-quartz-dark" style="height: 650px; width: 100%;"></div>
                    </div>
                </div>
            </div>
        `;

        this.bindEvents();
        await this.loadUserLists();
        this.initGrid();
        await this.syncWithCache();
    },

    bindEvents() {
        document.getElementById('refreshBtn')?.addEventListener('click', () => this.syncWithCache());
        document.getElementById('search')?.addEventListener('input', () => this.onSearchInput());
        document.getElementById('portfolioBtn')?.addEventListener('click', () => this.toggleFilter('showOnlyPortfolio', 'portfolioBtn', 'bg-blue-600 text-white'));
        document.getElementById('watchlistBtn')?.addEventListener('click', () => this.toggleFilter('showOnlyWatchlist', 'watchlistBtn', 'bg-yellow-600 text-black'));
        document.getElementById('qualityBtn')?.addEventListener('click', () => this.toggleFilter('showOnlyQuality', 'qualityBtn', 'bg-emerald-600 text-black'));
        document.getElementById('momentumBtn')?.addEventListener('click', () => this.toggleFilter('showOnlyMomentum', 'momentumBtn', 'bg-purple-600 text-white'));
        document.getElementById('valueBtn')?.addEventListener('click', () => this.toggleFilter('showOnlyValue', 'valueBtn', 'bg-blue-600 text-white'));
        document.getElementById('alphaBtn')?.addEventListener('click', () => this.toggleFilter('showAlphaFactor', 'alphaBtn', 'bg-emerald-600 text-black'));
        document.getElementById('retryAllBtn')?.addEventListener('click', () => this.retryAllFailed());

        // Delegate sector clicks
        document.getElementById('sectorPanel')?.addEventListener('click', (e) => {
            const item = e.target.closest('[data-sector]');
            if (item) this.toggleSector(item.dataset.sector);
        });

        // Add to window for AG Grid cell renderers (they need global access)
        window.ScreenerModule = this;
    },

    filterBtn: (id, text, color) => `
        <button id="${id}" class="px-4 py-1.5 rounded-lg text-[10px] font-bold uppercase tracking-wider text-slate-500 hover:bg-slate-800 hover:text-slate-300 transition-all">
            ${text}
        </button>
    `,

    initGrid() {
        const columnDefs = [
            { field: "symbol", headerName: "Ticker", pinned: "left", width: 100, cellClass: 'font-bold text-white' },
            { field: "stockName", headerName: "Name", flex: 1, cellClass: 'text-slate-400' },
            { field: "sector", headerName: "Sector", width: 140, cellClass: 'text-[10px] font-bold uppercase text-slate-500' },
            {
                field: "valuation",
                headerName: "Margin",
                width: 90,
                valueFormatter: p => p.value ? parseFloat(p.value).toFixed(1) + "%" : "—",
                cellClass: p => `font-bold ${p.value > 0 ? "text-emerald-500" : "text-rose-500"}`
            },
            {
                field:"gfScore",
                headerName:"Score",
                width: 80,
                cellRenderer: p => `<span class="bg-slate-800 px-2 py-0.5 rounded text-[10px] font-bold text-white border border-slate-700">${p.value}</span>`
            },
            {
                field:"evaYield",
                headerName:"EVA Yield",
                width: 100,
                valueFormatter: p => p.value ? (parseFloat(p.value) * 100).toFixed(1) + "%" : "—",
                cellClass: p => `font-bold ${p.value > 0 ? "text-emerald-500" : "text-rose-500"}`
            },
            {
                headerName: "Actions",
                pinned: "right",
                width: 100,
                cellRenderer: p => {
                    const sym = p.data.symbol;
                    const inW = this.watchlist.includes(sym);
                    const inP = this.portfolio.includes(sym);
                    return `
                        <div class="flex gap-3 h-full items-center">
                            <button onclick="ScreenerModule.toggleWatchlist('${sym}')" class="${inW ? 'text-yellow-500' : 'text-slate-700 hover:text-slate-400'}">★</button>
                            <button onclick="ScreenerModule.togglePortfolio('${sym}')" class="${inP ? 'text-blue-500' : 'text-slate-700 hover:text-slate-400'}">✚</button>
                        </div>
                    `;
                }
            }
        ];

        this.gridApi = agGrid.createGrid(document.getElementById("myGrid"), {
            columnDefs,
            rowData: [],
            rowHeight: 48,
            headerHeight: 48,
            pagination: true,
            paginationPageSize: 50,
            defaultColDef: { sortable: true, filter: true, resizable: true }
        });
    },

    onSearchInput() {
        clearTimeout(this.searchTimeout);
        this.searchTimeout = setTimeout(() => this.refreshGrid(), 300);
    },

    async loadUserLists() {
        if (!this.currentUserId) return;
        try {
            const [p, w] = await Promise.all([
                fetch(`/api/portfolio/user/${this.currentUserId}`).then(r => r.json()),
                fetch(`/api/watchlist/user/${this.currentUserId}`).then(r => r.json())
            ]);
            this.portfolio = Array.isArray(p) ? p : [];
            this.watchlist = Array.isArray(w) ? w : [];
        } catch(e) { console.error(e); }
    },

    async syncWithCache() {
        try {
            const res = await fetch('/api/stocks/cached');
            this.allData = await res.json() || [];
            this.refreshGrid();
        } catch(e) { console.error(e); }
    },

    refreshGrid() {
        const successful = this.allData.filter(s => !s.status || !s.status.includes("Error"));
        this.failedStocks = this.allData.filter(s => s.status && s.status.includes("Error"));

        let filtered = successful;
        if (this.showOnlyPortfolio) filtered = filtered.filter(s => this.portfolio.includes(s.symbol));
        if (this.showOnlyWatchlist) filtered = filtered.filter(s => this.watchlist.includes(s.symbol));
        if (this.selectedSector) filtered = filtered.filter(s => s.sector === this.selectedSector);

        const hasTag = (s, tag) => Array.isArray(s.tags) && s.tags.includes(tag);

        if (this.showOnlyValue) {
            filtered = filtered.filter(s =>
                hasTag(s, "GOOD_VALUE") ||
                hasTag(s, "VALUE")
            );
        }

        if (this.showOnlyMomentum) {
            filtered = filtered.filter(s =>
                hasTag(s, "MEDIUM_MOMENTUM") ||
                hasTag(s, "HIGH_MOMENTUM")
            );
        }

        if (this.showOnlyQuality) {
            filtered = filtered.filter(s =>
                hasTag(s, "HIGH_QUALITY") ||
                hasTag(s, "QUALITY")
            );
        }

        if (this.showAlphaFactor) {
            filtered = filtered.filter(s =>
                (hasTag(s, "HIGH_QUALITY") || s.qualityScore >= 6) &&
                (hasTag(s, "MEDIUM_MOMENTUM") || s.momentumScore >= 6)
            );
        }

        const term = document.getElementById("search")?.value.toUpperCase();
        if (term) filtered = filtered.filter(s => s.symbol.includes(term) || (s.stockName||"").toUpperCase().includes(term));

        this.gridApi.setGridOption("rowData", filtered);
        this.buildMetrics(filtered);
        this.buildSectorPanel(successful);
        this.buildErrorSection();
    },

buildMetrics(data) {
    const metrics = document.getElementById('metrics');
    if (!metrics) return;

    const num = v => Number.isFinite(Number(v)) ? Number(v) : 0;

    const len = data?.length || 0;

    if (!len) {
        metrics.innerHTML = `
            ${UI.metric('Assets', 0)}
            ${UI.metric('Mean Score', '0.0')}
            ${UI.metric('Mean EVA', '0.0%')}
            ${UI.metric('Undervalued', 0, 'text-blue-500')}
            ${UI.metric('Wide Moats', 0, 'text-amber-500')}
        `;
        return;
    }

    let sumScore = 0;
    let sumEva = 0;
    let undervalued = 0;
    let moats = 0;

    for (const s of data) {
        const gf = num(s.gfScore);
        const eva = num(s.evaYield);
        const valuation = num(s.valuation);
        const price = num(s.price);
        const moat = num(s.moatScore);

        sumScore += gf;
        sumEva += eva;

        // ✅ Undervalued = valuation below price (real definition)
        if (valuation < price) {
            undervalued++;
        }

        // ✅ Moat = ONLY moatScore
        if (moat >= 4) {
            moats++;
        }
    }

    metrics.innerHTML = `
        ${UI.metric('Assets', len)}
        ${UI.metric('Mean Score', (sumScore / len).toFixed(1))}
        ${UI.metric('Mean EVA', ((sumEva / len) * 100).toFixed(1) + '%')}
        ${UI.metric('Undervalued', undervalued, 'text-blue-500')}
        ${UI.metric('Wide Moats', moats, 'text-amber-500')}
    `;
},

    buildSectorPanel(data) {
        const sec = {};
        data.forEach(s => sec[s.sector||"Other"] = (sec[s.sector||"Other"]||0)+1);
        let html = `<div class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-4">Sectors</div>`;
        const sorted = Object.entries(sec).sort((a, b) => b[1] - a[1]);
        sorted.forEach(([sector, count]) => {
            const isActive = this.selectedSector === sector;
            html += `
                <div class="flex items-center justify-between px-3 py-2 rounded-lg cursor-pointer transition-colors mb-1 ${isActive ? 'bg-emerald-600 text-black' : 'text-slate-400 hover:bg-slate-800 hover:text-white'}"
                     data-sector="${sector}">
                    <span class="text-[11px] font-bold truncate pr-2 uppercase">${sector}</span>
                    <span class="text-[10px] ${isActive ? 'text-black' : 'text-slate-600'}">${count}</span>
                </div>
            `;
        });
        const panel = document.getElementById("sectorPanel");
        if (panel) panel.innerHTML = html;
    },

    toggleSector(sector) { this.selectedSector = (this.selectedSector === sector) ? null : sector; this.refreshGrid(); },

    toggleFilter(prop, btnId, activeClass) {
        this[prop] = !this[prop];
        const btn = document.getElementById(btnId);
        if (btn) {
            if (this[prop]) btn.className = `px-4 py-1.5 rounded-lg text-[10px] font-bold uppercase tracking-wider ${activeClass}`;
            else btn.className = `px-4 py-1.5 rounded-lg text-[10px] font-bold uppercase tracking-wider text-slate-500 hover:bg-slate-800 hover:text-slate-300 transition-all`;
        }
        this.refreshGrid();
    },

    async toggleWatchlist(sym) {
        const inList = this.watchlist.includes(sym);
        try {
            const res = await fetch(`/api/watchlist/user/${this.currentUserId}${inList ? '/' + sym : ''}`, {
                method: inList ? 'DELETE' : 'POST',
                headers: {'Content-Type': 'application/json'},
                body: inList ? null : JSON.stringify({symbol: sym})
            });
            if (res.ok) {
                if(inList) this.watchlist = this.watchlist.filter(s => s !== sym);
                else this.watchlist.push(sym);
                this.gridApi.applyTransaction({ update: [this.allData.find(s => s.symbol === sym)] });
            }
        } catch(e) { console.error(e); }
    },

    async togglePortfolio(sym) {
        const inList = this.portfolio.includes(sym);
        try {
            const res = await fetch(`/api/portfolio/user/${this.currentUserId}${inList ? '/' + sym : ''}`, {
                method: inList ? 'DELETE' : 'POST',
                headers: {'Content-Type': 'application/json'},
                body: inList ? null : JSON.stringify({symbol: sym})
            });
            if (res.ok) {
                if(inList) this.portfolio = this.portfolio.filter(s => s !== sym);
                else this.portfolio.push(sym);
                this.gridApi.applyTransaction({ update: [this.allData.find(s => s.symbol === sym)] });
            }
        } catch(e) { console.error(e); }
    },

    buildErrorSection() {
        const el = document.getElementById("errorSection");
        if (!el) return;
        if (!this.failedStocks.length) { el.classList.add("hidden"); return; }
        el.classList.remove("hidden");
        document.getElementById("errorCount").innerText = this.failedStocks.length;
        document.getElementById("errorList").innerHTML = this.failedStocks.map(e => `
            <div class="flex justify-between items-center bg-black/40 p-3 rounded-lg border border-rose-500/10">
                <span class="text-[11px] text-white font-bold uppercase">${e.symbol}</span>
                <button onclick="ScreenerModule.retryStock('${e.symbol}')" class="text-[9px] text-rose-400 font-bold uppercase hover:text-white">Retry</button>
            </div>`).join('');
    },

    async retryStock(sym) { try { await fetch(`/api/stocks/retry/${sym}`, {method:"POST"}); } catch(e){} this.syncWithCache(); },
    async retryAllFailed() { for (let s of this.failedStocks) { try { await fetch(`/api/stocks/retry/${s.symbol}`, {method:"POST"}); } catch(e){} } this.syncWithCache(); }
};
