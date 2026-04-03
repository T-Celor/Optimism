// common.js – fixed burger menu (can be opened / closed multiple times)

function initBurgerMenu(containerId = 'nav-container') {
    const container = document.getElementById(containerId);
    if (!container) return;

    const currentPath = window.location.pathname;

    container.innerHTML = `
        <!-- Compact & elegant burger button -->
        <button id="menuToggle" 
                class="p-2.5 rounded-full bg-[var(--bg-tertiary)]/70 backdrop-blur-md 
                       hover:bg-[var(--accent)]/25 hover:shadow-[0_0_20px_rgba(16,185,129,0.3)]
                       transition-all duration-300 ease-out focus:outline-none focus:ring-2 focus:ring-[var(--accent)]/40
                       active:scale-95 shadow-md">
            <svg class="w-5 h-5 text-[var(--text-primary)] transition-transform duration-400" 
                 fill="none" stroke="currentColor" viewBox="0 0 24 24"
                 id="burgerIcon">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" 
                      d="M4 6h16M4 12h16M4 18h16" />
            </svg>
        </button>

        <!-- Side menu – smooth slide + bounce -->
        <div id="mobileMenu"
             class="fixed inset-y-0 left-0 w-[min(82vw,320px)] bg-gradient-to-br from-[var(--bg-secondary)] to-[var(--bg)]/95 
                    backdrop-blur-xl border-r border-[var(--border)]/60
                    shadow-2xl z-[9999] overflow-y-auto
                    transform -translate-x-full opacity-0 scale-98 pointer-events-none
                    transition-all duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] origin-left">

            <div class="relative p-6 pt-20">
                <!-- Floating close button -->
                <button id="closeMenu" 
                        class="absolute top-5 right-5 p-2.5 rounded-full bg-black/30 hover:bg-black/50 text-slate-300 hover:text-white transition-colors duration-200">
                    <svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2.5" d="M6 18L18 6M6 6l12 12"/>
                    </svg>
                </button>

                <!-- Header -->
                <div class="flex items-center gap-3 mb-10">
                    <div class="w-9 h-9 rounded-xl bg-gradient-to-br from-[var(--accent)] to-[#059669] flex items-center justify-center text-black font-black text-lg shadow-md">
                        GT
                    </div>
                    <div class="text-lg font-bold tracking-tight text-white">
                        GURU·TERMINAL
                    </div>
                </div>

                <!-- Navigation -->
                <nav class="space-y-1.5">
                    <a href="screener.html" 
                       class="group flex items-center px-5 py-4 rounded-2xl text-[15px] font-medium
                              ${currentPath.includes('screener') ? 'bg-[var(--accent)]/25 text-[var(--accent)] font-semibold' : 'text-slate-200 hover:bg-white/5 hover:text-white'}
                              transition-all duration-300">
                        <span class="mr-4 text-xl transition-transform group-hover:scale-125 group-hover:rotate-6">📊</span>
                        <span>Screener</span>
                        ${currentPath.includes('screener') ? '<span class="ml-auto text-xs opacity-70">current</span>' : ''}
                    </a>

                    <a href="../quadrant.html" 
                       class="group flex items-center px-5 py-4 rounded-2xl text-[15px] font-medium
                              ${currentPath.includes('quadrant') ? 'bg-[var(--accent)]/25 text-[var(--accent)] font-semibold' : 'text-slate-200 hover:bg-white/5 hover:text-white'}
                              transition-all duration-300">
                        <span class="mr-4 text-xl transition-transform group-hover:scale-125 group-hover:rotate-6">🌍</span>
                        <span>Quadrant</span>
                        ${currentPath.includes('quadrant') ? '<span class="ml-auto text-xs opacity-70">current</span>' : ''}
                    </a>
                    
                    <!-- New Yield Strategy link -->
                    <a href="yield-strategy.html" class="group flex items-center px-5 py-4 rounded-2xl text-[15px] font-medium ${currentPath.includes('yield-strategy') ? 'bg-emerald-500/25 text-emerald-400 font-semibold' : 'text-slate-200 hover:bg-white/5 hover:text-white'} transition-all duration-300">
                        <span class="mr-4 text-xl transition-transform group-hover:scale-125 group-hover:rotate-6">📈</span>
                        <span>Three Yield</span>
                        ${currentPath.includes('yield-strategy') ? '<span class="ml-auto text-xs opacity-70">current</span>' : ''}
                    </a>

                    <div class="my-8 border-t border-white/5"></div>

                    <button onclick="logout()" 
                            class="group flex w-full items-center px-5 py-4 rounded-2xl text-[15px] font-medium text-rose-400
                                   hover:bg-rose-950/30 transition-all duration-300">
                        <span class="mr-4 text-xl transition-transform group-hover:scale-125 group-hover:rotate-12">🚪</span>
                        <span>Logout</span>
                    </button>
                </nav>
            </div>
        </div>
    `;

    // ─── Fixed toggle logic ────────────────────────────────────────
    const toggle   = document.getElementById('menuToggle');
    const menu     = document.getElementById('mobileMenu');
    const closeBtn = document.getElementById('closeMenu');
    const icon     = document.getElementById('burgerIcon');

    if (!toggle || !menu) return;

    let isOpening = false;

    function openMenu() {
        if (isOpening) return;
        isOpening = true;

        menu.classList.remove('hidden');
        // Force reflow so transition triggers
        menu.offsetHeight;

        menu.classList.remove('-translate-x-full', 'opacity-0', 'scale-98', 'pointer-events-none');
        menu.classList.add('translate-x-0', 'opacity-100', 'scale-100', 'pointer-events-auto');

        icon.classList.add('rotate-90', 'scale-110');
        toggle.classList.add('bg-[var(--accent)]/30', 'shadow-[0_0_25px_rgba(16,185,129,0.4)]');

        // Reset flag after animation
        setTimeout(() => { isOpening = false; }, 550);
    }

    function closeMenu() {
        if (isOpening) return;

        menu.classList.remove('translate-x-0', 'opacity-100', 'scale-100', 'pointer-events-auto');
        menu.classList.add('-translate-x-full', 'opacity-0', 'scale-98', 'pointer-events-none');

        icon.classList.remove('rotate-90', 'scale-110');
        toggle.classList.remove('bg-[var(--accent)]/30', 'shadow-[0_0_25px_rgba(16,185,129,0.4)]');

        // Hide after transition ends
        setTimeout(() => {
            menu.classList.add('hidden');
        }, 520);
    }

    toggle.addEventListener('click', (e) => {
        e.stopPropagation();
        if (menu.classList.contains('opacity-0') || menu.classList.contains('hidden')) {
            openMenu();
        } else {
            closeMenu();
        }
    });

    closeBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        closeMenu();
    });

    document.addEventListener('click', (e) => {
        if (!menu.contains(e.target) && !toggle.contains(e.target)) {
            closeMenu();
        }
    });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closeMenu();
    });
}

// Auto-init
document.addEventListener('DOMContentLoaded', () => {
    initBurgerMenu();
});