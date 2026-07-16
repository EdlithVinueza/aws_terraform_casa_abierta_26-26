<template>
  <div class="login-page">
    
    <!-- Lado Izquierdo: Bienvenida y QR -->
    <div class="split-left slide-in-left">
      <div class="welcome-content">
        
        <!-- Fila de Encabezado: Logos y Texto en el centro -->
        <div class="header-row fade-in-up delay-1">
          <img :src="'/logo_uce.png'" alt="Logo UCE" class="logo-img" @error="handleImageError" />
          
          <div class="hero-text">
            <h1 class="text-neon-cyan">Casa Abierta 2026</h1>
            <h2 class="text-neon-purple">Carrera de Computación</h2>
            <p>Descubre el poder de la infraestructura como código. Aprovisiona servidores reales en AWS en tiempo récord.</p>
          </div>

          <img :src="'/logo_carrera.png'" alt="Logo Carrera" class="logo-img" @error="handleImageError" />
        </div>
        
        <!-- Sección del QR -->
        <div class="qr-section fade-in-up delay-4">
          <span class="qr-icon">📱¡Pruébalo ahora! 📱</span>
          <div class="qr-box">
            <QrcodeVue :value="networkIp" :size="260" level="H" foreground="#05070c" background="#ffffff" class="qr-canvas" />
          </div>
        </div>

      </div>
    </div>

    <!-- Lado Derecho: Formulario de Login -->
    <div class="split-right slide-in-right delay-2">
      <div class="login-wrapper">
        <div class="login-card glass-panel premium-shadow">
          <div class="card-header">
            <div class="pulse-dot-container"><span class="pulse-dot"></span></div>
            <h2 class="text-neon-cyan">CloudLauncher</h2>
            <p>Accede para desplegar tu infraestructura</p>
          </div>

          <form @submit.prevent="handleSubmit" class="login-form">
            <div class="input-group slide-up delay-3">
              <label for="email">Correo Electrónico</label>
              <input 
                type="email" 
                id="email" 
                v-model="email" 
                required 
                placeholder="tu@correo.com"
                class="input-cyber"
              />
            </div>

            <!-- Solo mostrar si NO es el correo de admin -->
            <div v-if="!isAdminEmail" class="input-group slide-up delay-4">
              <label for="name">Tu Nombre</label>
              <input 
                type="text" 
                id="name" 
                v-model="displayName" 
                :required="!isAdminEmail" 
                placeholder="Escribe tu nombre"
                class="input-cyber"
              />
            </div>

            <!-- Solo mostrar si ES el correo de admin -->
            <div v-if="isAdminEmail" class="input-group slide-up delay-4">
              <label for="password">Contraseña de Administrador</label>
              <input 
                type="password" 
                id="password" 
                v-model="password" 
                required 
                placeholder="••••••••"
                class="input-cyber"
              />
            </div>

            <div v-if="error" class="error-msg slide-up">
              ⚠️ {{ error }}
            </div>

            <div class="slide-up delay-5 action-container">
              <button type="submit" :disabled="loading" class="btn-cyber w-full btn-glow">
                <span v-if="loading" class="loading-spinner"></span>
                <span v-if="loading">Conectando...</span>
                <span v-else>{{ isAdminEmail ? '⚙️ Entrar como Admin' : '🚀 Comenzar Experiencia' }}</span>
              </button>
            </div>
          </form>
          
        </div>
      </div>
    </div>
    
    <!-- Background Decorators -->
    <div class="bg-orb orb-1"></div>
    <div class="bg-orb orb-2"></div>
  </div>
</template>

<script>
import { mapStores } from 'pinia';
import { useAuthStore } from '../stores/auth';
import QrcodeVue from 'qrcode.vue';

export default {
  components: {
    QrcodeVue
  },
  data() {
    return {
      email: '',
      displayName: '',
      password: '',
      error: '',
      loading: false,
      networkIp: 'http://192.168.18.3:5173'
    };
  },
  computed: {
    ...mapStores(useAuthStore),
    isAdminEmail() {
      return this.email.trim().toLowerCase() === 'admin@casabierta.com';
    }
  },
  mounted() {
    // Detectar IP o Dominio automáticamente de la URL actual
    this.networkIp = window.location.origin;
  },
  methods: {
    handleImageError(event) {
      event.target.style.display = 'none';
    },
    async handleSubmit() {
      this.error = '';
      this.loading = true;
      
      try {
        const success = await this.authStore.login(
          this.email, 
          this.isAdminEmail ? 'Admin' : this.displayName, 
          this.isAdminEmail ? this.password : null
        );
        
        if (success) {
          if (this.authStore.isAdmin) {
            this.$router.push('/admin');
          } else {
            this.$router.push('/');
          }
        }
      } catch (err) {
        this.error = err.response?.data || 'Acceso incorrecto. Verifica tus datos.';
      } finally {
        this.loading = false;
      }
    }
  }
}
</script>

