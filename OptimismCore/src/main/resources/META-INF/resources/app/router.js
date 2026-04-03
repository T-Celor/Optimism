// app/router.js – Simple & Pure Routing Engine
import { initBurgerMenu } from '../shared/common.js';
import { AuthModule } from './modules/auth.js';
import { ScreenerModule } from './modules/screener.js';
import { BacktestModule } from './modules/backtest.js';
import { YieldStrategyModule, PermanentPortfolioModule, ALMAT100Module, QuadrantStrategyModule, MacroRegimeStrategyModule, BarbellPortfolioModule, TrendTimedStrategyModule, ALMAT100BTCSIMModule } from './modules/strategies.js';
import { ThreeYieldIndicatorModule, QuadrantIndicatorModule, RatioIndicatorModule } from './modules/indicators.js';

export const AppRouter = {
    abortController: null,
    routes: {
        '/home': (signal) => ScreenerModule.init(signal),
        '/backtest': (signal) => BacktestModule.init(signal),
        '/strategy/threeyield': (signal) => YieldStrategyModule.init(signal),
        '/strategy/harry-browne': (signal) => PermanentPortfolioModule.init(signal),
        '/strategy/almat100': (signal) => ALMAT100Module.init(signal),
        '/strategy/quadrant': (signal) => QuadrantStrategyModule.init(signal),
        '/strategy/macro-regime': (signal) => MacroRegimeStrategyModule.init(signal),
        '/strategy/barbell-portfolio': (signal) => BarbellPortfolioModule.init(signal),
        '/strategy/trendtimed': (signal) => TrendTimedStrategyModule.init(signal),
        '/strategy/almat100-btcsim': (signal) => ALMAT100BTCSIMModule.init(signal), // Added ALMAT100BTCSIM route
        '/indicator/threeyield': (signal) => ThreeYieldIndicatorModule.init(signal),
        '/indicator/quadrant': (signal) => QuadrantIndicatorModule.init(signal),
        '/indicator/ratios': (signal) => RatioIndicatorModule.init(signal),
        '/login': (signal) => AuthModule.init(signal),
        '/backtest-dashboard': (signal) => this.loadStatic('/app/backtest-dashboard.html', document.getElementById('app-content')),
    },

    init() {
        // Intercept global fetch to handle 401s
        const originalFetch = window.fetch;
        window.fetch = async (...args) => {
            const response = await originalFetch(...args);
            if (response.status === 401) {
                AuthModule.logout();
            }
            return response;
        };

        window.addEventListener('popstate', () => this.loadRoute(window.location.pathname));

        document.addEventListener('click', (e) => {
            const link = e.target.closest('a');
            if (link && link.getAttribute('href')?.startsWith('/')) {
                e.preventDefault();
                this.navigate(link.getAttribute('href'));
            }
        });

        const currentPath = window.location.pathname;
        const isAuthenticated = AuthModule.isAuthenticated();

        if (currentPath === '/login' && isAuthenticated) {
            this.loadRoute(currentPath);
        }
        if (!isAuthenticated) {
            this.navigate('/login', true);
        } else if (['/', '/index.html', '', '/login'].includes(currentPath)) {
            this.navigate('/home', true);
        } else {
            this.loadRoute(currentPath);
        }

        initBurgerMenu('nav-container', () => AuthModule.logout());
        window.AppRouter = this;
    },

    navigate(path, replace = false) {
        if (replace) history.replaceState({ path }, '', path);
        else history.pushState({ path }, '', path);
        this.loadRoute(path);
    },

    loadRoute(path) {
        if (this.abortController) {
            this.abortController.abort();
        }
        this.abortController = new AbortController();

        const nav = document.getElementById('nav-container');
        const isAuthenticated = AuthModule.isAuthenticated();

        // Guard: If not authenticated and trying to access a protected route
        if (!isAuthenticated && path !== '/login') {
            this.navigate('/login', true);
            return;
        }

        if (nav) nav.style.display = path === '/login' ? 'none' : 'block';

        const route = path.split('?')[0];
        const contentArea = document.getElementById('app-content');
        if (!contentArea) return;

        contentArea.innerHTML = '';
        const initFn = this.routes[route];

        if (initFn) {
            initFn(this.abortController.signal);
        } else if (route.endsWith('.html')) {
            // Load static HTML page (e.g., portfolio builder)
            this.loadStatic(route, contentArea);
        } else {
            if (isAuthenticated) this.navigate('/home', true);
            else this.navigate('/login', true);
        }
    },

    // Load a static HTML file into the given container
    loadStatic(route, container) {
        // Remove leading slash for fetch path
        const filePath = route.startsWith('/') ? route.substring(1) : route;
        fetch(filePath)
            .then(r => r.ok ? r.text() : Promise.reject('Failed to load static page'))
            .then(html => { container.innerHTML = html; })
            .catch(err => console.error('Error loading static page:', err));
    }
};
