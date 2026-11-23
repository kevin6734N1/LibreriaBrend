/**
 * brenda-chat.js - Widget de chat embebible para Libreria Brenda
 *
 * Web Component autocontenido con Shadow DOM (sin dependencias externas).
 * Aisla sus estilos para no chocar con style.css ni admin.css.
 *
 * Modos:
 *   mode="floating"  -> burbuja abajo a la derecha (index.jsp, tienda publica)
 *   mode="bar"       -> barrita/drawer inferior plegable (panel admin)
 *
 * Atributos:
 *   endpoint      (obligatorio) URL del servlet proxy que reenvia a n8n
 *   mode          "floating" | "bar"
 *   session-key   clave de sessionStorage para el sessionId por pestana
 *   title         titulo del widget
 *   placeholder   placeholder del input
 *   accent        color de acento (CSS)
 *
 * El sessionId vive en sessionStorage (uno por pestana) para que la memoria
 * de turno a turno —clave en la doble confirmacion del admin— no se mezcle
 * entre pestanas.
 */
class BrendaChatWidget extends HTMLElement {
  constructor() {
    super();
    this.attachShadow({ mode: 'open' });
    this._open = false;
    this._busy = false;
    this._sessionId = this._getOrCreateSessionId();
  }

  _getOrCreateSessionId() {
    const attrKey = this.getAttribute('session-key') || 'brenda_chat_sid';
    let sid = sessionStorage.getItem(attrKey);
    if (!sid) {
      sid = 'sid-' + Math.random().toString(36).slice(2, 10) + '-' + Date.now().toString(36);
      sessionStorage.setItem(attrKey, sid);
    }
    return sid;
  }

  connectedCallback() {
    this.render();
    this._bindEvents();
  }

  render() {
    const mode = this.getAttribute('mode') === 'bar' ? 'bar' : 'floating';
    const title = this.getAttribute('title') || 'Asistente Librería Brenda';
    const placeholder = this.getAttribute('placeholder') || 'Escribe tu consulta...';
    const accent = this.getAttribute('accent') || '#1d4ed8';

    this.shadowRoot.innerHTML = `
      <style>
        :host {
          --accent: ${accent};
          font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
          font-size: 14px;
        }
        * { box-sizing: border-box; }

        /* --- Modo flotante (index.jsp, abajo a la derecha) --- */
        .fab {
          position: fixed;
          right: 20px;
          bottom: 20px;
          z-index: 9990;
          display: inline-flex;
          align-items: center;
          gap: 8px;
          padding: 12px 16px;
          border: none;
          border-radius: 999px;
          background: var(--accent);
          color: #fff;
          font-weight: 600;
          cursor: pointer;
          box-shadow: 0 8px 24px rgba(0, 0, 0, 0.2);
        }
        .fab:hover { filter: brightness(1.06); }

        .panel-floating {
          position: fixed;
          right: 20px;
          bottom: 76px;
          z-index: 9991;
          width: min(370px, calc(100vw - 32px));
          height: 470px;
          display: none;
          flex-direction: column;
          background: #fff;
          border: 1px solid #e2e8f0;
          border-radius: 14px;
          box-shadow: 0 16px 40px rgba(15, 23, 42, 0.22);
          overflow: hidden;
        }
        .panel-floating.open { display: flex; }

        /* --- Modo barrita en dashboard admin (admin.jsp) --- */
        .bar-wrapper {
          position: fixed;
          right: 24px;
          bottom: 0;
          z-index: 9990;
          width: min(440px, calc(100vw - 48px));
          background: #fff;
          border: 1px solid #cbd5e1;
          border-bottom: none;
          border-radius: 12px 12px 0 0;
          box-shadow: 0 -6px 24px rgba(15, 23, 42, 0.14);
          overflow: hidden;
        }
        .bar-toggle {
          width: 100%;
          display: flex;
          align-items: center;
          justify-content: space-between;
          padding: 10px 14px;
          border: none;
          background: var(--accent);
          color: #fff;
          font-weight: 600;
          cursor: pointer;
        }
        .bar-body {
          display: none;
          flex-direction: column;
          height: 340px;
        }
        .bar-body.open { display: flex; }

        /* --- Elementos compartidos --- */
        .header {
          display: flex;
          align-items: center;
          justify-content: space-between;
          padding: 12px 14px;
          background: var(--accent);
          color: #fff;
          font-weight: 600;
        }
        .close-btn {
          background: transparent;
          border: none;
          color: #fff;
          font-size: 18px;
          cursor: pointer;
          line-height: 1;
        }
        .messages {
          flex: 1;
          padding: 12px;
          overflow-y: auto;
          display: flex;
          flex-direction: column;
          gap: 8px;
          background: #f8fafc;
        }
        .msg {
          max-width: 86%;
          padding: 9px 12px;
          border-radius: 10px;
          white-space: pre-line;
          word-wrap: break-word;
          line-height: 1.4;
        }
        .msg.user {
          align-self: flex-end;
          background: var(--accent);
          color: #fff;
        }
        .msg.bot {
          align-self: flex-start;
          background: #fff;
          color: #0f172a;
          border: 1px solid #e2e8f0;
        }
        .msg.error {
          align-self: flex-start;
          background: #fef2f2;
          color: #991b1b;
          border: 1px solid #fecaca;
        }
        .input-row {
          display: flex;
          gap: 6px;
          padding: 10px;
          border-top: 1px solid #e2e8f0;
          background: #fff;
        }
        .input-row input {
          flex: 1;
          padding: 8px 10px;
          border: 1px solid #cbd5e1;
          border-radius: 8px;
          outline: none;
        }
        .input-row input:focus { border-color: var(--accent); }
        .input-row button {
          padding: 8px 14px;
          border: none;
          border-radius: 8px;
          background: var(--accent);
          color: #fff;
          font-weight: 600;
          cursor: pointer;
        }
        .input-row button:disabled { opacity: 0.55; cursor: not-allowed; }
      </style>

      ${mode === 'floating' ? `
        <button type="button" class="fab" id="toggleBtn" aria-expanded="false">
          <span>💬</span>
          <span>${this._escape(title)}</span>
        </button>
        <section class="panel-floating" id="chatContainer" aria-label="${this._escape(title)}">
          <div class="header">
            <span>${this._escape(title)}</span>
            <button type="button" class="close-btn" id="closeBtn" aria-label="Cerrar">×</button>
          </div>
          <div class="messages" id="messages"></div>
          <form class="input-row" id="chatForm">
            <input type="text" id="msgInput" placeholder="${this._escape(placeholder)}" autocomplete="off" required />
            <button type="submit" id="sendBtn">Enviar</button>
          </form>
        </section>
      ` : `
        <div class="bar-wrapper">
          <button type="button" class="bar-toggle" id="toggleBtn" aria-expanded="false">
            <span>🤖 ${this._escape(title)}</span>
            <span id="barChevron">▲</span>
          </button>
          <div class="bar-body" id="chatContainer">
            <div class="messages" id="messages"></div>
            <form class="input-row" id="chatForm">
              <input type="text" id="msgInput" placeholder="${this._escape(placeholder)}" autocomplete="off" required />
              <button type="submit" id="sendBtn">Enviar</button>
            </form>
          </div>
        </div>
      `}
    `;
  }