<style scoped>
/* Contenedor Principal (Split Layout) */
.login-page {
  display: flex;
  flex-direction: row;
  height: 100vh;
  width: 100vw;
  margin: 0;
  padding: 0;
  overflow: hidden;
  position: absolute;
  top: 0;
  left: 0;
  background: radial-gradient(circle at bottom right, #0a0f1d, #05070c);
}

/* Decoradores de Fondo Estilo Cyberpunk */
.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(100px);
  z-index: 0;
  pointer-events: none;
}
.orb-1 {
  width: 400px;
  height: 400px;
  background: rgba(6, 182, 212, 0.15);
  top: -100px;
  left: -100px;
}
.orb-2 {
  width: 500px;
  height: 500px;
  background: rgba(139, 92, 246, 0.1);
  bottom: -200px;
  right: 10%;
}

/* Lado Izquierdo (Info y QR) */
.split-left {
  flex: 2.2;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  z-index: 1;
  border-right: 1px solid rgba(255,255,255,0.05);
  background: linear-gradient(135deg, rgba(6, 182, 212, 0.03) 0%, transparent 100%);
}

.welcome-content {
  width: 90%;
  max-width: 1000px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 30px;
}

.header-row {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  gap: 20px;
}

.logo-img {
  height: 150px;
  width: 150px;
  object-fit: cover;
  border-radius: 100%;
  filter: drop-shadow(0 0 15px rgba(255, 255, 255, 0.1));
  background: white; /* helps if transparent logos */
  flex-shrink: 0;
}

.hero-text {
  flex: 1;
}

.hero-text h1 {
  font-size: 2.8rem;
  font-weight: 900;
  line-height: 1.1;
  letter-spacing: -1px;
  margin-bottom: 10px;
  text-shadow: 0 0 20px rgba(6, 182, 212, 0.3);
}

.hero-text h2 {
  font-size: 1.6rem;
  font-weight: 600;
  margin-bottom: 20px;
  opacity: 0.9;
}

.hero-text p {
  font-size: 1.1rem;
  color: var(--text-secondary);
  line-height: 1.6;
}

.qr-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
  background: rgba(15, 23, 42, 0.5);
  padding: 25px 35px;
  border-radius: 20px;
  border: 1px solid rgba(6, 182, 212, 0.2);
  box-shadow: 0 10px 30px rgba(0,0,0,0.3);
  backdrop-filter: blur(10px);
}

.qr-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 5px;
}

.qr-icon {
  font-size: 2.5rem;
  margin-bottom: 5px;
}

.qr-info p {
  font-size: 1.1rem;
  line-height: 1.4;
  color: var(--text-primary);
  margin: 0;
}

.qr-info strong {
  color: var(--primary);
  font-size: 1.3rem;
}

.qr-box-glow {
  padding: 3px;
  background: linear-gradient(135deg, var(--primary), var(--secondary));
  border-radius: 12px;
  box-shadow: 0 0 20px rgba(6, 182, 212, 0.4);
  margin-bottom: 5px;
}

.qr-box {
  background: #fff;
  padding: 10px;
  border-radius: 9px;
  display: flex;
}

.ip-badge {
  background: var(--primary);
  color: #000;
  font-weight: 800;
  font-family: var(--font-mono);
  font-size: 0.95rem;
  padding: 6px 16px;
  border-radius: 10px;
  box-shadow: 0 4px 10px rgba(0,0,0,0.5);
  margin-top: 10px;
}


/* Lado Derecho (Login Form) */
.split-right {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
  z-index: 1;
}

.login-wrapper {
  width: 100%;
  max-width: 450px;
}

.login-card {
  padding: 40px;
  border-radius: 24px;
  background: rgba(15, 23, 42, 0.6);
  border: 1px solid rgba(255,255,255,0.05);
}

.premium-shadow {
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5), 0 0 0 1px rgba(255,255,255,0.02);
  backdrop-filter: blur(20px);
}

