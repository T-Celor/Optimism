// shared/common.js – Simple & Pure UI Components

export function initBurgerMenu(containerId = 'nav-container', onLogout) {
    const container = document.getElementById(containerId);
    if (!container) return;

    container.innerHTML = `
        <button id="menuToggle" class="fixed top-4 left-4 z-[100] p-2 rounded-lg bg-slate-900 border border-slate-800 text-slate-400 hover:text-emerald-500 transition-colors">
            <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24" id="burgerIcon">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16" />
            </svg>
        </button>

        <div id="mobileMenu" class="fixed inset-y-0 left-0 w-72 bg-slate-950 border-r border-slate-800 z-[999] transform -translate-x-full transition-transform duration-300 ease-in-out hidden">
            <div class="p-6">
                <div class="flex items-center gap-3 mb-10">
                    <div class="w-8 h-8 bg-emerald-600 rounded flex items-center justify-center text-black font-bold">O</div>
                    <span class="font-bold text-white tracking-tight">OPTIMISM</span>
                </div>

                <nav class="space-y-1">
                    <a href="/home" class="block px-4 py-2 rounded text-slate-400 hover:bg-slate-900 hover:text-white transition-colors">Screener</a>
                    <a href="/backtest" class="block px-4 py-2 rounded text-slate-400 hover:bg-slate-900 hover:text-white transition-colors">Backtest Engine</a>

                    <div>
                        <button id="toggleIndicator" class="w-full flex items-center justify-between px-4 py-2 rounded text-slate-400 hover:bg-slate-900 hover:text-white transition-colors">
                            <span>Indicators</span>
                            <svg id="indArrow" class="w-4 h-4 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/></svg>
                        </button>
                        <div id="indicatorsMenu" class="hidden pl-8 mt-1 space-y-1">
                            <a href="/indicator/threeyield" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Three-Yield Signal</a>
                            <a href="/indicator/quadrant" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Quadrant Matrix</a>
                            <a href="/indicator/ratios" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Ratio Indicators</a>
                        </div>
                    </div>

                    <div>
                        <button id="toggleStrat" class="w-full flex items-center justify-between px-4 py-2 rounded text-slate-400 hover:bg-slate-900 hover:text-white transition-colors">
                            <span>Strategies</span>
                            <svg id="stratArrow" class="w-4 h-4 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"/></svg>
                        </button>
                        <div id="strategiesMenu" class="hidden pl-8 mt-1 space-y-1">
                            <a href="/strategy/threeyield" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Three-Yield Tactical</a>
                            <a href="/strategy/harry-browne" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Permanent Portfolio</a>
                            <a href="/strategy/almat100" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">ALMAT-100 Portfolio</a>
                            <a href="/strategy/almat100-btcsim" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">ALMAT-100 With BTC Portfolio</a>
                            <a href="/strategy/barbell-portfolio" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Barbell Portfolio</a>
                            <a href="/strategy/quadrant" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Quadrant Portfolio</a>
                            <a href="/strategy/macro-regime" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Macro Regime Strategy</a>
                            <a href="/strategy/trendtimed" class="block py-1 text-sm text-slate-500 hover:text-emerald-500">Trend Timed Portfolio</a>
                        </div>
                    </div>

                    <div class="pt-4 mt-4 border-t border-slate-800">
                        <button id="logoutBtn" class="w-full text-left px-4 py-2 rounded text-rose-500 hover:bg-rose-950/30 transition-colors">Logout</button>
                    </div>
                </nav>
            </div>
        </div>
    `;

    const toggle = document.getElementById('menuToggle');
    const menu = document.getElementById('mobileMenu');
    const icon = document.getElementById('burgerIcon');

    const indBtn = document.getElementById('toggleIndicator');
    const indMenu = document.getElementById('indicatorsMenu');
    const indArrow = document.getElementById('indArrow');

    const stratBtn = document.getElementById('toggleStrat');
    const stratMenu = document.getElementById('strategiesMenu');
    const stratArrow = document.getElementById('stratArrow');

    const logoutBtn = document.getElementById('logoutBtn');

    if (!toggle || !menu) return;

    const openMenu = () => {
        menu.classList.remove('hidden');
        setTimeout(() => menu.classList.remove('-translate-x-full'), 10);
        icon.classList.add('rotate-90');
    };

    const closeMenu = () => {
        menu.classList.add('-translate-x-full');
        icon.classList.remove('rotate-90');
        setTimeout(() => menu.classList.add('hidden'), 300);
    };

    toggle.addEventListener('click', (e) => {
        e.stopPropagation();
        const isHidden = menu.classList.contains('hidden') || menu.classList.contains('-translate-x-full');
        if (isHidden) openMenu(); else closeMenu();
    });

    document.addEventListener('click', (e) => {
        if (!menu.contains(e.target) && !toggle.contains(e.target)) closeMenu();
    });

    indBtn?.addEventListener('click', () => {
        indMenu.classList.toggle('hidden');
        indArrow.classList.toggle('rotate-180');
    });

    stratBtn?.addEventListener('click', () => {
        stratMenu.classList.toggle('hidden');
        stratArrow.classList.toggle('rotate-180');
    });

    logoutBtn?.addEventListener('click', () => {
        if (onLogout) onLogout();
        closeMenu();
    });
}