  _bindEvents() {
    const toggleBtn = this.shadowRoot.getElementById('toggleBtn');
    const closeBtn = this.shadowRoot.getElementById('closeBtn');
    const form = this.shadowRoot.getElementById('chatForm');

    toggleBtn?.addEventListener('click', () => this._setOpen(!this._open));
    closeBtn?.addEventListener('click', () => this._setOpen(false));
    form?.addEventListener('submit', (e) => this._onSubmit(e));
  }

  _setOpen(value) {
    this._open = value;
    const container = this.shadowRoot.getElementById('chatContainer');
    const toggleBtn = this.shadowRoot.getElementById('toggleBtn');
    const chevron = this.shadowRoot.getElementById('barChevron');

    container?.classList.toggle('open', this._open);
    toggleBtn?.setAttribute('aria-expanded', String(this._open));
    if (chevron) chevron.textContent = this._open ? '▼' : '▲';

    if (this._open) {
      setTimeout(() => this.shadowRoot.getElementById('msgInput')?.focus(), 50);
    }
  }

  _appendMessage(text, type) {
    const box = this.shadowRoot.getElementById('messages');
    if (!box) return;
    const div = document.createElement('div');
    div.className = `msg ${type}`;
    div.textContent = text;
    box.appendChild(div);
    box.scrollTop = box.scrollHeight;
    return div;
  }

  async _onSubmit(e) {
    e.preventDefault();
    if (this._busy) return;

    const input = this.shadowRoot.getElementById('msgInput');
    const sendBtn = this.shadowRoot.getElementById('sendBtn');
    const endpoint = this.getAttribute('endpoint');
    const message = input?.value.trim();

    if (!message || !endpoint) return;

    input.value = '';
    this._appendMessage(message, 'user');
    const typingEl = this._appendMessage('Consultando...', 'bot');
    this._busy = true;
    if (sendBtn) sendBtn.disabled = true;

    try {
      const res = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          sessionId: this._sessionId,
          message
        })
      });

      const data = await res.json().catch(() => ({}));
      typingEl.remove();

      if (!res.ok || data.ok === false) {
        this._appendMessage(data.error || `Error HTTP ${res.status}`, 'error');
      } else {
        this._appendMessage(data.reply || 'Sin respuesta del asistente.', 'bot');
      }
    } catch (_) {
      typingEl.remove();
      this._appendMessage('No se pudo conectar con el servicio de asistencia.', 'error');
    } finally {
      this._busy = false;
      if (sendBtn) sendBtn.disabled = false;
      input?.focus();
    }
  }

  _escape(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }
}

if (!customElements.get('brenda-chat')) {
  customElements.define('brenda-chat', BrendaChatWidget);
}