.card-header {
  text-align: left;
  margin-bottom: 35px;
}

.pulse-dot-container {
  margin-bottom: 15px;
}
.pulse-dot {
  display: inline-block;
  width: 12px;
  height: 12px;
  background-color: var(--secondary);
  border-radius: 50%;
  box-shadow: 0 0 15px var(--secondary-glow);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(6, 182, 212, 0.7); }
  70% { transform: scale(1.1); box-shadow: 0 0 0 10px rgba(6, 182, 212, 0); }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(6, 182, 212, 0); }
}

.card-header h2 {
  font-size: 2.2rem;
  font-weight: 800;
  margin-bottom: 5px;
}

.card-header p {
  color: var(--text-secondary);
  font-size: 0.95rem;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 22px;
  width: 100%;
}

.input-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.input-group label {
  font-size: 0.85rem;
  text-transform: uppercase;
  letter-spacing: 1px;
  color: var(--text-secondary);
  margin-bottom: 2px;
}

.input-cyber {
  width: 100%;
  box-sizing: border-box;
  background: rgba(0,0,0,0.3);
  border: 1px solid rgba(255,255,255,0.1);
  padding: 14px 16px;
  border-radius: 12px;
  font-size: 1rem;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  color: #fff;
}

.input-cyber:focus {
  background: rgba(0,0,0,0.5);
  border-color: var(--primary);
  box-shadow: 0 0 0 4px rgba(139, 92, 246, 0.1);
  outline: none;
}

.action-container {
  margin-top: 10px;
}

.btn-glow {
  padding: 16px;
  font-size: 1.05rem;
  font-weight: 700;
  border-radius: 12px;
  box-shadow: 0 10px 20px rgba(139, 92, 246, 0.2);
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
}

.loading-spinner {
  width: 20px;
  height: 20px;
  border: 3px solid rgba(255,255,255,0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin { 100% { transform: rotate(360deg); } }

.error-msg {
  color: #fca5a5;
  background: rgba(239, 110, 110, 0.15);
  padding: 10px;
  border-radius: 8px;
  font-size: 0.85rem;
  border: 1px solid rgba(239, 68, 68, 0.3);
}

.card-footer {
  margin-top: 35px;
  text-align: center;
  font-size: 0.8rem;
  color: var(--text-muted);
  font-family: var(--font-mono);
}

/* Animaciones */
.slide-in-left {
  animation: slideInLeft 0.8s cubic-bezier(0.16, 1, 0.3, 1) forwards;
}
.slide-in-right {
  animation: slideInRight 0.8s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  opacity: 0;
}
.fade-in-up {
  animation: fadeInUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  opacity: 0;
  transform: translateY(20px);
}
.slide-up {
  animation: slideUp 0.5s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  opacity: 0;
  transform: translateY(15px);
}
.fade-in {
  animation: fadeIn 0.8s ease forwards;
  opacity: 0;
}

.delay-1 { animation-delay: 0.1s; }
.delay-2 { animation-delay: 0.2s; }
.delay-3 { animation-delay: 0.3s; }
.delay-4 { animation-delay: 0.4s; }
.delay-5 { animation-delay: 0.5s; }
.delay-6 { animation-delay: 0.6s; }

@keyframes slideInLeft {
  from { opacity: 0; transform: translateX(-50px); }
  to { opacity: 1; transform: translateX(0); }
}
@keyframes slideInRight {
  from { opacity: 0; transform: translateX(50px); }
  to { opacity: 1; transform: translateX(0); }
}
@keyframes fadeInUp {
  to { opacity: 1; transform: translateY(0); }
}
@keyframes slideUp {
  to { opacity: 1; transform: translateY(0); }
}
@keyframes fadeIn {
  to { opacity: 1; }
}

/* Responsividad para Móviles (Se vuelve vertical si la pantalla es pequeña) */
@media (max-width: 900px) {
  .login-page {
    flex-direction: column;
    overflow-y: auto;
    overflow-x: hidden;
    position: relative;
    height: auto;
    min-height: 100vh;
  }
  .split-left {
    display: none; /* Ocultar en celulares tal como se solicitó */
  }
  .split-right {
    padding: 30px 20px;
    width: 100%;
    flex: 1;
    justify-content: center;
  }
  .hero-text h1 {
    font-size: 2.2rem;
  }
  .qr-showcase {
    flex-direction: column;
    text-align: center;
  }
}
</style>