export const UI = {
    header: (title, subtitle, actions = '') => `
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-8">
            <div>
                <h1 class="text-2xl font-bold text-white uppercase tracking-tight">${title}</h1>
                <p class="text-[10px] text-emerald-500 font-bold uppercase tracking-[0.2em] mt-0.5">${subtitle}</p>
            </div>
            <div class="flex items-center gap-2">${actions}</div>
        </div>
    `,
    metric: (label, value, colorClass = 'text-white') => `
        <div class="bg-slate-900/50 border border-slate-800 p-5 rounded-xl transition-colors hover:border-slate-700">
            <div class="text-[10px] text-slate-500 uppercase font-black tracking-widest mb-1">${label}</div>
            <div class="text-2xl font-bold ${colorClass}">${value}</div>
        </div>
    `,
    card: (title, content, classes = '') => `
        <div class="bg-slate-900/40 border border-slate-800 p-6 rounded-xl ${classes}">
            ${title ? `<h3 class="text-[10px] font-black text-slate-500 uppercase tracking-[0.2em] mb-4">${title}</h3>` : ''}
            <div>${content}</div>
        </div>
    `,
    button: (text, id = '', classes = 'bg-emerald-600 text-black hover:bg-emerald-500') => `
        <button id="${id}" class="px-5 py-2 rounded-lg text-xs font-bold uppercase tracking-wider transition-all active:scale-95 ${classes}">
            ${text}
        </button>
    `,
    input: (id, label, value = '', type = 'text', placeholder = '') => `
        <div class="w-full">
            ${label ? `<label class="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-1.5 block">${label}</label>` : ''}
            <input type="${type}" id="${id}" value="${value}" placeholder="${placeholder}"
                   class="w-full bg-slate-950 border border-slate-800 rounded-lg px-4 py-2.5 text-sm text-white focus:border-emerald-500/50 outline-none transition-colors placeholder:text-slate-700">
        </div>
    `,
    select: (id, label, options = [], extraClasses = '') => `
        <div class="${extraClasses}">
            ${label ? `<label class="text-[10px] text-slate-500 font-bold uppercase tracking-wider mb-1.5 block">${label}</label>` : ''}
            <select id="${id}" class="w-full bg-slate-950 border border-slate-800 rounded-lg px-4 py-2 text-sm text-white focus:border-emerald-500/50 outline-none transition-colors cursor-pointer h-8">
                ${options.map(o => `<option value="${o.value}">${o.text}</option>`).join('')}
            </select>
        </div>
    `
};
