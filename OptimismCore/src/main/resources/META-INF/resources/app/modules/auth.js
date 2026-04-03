// app/modules/auth.js – Simple & Pure Auth Module
import { UI } from '../../shared/common.js';

export const AuthModule = {
    isLogin: true,

    init() {
        if (this.isAuthenticated()) {
            window.AppRouter.navigate('/home');
            return;
        }
        this.render();
    },

    isAuthenticated() {
        const token = localStorage.getItem('optimismToken');
        if (!token) return false;

        try {
            const payload = JSON.parse(atob(token.split('.')[1]));
            const exp = payload.exp * 1000;
            if (Date.now() >= exp) {
                this.logout();
                return false;
            }
            return true;
        } catch (e) {
            return false;
        }
    },

    render() {
        const container = document.getElementById('app-content');
        const nav = document.getElementById('nav-container');
        if (nav) nav.style.display = 'none';

        container.innerHTML = `
            <div class="flex items-center justify-center min-h-[70vh]">
                <div class="bg-slate-900 border border-slate-800 rounded-2xl p-10 w-full max-w-md shadow-2xl">
                    <div class="w-12 h-12 flex items-center justify-center bg-emerald-600 rounded-lg text-black font-bold text-xl mx-auto mb-6">O</div>
                    <h1 class="text-2xl font-bold text-center text-white mb-1 uppercase tracking-tight">OPTIMISM</h1>
                    <p class="text-center text-slate-500 text-[10px] font-bold uppercase tracking-[0.2em] mb-8">Access Portal</p>

                    <div id="authMessage" class="hidden p-4 rounded-lg mb-6 text-[11px] font-bold text-center border"></div>

                    <div id="authForm" class="space-y-4">
                        ${UI.input('username', 'Username', '', 'text', 'Enter username')}
                        ${UI.input('password', 'Password', '', 'password', '••••••••')}
                        <div class="pt-4 space-y-3">
                            ${UI.button('Login', 'submitBtn', 'w-full bg-emerald-600 hover:bg-emerald-500 text-black')}
                        </div>
                    </div>

                    <div class="mt-6 text-center">
                        <p class="text-[10px] text-slate-500 uppercase tracking-widest font-bold">
                            Public registration is disabled
                        </p>
                    </div>
                </div>
            </div>
        `;

        this.bindEvents();
    },

    bindEvents() {
        document.getElementById('submitBtn')?.addEventListener('click', () => {
            this.login();
        });
    },

    showMessage(msg, isError = true) {
        const el = document.getElementById('authMessage');
        if (!el) return;
        el.textContent = msg;
        el.className = isError
            ? 'p-4 rounded-lg mb-6 text-[11px] font-bold text-center border bg-rose-500/10 border-rose-500/20 text-rose-500'
            : 'p-4 rounded-lg mb-6 text-[11px] font-bold text-center border bg-emerald-500/10 border-emerald-500/20 text-emerald-500';
        el.classList.remove('hidden');
    },

    async login() {
        const username = document.getElementById('username')?.value.trim();
        const password = document.getElementById('password')?.value;

        if (!username || !password) return this.showMessage('Credentials required');

        try {
            const response = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ username, password })
            });

            const data = await response.json();

            if (!response.ok) {
                return this.showMessage(data.error || 'Login failed');
            }

            localStorage.setItem('optimismToken', data.token);
            localStorage.setItem('optimismUser', data.username);
            localStorage.setItem('optimismUserId', data.userId);

            this.showMessage('Access granted. Synchronizing...', false);
            setTimeout(() => {
                const nav = document.getElementById('nav-container');
                if (nav) nav.style.display = 'block';
                window.AppRouter.navigate('/home');
            }, 800);
        } catch (error) {
            this.showMessage('Connection error');
        }
    },

    logout() {
        localStorage.removeItem('optimismToken');
        localStorage.removeItem('optimismUser');
        localStorage.removeItem('optimismUserId');
        window.AppRouter.navigate('/login');
    },

    getToken() {
        const token = localStorage.getItem('optimismToken');
        if (!token) return null;

        // Basic expiry check
        try {
            const payload = JSON.parse(atob(token.split('.')[1]));
            if (Date.now() >= payload.exp * 1000) {
                this.logout();
                return null;
            }
        } catch (e) {
            return null;
        }

        return token;
    },

    async apiFetch(url, options = {}) {
        const token = this.getToken();
        const headers = {
            'Content-Type': 'application/json',
            ...options.headers
        };

        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        const response = await fetch(url, { ...options, headers });

        if (response.status === 401) {
            this.logout();
            throw new Error('Unauthorized');
        }

        return response;
    }
};
