import { defineStore } from 'pinia';
import axios from 'axios';

// Usar ruta relativa /api para enrutamiento automatico via Vite proxy
const API_BASE = '/api';

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: JSON.parse(localStorage.getItem('cl_user')) || null,
    loading: false,
    error: null,
    isDeploying: false,
  }),
  getters: {
    isAuthenticated: (state) => !!state.user,
    isAdmin: (state) => state.user?.isAdmin || state.user?.admin || false,
    userId: (state) => state.user?.id || null,
  },
  actions: {
    async login(email, displayName, password = null) {
      this.loading = true;
      this.error = null;
      try {
        const response = await axios.post(`${API_BASE}/auth/login`, {
          email,
          displayName,
          password
        });
        
        this.user = response.data;
        localStorage.setItem('cl_user', JSON.stringify(this.user));
        return true;
      } catch (err) {
        this.error = err.response?.data || 'Error al iniciar sesión';
        throw err;
      } finally {
        this.loading = false;
      }
    },
    logout() {
      this.user = null;
      localStorage.removeItem('cl_user');
    },
    setDeploying(status) {
      this.isDeploying = status;
    }
  }
});
