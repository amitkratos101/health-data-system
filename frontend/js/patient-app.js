/**
 * Patient Portal Controller — strictly self-scoped (server enforces ownership).
 */
const PatientApp = {
    dashboard: null,
    reports: [],
    records: [],
    appointments: [],
    aiExplanations: [],
    aiSelectedFile: null,
    aiLastReport: null,

    init() {
        this.checkAuth();
        this.setupUserUI();
        this.setupEventListeners();
        const params = new URLSearchParams(window.location.search);
        this.switchTab(params.get('tab') || 'dashboard');
    },

    currentUser() {
        try { return JSON.parse(localStorage.getItem('health_user') || 'null'); }
        catch (e) { return null; }
    },

    checkAuth() {
        const user = this.currentUser();
        if (!user) {
            window.location.href = 'login.html';
        } else if (user.role !== 'PATIENT') {
            window.location.href = 'index.html';
        }
    },

    setupUserUI() {
        const user = this.currentUser();
        if (!user) return;
        const nameEl = document.getElementById('patientUserName');
        const roleEl = document.getElementById('patientUserRole');
        if (nameEl) nameEl.textContent = user.username;
        if (roleEl) {
            roleEl.textContent = 'PATIENT';
            roleEl.className = 'user-role role-patient';
        }
    },

    setupEventListeners() {
        document.querySelectorAll('.sidebar-nav .nav-link').forEach(link => {
            link.addEventListener('click', (e) => {
                e.preventDefault();
                this.switchTab(link.getAttribute('data-tab'));
            });
        });
        document.querySelectorAll('.btn-logout').forEach(btn => {
            btn.addEventListener('click', () => this.logout());
        });
        const aiFile = document.getElementById('patientAiFile');
        if (aiFile) {
            aiFile.addEventListener('change', () => {
                this.aiSelectedFile = aiFile.files[0] || null;
                const label = document.getElementById('patientAiFileLabel');
                if (label) label.textContent = this.aiSelectedFile ? this.formatFileSize(this.aiSelectedFile.size) : 'No PDF selected';
                document.getElementById('patientAiAnalyzeBtn').disabled = !this.aiSelectedFile;
            });
        }
    },

    async logout() {
        if (confirm('Are you sure you want to log out?')) {
            try { await api.auth.logout(); } catch (e) { /* proceed with local logout */ }
            localStorage.removeItem('health_user');
            window.location.href = 'login.html';
        }
    },

    switchTab(tabName) {
        document.querySelectorAll('.sidebar-nav .nav-link').forEach(link =>
            link.classList.toggle('active', link.getAttribute('data-tab') === tabName));
        document.querySelectorAll('.tab-content-panel').forEach(panel =>
            panel.style.display = panel.id === `tab-${tabName}` ? 'block' : 'none');
        const titles = {
            dashboard: 'My Health Overview',
            profile: 'My Profile',
            history: 'My Medical History',
            reports: 'My Medical Reports',
            'ai-assistant': 'AI Report Assistant'
        };
        const title = document.getElementById('pageTitle');
        if (title) title.textContent = titles[tabName] || 'Patient Portal';

        if (tabName === 'dashboard') this.loadDashboard();
        if (tabName === 'profile') this.loadProfile();
        if (tabName === 'history') this.loadHistory();
        if (tabName === 'reports') this.loadReports();
        if (tabName === 'ai-assistant') this.loadAIAssistant();
    },

    async loadDashboard() {
        try {
            const [dashRes, aiRes] = await Promise.all([
                api.patient.getDashboard(),
                api.ai.getSavedReports()
            ]);
            this.dashboard = dashRes.data;
            this.aiExplanations = aiRes.data || [];
            const d = this.dashboard;
            document.getElementById('pStatRecords').textContent = d.recordCount || 0;
            document.getElementById('pStatAppointments').textContent = d.appointmentCount || 0;
            document.getElementById('pStatReports').textContent = d.reportCount || 0;
            document.getElementById('pStatExplanations').textContent = this.aiExplanations.length;

            const profile = d.profile || {};
            document.getElementById('pWelcomeName').textContent = profile.patientName || this.currentUser()?.username || 'Patient';
            document.getElementById('pOverviewProfile').innerHTML = `
                <div class="row g-2 small">
                    <div class="col-sm-6"><span class="text-muted">Patient ID:</span> <strong>#${profile.id || '-'}</strong></div>
                    <div class="col-sm-6"><span class="text-muted">Age:</span> <strong>${this.escapeHtml(String(profile.age ?? '-'))}</strong></div>
                    <div class="col-sm-6"><span class="text-muted">Gender:</span> <strong>${this.escapeHtml(profile.gender || '-')}</strong></div>
                    <div class="col-sm-6"><span class="text-muted">Phone:</span> <strong>${this.escapeHtml(profile.phone || '-')}</strong></div>
                </div>`;

            const appts = await api.patient.getAppointments();
            this.appointments = appts.data || [];
            const apptBody = document.getElementById('pOverviewAppointments');
            if (apptBody) {
                apptBody.innerHTML = this.appointments.length === 0
                    ? '<p class="text-muted small mb-0">No appointments scheduled.</p>'
                    : this.appointments.slice(0, 5).map(a => `
                        <div class="d-flex justify-content-between align-items-center border-bottom py-2 small">
                            <div><strong>${this.escapeHtml(a.appointmentDate)}</strong> · ${this.escapeHtml(a.appointmentTime)}<br>
                            <span class="text-muted">${this.escapeHtml(a.description || 'Consultation')}</span></div>
                            <span class="badge-status status-${(a.status || '').toLowerCase()}">${this.escapeHtml(a.status)}</span>
                        </div>`).join('');
            }
        } catch (error) {
            this.handleAuthError(error);
            this.showToast(error.message || 'Failed to load dashboard', 'danger');
        }
    },

    async loadProfile() {
        try {
            const res = await api.patient.getProfile();
            const p = res.data;
            document.getElementById('editPatientId').value = p.id;
            document.getElementById('editPatientName').value = p.patientName || '';
            document.getElementById('editAge').value = p.age ?? '';
            document.getElementById('editGender').value = p.gender || '';
            document.getElementById('editPhone').value = p.phone || '';
            document.getElementById('editEmail').value = p.email || '';
            document.getElementById('editAddress').value = p.address || '';
        } catch (error) {
            this.handleAuthError(error);
            this.showToast(error.message || 'Failed to load profile', 'danger');
        }
    },

    async saveProfile() {
        try {
            await api.patient.updateProfile({
                patientName: document.getElementById('editPatientName').value.trim(),
                age: parseInt(document.getElementById('editAge').value, 10),
                gender: document.getElementById('editGender').value,
                phone: document.getElementById('editPhone').value.trim(),
                email: document.getElementById('editEmail').value.trim() || null,
                address: document.getElementById('editAddress').value.trim() || null
            });
            this.showToast('Profile updated successfully', 'success');
            this.loadProfile();
        } catch (error) {
            this.showToast(error.message || 'Could not update profile', 'danger');
        }
    },

    async loadHistory() {
        try {
            const res = await api.patient.getRecords();
            this.records = res.data || [];
            const el = document.getElementById('pMedicalHistory');
            if (!el) return;
            el.innerHTML = this.records.length === 0
                ? '<div class="text-center py-4 text-muted">No medical records yet.</div>'
                : this.records.map(r => `
                    <div class="border-start border-3 border-primary ps-3 py-2 mb-3">
                        <div class="d-flex justify-content-between align-items-center">
                            <strong><i class="bi bi-calendar-event me-1"></i>${this.escapeHtml(r.visitDate)}</strong>
                            <span class="badge bg-primary-subtle text-primary">Visit Record</span>
                        </div>
                        <p class="small text-secondary mt-2 mb-0">${this.escapeHtml(r.medicalNotes)}</p>
                    </div>`).join('');
        } catch (error) {
            this.handleAuthError(error);
            this.showToast(error.message || 'Failed to load medical history', 'danger');
        }
    },

    async loadReports() {
        try {
            const res = await api.patient.getReports();
            this.reports = res.data || [];
            const tbody = document.getElementById('pReportsTableBody');
            if (!tbody) return;
            if (this.reports.length === 0) {
                tbody.innerHTML = '<tr><td colspan="5" class="text-center py-4 text-muted">No medical reports uploaded yet.</td></tr>';
                return;
            }
            tbody.innerHTML = this.reports.map(r => {
                const icon = r.reportType === 'PDF' ? 'bi-file-earmark-pdf-fill text-danger' : 'bi-file-earmark-image-fill text-primary';
                const explainBtn = r.reportType === 'PDF'
                    ? `<button class="btn btn-sm btn-outline-primary me-1" onclick="PatientApp.explainUploadedReport(${r.id})" title="Explain with AI"><i class="bi bi-stars"></i></button>`
                    : '';
                return `
                    <tr>
                        <td class="small text-muted">${new Date(r.uploadedAt).toLocaleString()}</td>
                        <td><i class="bi ${icon} me-1"></i>${this.escapeHtml(r.fileName)}<div class="text-muted small">${this.formatFileSize(r.fileSize)}</div></td>
                        <td class="small">${this.escapeHtml(r.description || '-')}</td>
                        <td><span class="badge bg-light text-dark border">${this.escapeHtml(r.reportType)}</span></td>
                        <td>
                            ${explainBtn}
                            <a class="btn btn-sm btn-outline-secondary me-1" href="${api.patient.viewUrl(r.id)}" target="_blank" rel="noopener" title="View"><i class="bi bi-eye"></i></a>
                            <a class="btn btn-sm btn-outline-dark" href="${api.patient.downloadUrl(r.id)}" title="Download"><i class="bi bi-download"></i></a>
                        </td>
                    </tr>`;
            }).join('');
        } catch (error) {
            this.handleAuthError(error);
            this.showToast(error.message || 'Failed to load reports', 'danger');
        }
    },

    async uploadMyReport() {
        const input = document.getElementById('pReportFile');
        const description = document.getElementById('pReportDescription')?.value || '';
        const btn = document.getElementById('pReportUploadBtn');
        if (!input?.files?.length) {
            this.showToast('Please choose a PDF or image file', 'warning');
            return;
        }
        btn.disabled = true;
        try {
            await api.patient.uploadReport(input.files[0], description);
            this.showToast('Report uploaded successfully', 'success');
            input.value = '';
            document.getElementById('pReportDescription').value = '';
            this.loadReports();
        } catch (error) {
            this.showToast(error.message || 'Upload failed', 'danger');
        } finally {
            btn.disabled = false;
        }
    },

    async explainUploadedReport(reportId) {
        const report = this.reports.find(r => r.id === reportId);
        if (!report || report.reportType !== 'PDF') {
            this.showToast('AI explanation supports PDF reports only', 'warning');
            return;
        }
        try {
            this.showToast('Fetching your report for AI analysis...', 'primary');
            const response = await fetch(api.patient.viewUrl(reportId), { credentials: 'same-origin' });
            if (!response.ok) throw new Error('Could not load report file');
            const blob = await response.blob();
            const file = new File([blob], report.fileName, { type: 'application/pdf' });
            const includeHinglish = document.getElementById('patientAiHinglish')?.checked || false;
            const res = await api.ai.explainReport(file, includeHinglish, null, reportId);
            this.renderAIResult(res.data);
            this.switchTab('ai-assistant');
            this.showToast('AI explanation ready', 'success');
        } catch (error) {
            this.showToast(error.message || 'AI analysis failed', 'danger');
        }
    },

    async loadAIAssistant() {
        try {
            const [status, history] = await Promise.all([
                api.ai.getStatus(),
                api.ai.getSavedReports()
            ]);
            this.aiExplanations = history.data || [];
            const statusEl = document.getElementById('pAiStatusBadge');
            if (statusEl) {
                statusEl.textContent = status.data?.configured
                    ? `AI Ready · ${status.data.model}` : 'AI key not configured on server';
                statusEl.className = `badge ${status.data?.configured ? 'bg-success-subtle text-success' : 'bg-warning-subtle text-warning'}`;
            }
            this.renderAIHistory();
        } catch (error) {
            this.handleAuthError(error);
        }
    },

    async analyzeSelectedPdf() {
        if (!this.aiSelectedFile) return;
        const btn = document.getElementById('patientAiAnalyzeBtn');
        const includeHinglish = document.getElementById('patientAiHinglish')?.checked || false;
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span> Analyzing...';
        try {
            const res = await api.ai.explainReport(this.aiSelectedFile, includeHinglish);
            this.renderAIResult(res.data);
            this.loadAIAssistant();
            this.showToast('Report explained and saved to your history', 'success');
        } catch (error) {
            this.showToast(error.message || 'Analysis failed', 'danger');
        } finally {
            btn.disabled = false;
            btn.innerHTML = '<i class="bi bi-stars me-1"></i> Analyze Report';
        }
    },

    renderAIResult(report) {
        this.aiLastReport = report;
        const container = document.getElementById('pAiResults');
        if (!container) return;
        container.classList.remove('d-none');
        const params = report.parameters || [];
        const alerts = report.referenceRangeAlerts || [];
        container.innerHTML = `
            <div class="card-custom mb-3">
                <div class="card-header-custom"><h5><i class="bi bi-stars me-2 text-primary"></i> Your Report Explanation</h5></div>
                <div class="p-3">
                    <p class="fw-semibold">${this.escapeHtml(report.summary || '')}</p>
                    <p class="small text-secondary">${this.escapeHtml(report.patientFriendlyExplanation || '')}</p>
                    ${report.hinglishExplanation ? `
                        <div class="alert alert-info py-2 small mb-0 mt-2"><strong>Hinglish:</strong> ${this.escapeHtml(report.hinglishExplanation)}</div>` : ''}
                </div>
            </div>
            ${alerts.length ? `
                <div class="alert alert-warning small">
                    <strong>Reference Range Notes:</strong>
                    <ul class="mb-0 mt-1">${alerts.map(a => `<li>${this.escapeHtml(a)}</li>`).join('')}</ul>
                </div>` : ''}
            ${params.length ? `
                <div class="card-custom mb-3">
                    <div class="card-header-custom"><h6 class="mb-0">Parameters Explained</h6></div>
                    <div class="table-responsive"><table class="table table-sm mb-0">
                        <thead><tr><th>Parameter</th><th>Value</th><th>Reference Range</th><th>Explanation</th></tr></thead>
                        <tbody>${params.map(p => `
                            <tr>
                                <td class="fw-semibold">${this.escapeHtml(p.name)}</td>
                                <td>${this.escapeHtml(p.value)} ${this.escapeHtml(p.unit || '')}</td>
                                <td>${this.escapeHtml(p.referenceRange || 'Not provided')}</td>
                                <td class="small">${this.escapeHtml(p.simpleExplanation || '')}</td>
                            </tr>`).join('')}</tbody>
                    </table></div>
                </div>` : ''}
            ${(report.doctorDiscussionPoints || []).length ? `
                <div class="card-custom mb-3">
                    <div class="card-header-custom"><h6 class="mb-0">Questions to Discuss With Your Doctor</h6></div>
                    <ul class="list-group list-group-flush small">${report.doctorDiscussionPoints.map(q =>
                        `<li class="list-group-item">${this.escapeHtml(q)}</li>`).join('')}</ul>
                </div>` : ''}
            <div class="alert ai-disclaimer-banner small mb-0"><i class="bi bi-shield-exclamation me-2"></i>${this.escapeHtml(report.disclaimer)}</div>
        `;
        container.scrollIntoView({ behavior: 'smooth', block: 'start' });
    },

    renderAIHistory() {
        const tbody = document.getElementById('pAiHistoryBody');
        if (!tbody) return;
        if (!this.aiExplanations.length) {
            tbody.innerHTML = '<tr><td colspan="4" class="text-center py-4 text-muted">No AI explanations saved yet.</td></tr>';
            return;
        }
        tbody.innerHTML = this.aiExplanations.map(e => `
            <tr>
                <td class="small text-muted">${new Date(e.analyzedAt).toLocaleString()}</td>
                <td>${this.escapeHtml(e.fileName)}</td>
                <td class="small">${this.escapeHtml(e.summary || '')}</td>
                <td><button class="btn btn-sm btn-outline-primary" onclick="PatientApp.viewSavedExplanation(${e.id})">View</button></td>
            </tr>`).join('');
    },

    async viewSavedExplanation(id) {
        try {
            const res = await api.ai.getSavedReportById(id);
            this.renderAIResult(res.data);
        } catch (error) {
            this.showToast(error.message || 'Unable to load explanation', 'danger');
        }
    },

    handleAuthError(error) {
        if (error.status === 401 || error.status === 403) {
            localStorage.removeItem('health_user');
            window.location.href = 'login.html';
        }
    },

    formatFileSize(bytes) {
        if (!bytes || bytes < 1024) return `${bytes || 0} B`;
        if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
        return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
    },

    escapeHtml(str) {
        if (!str) return '';
        return String(str).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#039;');
    },

    showToast(message, type = 'primary') {
        const toastEl = document.getElementById('appToast');
        const toastBody = document.getElementById('toastBody');
        if (toastEl && toastBody) {
            toastEl.className = `toast align-items-center text-white bg-${type} border-0`;
            toastBody.textContent = message;
            new bootstrap.Toast(toastEl, { delay: 3500 }).show();
        } else {
            alert(message);
        }
    }
};

window.PatientApp = PatientApp;
document.addEventListener('DOMContentLoaded', () => PatientApp.init());
