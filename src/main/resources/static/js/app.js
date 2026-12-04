/* ============================================================
   AlumniConnect — Frontend interactions
   ============================================================ */
(function () {
    'use strict';

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';

    function csrfHeaders(extra) {
        const headers = Object.assign({ 'X-Requested-With': 'XMLHttpRequest' }, extra || {});
        if (csrfToken) headers[csrfHeader] = csrfToken;
        return headers;
    }

    /* ---------- Sidebar ---------- */
    function initSidebar() {
        const toggle = document.getElementById('sidebarToggle');
        const backdrop = document.getElementById('sidebarBackdrop');
        const close = document.getElementById('sidebarClose');
        const open = () => document.body.classList.add('sidebar-open');
        const shut = () => document.body.classList.remove('sidebar-open');
        toggle?.addEventListener('click', open);
        backdrop?.addEventListener('click', shut);
        close?.addEventListener('click', shut);
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') shut();
        });
    }

    /* ---------- Navbar shadow ---------- */
    function initNavShadow() {
        const nav = document.querySelector('.site-nav');
        if (!nav) return;
        const onScroll = () => nav.classList.toggle('scrolled', window.scrollY > 8);
        onScroll();
        window.addEventListener('scroll', onScroll, { passive: true });
    }

    /* ---------- Reveal on scroll ---------- */
    function initReveal() {
        const elements = document.querySelectorAll('.reveal');
        if (!elements.length) return;
        if (!('IntersectionObserver' in window)) {
            elements.forEach((el) => el.classList.add('visible'));
            return;
        }
        const observer = new IntersectionObserver((entries) => {
            entries.forEach((entry) => {
                if (entry.isIntersecting) {
                    entry.target.classList.add('visible');
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.08 });
        elements.forEach((el) => observer.observe(el));
    }

    /* ---------- Password visibility ---------- */
    function initPasswordToggles() {
        document.querySelectorAll('[data-toggle-password]').forEach((button) => {
            button.addEventListener('click', () => {
                const target = document.getElementById(button.getAttribute('data-toggle-password'));
                if (!target) return;
                const showing = target.type === 'text';
                target.type = showing ? 'password' : 'text';
                const icon = button.querySelector('i');
                if (icon) icon.className = showing ? 'bi bi-eye' : 'bi bi-eye-slash';
                button.setAttribute('aria-label', showing ? 'Show password' : 'Hide password');
            });
        });
    }

    /* ---------- Flash messages ---------- */
    function initFlash() {
        document.querySelectorAll('.flash').forEach((flash) => {
            const close = flash.querySelector('.close');
            close?.addEventListener('click', () => flash.remove());
            window.setTimeout(() => {
                flash.style.transition = 'opacity .3s ease, transform .3s ease';
                flash.style.opacity = '0';
                flash.style.transform = 'translateX(16px)';
                window.setTimeout(() => flash.remove(), 320);
            }, 6000);
        });
    }

    /* ---------- Form loading state ---------- */
    function initFormLoading() {
        document.querySelectorAll('form').forEach((form) => {
            form.addEventListener('submit', (event) => {
                if (event.defaultPrevented) return;
                if (form.dataset.confirm && form.dataset.confirmed !== 'true') {
                    return; // handled by confirm modal
                }
                const submitter = form.querySelector('button[type="submit"]:not([formnovalidate])');
                if (submitter && !submitter.dataset.loading) {
                    submitter.dataset.originalHtml = submitter.innerHTML;
                    submitter.dataset.loading = 'true';
                    submitter.disabled = true;
                    submitter.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>' +
                        (submitter.dataset.loadingText || 'Working…');
                }
            });
        });
    }

    /* ---------- Confirmation modal ---------- */
    function initConfirmations() {
        const modalEl = document.getElementById('confirmModal');
        if (!modalEl || !window.bootstrap) return;
        const modal = new bootstrap.Modal(modalEl);
        const messageEl = modalEl.querySelector('[data-confirm-message]');
        const okButton = modalEl.querySelector('[data-confirm-ok]');
        let pendingForm = null;

        document.addEventListener('submit', (event) => {
            const form = event.target;
            if (!(form instanceof HTMLFormElement) || !form.dataset.confirm) return;
            if (form.dataset.confirmed === 'true') return;
            event.preventDefault();
            pendingForm = form;
            if (messageEl) messageEl.textContent = form.dataset.confirm;
            modal.show();
        });

        okButton?.addEventListener('click', () => {
            if (!pendingForm) return;
            pendingForm.dataset.confirmed = 'true';
            modal.hide();
            if (pendingForm.requestSubmit) {
                pendingForm.requestSubmit();
            } else {
                pendingForm.submit();
            }
            pendingForm = null;
        });

        modalEl.addEventListener('hidden.bs.modal', () => { pendingForm = null; });
    }

    /* ---------- Character counters ---------- */
    function initCounters() {
        document.querySelectorAll('[data-counter]').forEach((field) => {
            const target = document.querySelector(field.getAttribute('data-counter'));
            if (!target) return;
            const max = field.getAttribute('maxlength') || 2000;
            const update = () => {
                target.textContent = `${field.value.length} / ${max}`;
                target.classList.toggle('text-danger', field.value.length > max * 0.95);
            };
            field.addEventListener('input', update);
            update();
        });
    }

    /* ---------- File input labels ---------- */
    function initFileInputs() {
        document.querySelectorAll('input[type="file"][data-file-label]').forEach((input) => {
            input.addEventListener('change', () => {
                const label = document.querySelector(input.getAttribute('data-file-label'));
                if (!label) return;
                if (input.files && input.files[0]) {
                    label.textContent = input.files[0].name;
                    label.classList.add('text-navy', 'fw-600');
                } else {
                    label.textContent = input.getAttribute('data-empty-label') || 'No file selected';
                    label.classList.remove('text-navy', 'fw-600');
                }
            });
        });
    }

    /* ---------- AJAX likes ---------- */
    function initLikes() {
        document.querySelectorAll('[data-like-url]').forEach((button) => {
            button.addEventListener('click', async (event) => {
                event.preventDefault();
                if (button.dataset.busy === 'true') return;
                button.dataset.busy = 'true';
                const icon = button.querySelector('i');
                const countEl = button.querySelector('.like-count');
                try {
                    const response = await fetch(button.getAttribute('data-like-url'), {
                        method: 'POST',
                        headers: csrfHeaders({ 'Accept': 'application/json' }),
                        credentials: 'same-origin'
                    });
                    if (!response.ok) throw new Error('Request failed');
                    const data = await response.json();
                    button.classList.toggle('liked', data.liked);
                    if (icon) icon.className = data.liked ? 'bi bi-hand-thumbs-up-fill' : 'bi bi-hand-thumbs-up';
                    if (countEl) countEl.textContent = data.count;
                    button.setAttribute('aria-pressed', data.liked ? 'true' : 'false');
                } catch (error) {
                    window.location.reload();
                } finally {
                    button.dataset.busy = 'false';
                }
            });
        });
    }

    /* ---------- Chat ---------- */
    function initChat() {
        const messagesEl = document.getElementById('chatMessages');
        if (!messagesEl) return;
        const url = messagesEl.getAttribute('data-conversation-url');
        const currentUserId = Number(messagesEl.getAttribute('data-current-user-id'));
        const form = document.getElementById('chatForm');
        const textarea = form?.querySelector('textarea');

        const scrollToBottom = (smooth) => {
            messagesEl.scrollTo({ top: messagesEl.scrollHeight, behavior: smooth ? 'smooth' : 'auto' });
        };
        scrollToBottom(false);

        textarea?.addEventListener('input', () => {
            textarea.style.height = 'auto';
            textarea.style.height = Math.min(textarea.scrollHeight, 120) + 'px';
        });
        textarea?.addEventListener('keydown', (event) => {
            if (event.key === 'Enter' && !event.shiftKey) {
                event.preventDefault();
                form.requestSubmit();
            }
        });

        let lastAt = messagesEl.getAttribute('data-last-at') || '';
        let polling = false;

        function appendMessage(message) {
            const wrap = document.createElement('div');
            wrap.className = 'msg ' + (message.senderId === currentUserId ? 'out' : 'in');
            const bubble = document.createElement('div');
            bubble.className = 'bubble';
            bubble.textContent = message.content;
            const stamp = document.createElement('div');
            stamp.className = 'stamp';
            stamp.textContent = new Date(message.sentAt).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
            wrap.appendChild(bubble);
            wrap.appendChild(stamp);
            messagesEl.appendChild(wrap);
        }

        async function poll() {
            if (!url || polling || document.hidden) return;
            polling = true;
            try {
                const params = lastAt ? '?after=' + encodeURIComponent(lastAt) : '';
                const response = await fetch(url + params, {
                    headers: csrfHeaders({ 'Accept': 'application/json' }),
                    credentials: 'same-origin'
                });
                if (!response.ok) return;
                const data = await response.json();
                if (data.messages && data.messages.length) {
                    data.messages.forEach((message) => {
                        appendMessage(message);
                        if (!lastAt || message.sentAt > lastAt) lastAt = message.sentAt;
                    });
                    messagesEl.setAttribute('data-last-at', lastAt);
                    scrollToBottom(true);
                }
            } catch (error) {
                /* silent — retry on next tick */
            } finally {
                polling = false;
            }
        }

        window.setInterval(poll, 6000);
    }

    /* ---------- Notification polling ---------- */
    function initNotificationPolling() {
        const badge = document.getElementById('notificationBadge');
        const messageBadge = document.getElementById('messageBadge');
        if (!badge && !messageBadge) return;
        const poll = async () => {
            if (document.hidden) return;
            try {
                const response = await fetch('/api/notifications/unread', {
                    headers: { 'Accept': 'application/json' },
                    credentials: 'same-origin'
                });
                if (!response.ok) return;
                const data = await response.json();
                if (badge) {
                    badge.textContent = data.count > 99 ? '99+' : data.count;
                    badge.style.display = data.count > 0 ? 'flex' : 'none';
                }
            } catch (error) {
                /* ignore */
            }
        };
        window.setInterval(poll, 45000);
    }

    /* ---------- Client-side table filter ---------- */
    function initTableFilters() {
        document.querySelectorAll('[data-table-filter]').forEach((input) => {
            const table = document.querySelector(input.getAttribute('data-table-filter'));
            if (!table) return;
            input.addEventListener('input', () => {
                const term = input.value.toLowerCase().trim();
                table.querySelectorAll('tbody tr').forEach((row) => {
                    row.style.display = row.textContent.toLowerCase().includes(term) ? '' : 'none';
                });
            });
        });
    }

    /* ---------- Copy buttons ---------- */
    function initCopyButtons() {
        document.querySelectorAll('[data-copy]').forEach((button) => {
            button.addEventListener('click', async () => {
                const value = button.getAttribute('data-copy');
                try {
                    await navigator.clipboard.writeText(value);
                    const original = button.innerHTML;
                    button.innerHTML = '<i class="bi bi-check2"></i> Copied';
                    window.setTimeout(() => { button.innerHTML = original; }, 1600);
                } catch (error) {
                    /* ignore */
                }
            });
        });
    }

    /* ---------- Bootstrap tooltips ---------- */
    function initTooltips() {
        if (!window.bootstrap) return;
        document.querySelectorAll('[data-bs-toggle="tooltip"]').forEach((el) => new bootstrap.Tooltip(el));
    }

    /* ---------- Profile ring ---------- */
    function initProgressRings() {
        document.querySelectorAll('.progress-ring[data-percent]').forEach((ring) => {
            ring.style.setProperty('--p', ring.getAttribute('data-percent'));
        });
    }

    /* ---------- Image preview ---------- */
    function initImagePreview() {
        document.querySelectorAll('input[type="file"][data-preview]').forEach((input) => {
            input.addEventListener('change', () => {
                const preview = document.querySelector(input.getAttribute('data-preview'));
                if (!preview || !input.files || !input.files[0]) return;
                preview.src = URL.createObjectURL(input.files[0]);
                preview.classList.remove('d-none');
            });
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        initSidebar();
        initNavShadow();
        initReveal();
        initPasswordToggles();
        initFlash();
        initFormLoading();
        initConfirmations();
        initCounters();
        initFileInputs();
        initLikes();
        initChat();
        initNotificationPolling();
        initTableFilters();
        initCopyButtons();
        initTooltips();
        initProgressRings();
        initImagePreview();
    });
})();
