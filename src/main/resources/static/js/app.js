/**
 * Health Data Management and Informatics System
 * Main Frontend Application Controller
 */

const App = {
    calendar: null,
    patientsCache: [],
    aiSelectedFile: null,
    aiPreviewUrl: null,
    aiLastReport: null,
    aiInitialized: false,
    aiMaxFileSizeBytes: 10 * 1024 * 1024,

    init() {
        this.checkAuth();
        this.setupUserUI();
        this.setupEventListeners();

        // Determine current view/tab from URL query param or active link
        const urlParams = new URLSearchParams(window.location.search);
        const queryTab = urlParams.get('tab');
        const activeTab = queryTab || document.querySelector('.nav-link.active')?.getAttribute('data-tab') || 'dashboard';
        this.switchTab(activeTab);
    },

    // -------------------------------------------------------------
    // Authentication & Authorization
    // -------------------------------------------------------------
    getCurrentUser() {
        const userStr = localStorage.getItem('health_user');
        if (!userStr) return null;
        try {
            return JSON.parse(userStr);
        } catch (e) {
            return null;
        }
    },

    checkAuth() {
        const user = this.getCurrentUser();
        const path = window.location.pathname;
        const isAuthPage = path.endsWith('login.html') || path.endsWith('register.html');
        const isPatientPage = path.endsWith('patient-dashboard.html');

        if (!user) {
            if (!isAuthPage) window.location.href = 'login.html';
            return;
        }
        if (user.role === 'PATIENT') {
            if (!isPatientPage) window.location.href = 'patient-dashboard.html';
        } else {
            if (isAuthPage || isPatientPage) window.location.href = 'index.html';
        }
    },

    setupUserUI() {
        const user = this.getCurrentUser();
        if (!user) return;

        const userNameEl = document.getElementById('currentUserName');
        const userRoleEl = document.getElementById('currentUserRole');

        if (userNameEl) userNameEl.textContent = user.username;
        if (userRoleEl) {
            userRoleEl.textContent = user.role;
            userRoleEl.className = `user-role ${user.role === 'ADMIN' ? 'role-admin' : user.role === 'PATIENT' ? 'role-patient' : 'role-staff'}`;
        }
    },

    async logout() {
        if (confirm('Are you sure you want to log out?')) {
            try {
                await api.auth.logout();
            } catch (e) {
                // Proceed with local sign-out even if server session is already gone
            }
            this.revokeAiPreviewUrl();
            localStorage.removeItem('health_user');
            window.location.href = 'login.html';
        }
    },

    // -------------------------------------------------------------
    // Tab Navigation
    // -------------------------------------------------------------
    setupEventListeners() {
        // Tab links
        document.querySelectorAll('.sidebar-nav .nav-link').forEach(link => {
            link.addEventListener('click', (e) => {
                e.preventDefault();
                const tab = link.getAttribute('data-tab');
                this.switchTab(tab);
            });
        });

        // Logout buttons
        document.querySelectorAll('.btn-logout').forEach(btn => {
            btn.addEventListener('click', () => this.logout());
        });

        // Patient Search
        const searchInput = document.getElementById('patientSearchInput');
        if (searchInput) {
            let debounceTimer;
            searchInput.addEventListener('input', (e) => {
                clearTimeout(debounceTimer);
                debounceTimer = setTimeout(() => {
                    this.loadPatients(e.target.value);
                }, 300);
            });
        }
    },

    switchTab(tabName) {
        document.querySelectorAll('.sidebar-nav .nav-link').forEach(link => {
            if (link.getAttribute('data-tab') === tabName) {
                link.classList.add('active');
            } else {
                link.classList.remove('active');
            }
        });

        document.querySelectorAll('.tab-content-panel').forEach(panel => {
            panel.style.display = 'none';
        });

        const activePanel = document.getElementById(`tab-${tabName}`);
        if (activePanel) {
            activePanel.style.display = 'block';
        }

        const pageTitle = document.getElementById('pageTitle');
        if (pageTitle) {
            const titleMap = {
                'dashboard': 'Dashboard & Clinical Overview',
                'patients': 'Patient Management',
                'appointments': 'Appointment Scheduling & Calendar',
                'records': 'Patient Health Records',
                'reports': 'Medical Reports (PDF & Images)',
                'ai-assistant': 'AI Report Assistant'
            };
            pageTitle.textContent = titleMap[tabName] || 'Health Informatics System';
        }

        // Trigger tab-specific loaders
        if (tabName === 'dashboard') this.loadDashboard();
        if (tabName === 'patients') this.loadPatients();
        if (tabName === 'appointments') this.loadAppointments();
        if (tabName === 'records') this.loadRecordsView();
        if (tabName === 'reports') this.loadReportsView();
        if (tabName === 'ai-assistant') this.loadAIAssistant();
    },

    // -------------------------------------------------------------
    // Dashboard Logic
    // -------------------------------------------------------------
    async loadDashboard() {
        try {
            const res = await api.dashboard.getStats();
            const stats = res.data;

            document.getElementById('statTotalPatients').textContent = stats.totalPatients || 0;
            document.getElementById('statTotalAppointments').textContent = stats.totalAppointments || 0;
            document.getElementById('statTodayAppointments').textContent = stats.todayAppointments || 0;
            document.getElementById('statTotalRecords').textContent = stats.totalHealthRecords || 0;

            document.getElementById('statScheduled').textContent = stats.scheduledCount || 0;
            document.getElementById('statCompleted').textContent = stats.completedCount || 0;
            document.getElementById('statCancelled').textContent = stats.cancelledCount || 0;

            // Render Recent Patients
            const recentPatientsBody = document.getElementById('dashboardRecentPatientsTable');
            if (recentPatientsBody) {
                if (!stats.recentPatients || stats.recentPatients.length === 0) {
                    recentPatientsBody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-3">No patients registered yet.</td></tr>`;
                } else {
                    recentPatientsBody.innerHTML = stats.recentPatients.map(p => `
                        <tr>
                            <td><strong>#${p.id}</strong></td>
                            <td>${this.escapeHtml(p.patientName)}</td>
                            <td>${p.age} yrs, ${p.gender}</td>
                            <td>${this.escapeHtml(p.phone)}</td>
                            <td>
                                <button class="btn btn-sm btn-outline-primary" onclick="App.viewPatientRecords(${p.id})">
                                    <i class="bi bi-folder2-open"></i> Records
                                </button>
                            </td>
                        </tr>
                    `).join('');
                }
            }

            // Render Today's Appointments
            const todayAppBody = document.getElementById('dashboardTodayAppointmentsTable');
            if (todayAppBody) {
                if (!stats.todayAppointmentList || stats.todayAppointmentList.length === 0) {
                    todayAppBody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-3">No appointments scheduled for today.</td></tr>`;
                } else {
                    todayAppBody.innerHTML = stats.todayAppointmentList.map(a => `
                        <tr>
                            <td>${a.appointmentTime}</td>
                            <td><strong>${this.escapeHtml(a.patientName)}</strong></td>
                            <td>${this.escapeHtml(a.patientPhone || '-')}</td>
                            <td>${this.renderStatusBadge(a.status)}</td>
                            <td>
                                ${a.status === 'SCHEDULED' ? `
                                    <button class="btn btn-sm btn-success py-0 px-2" onclick="App.updateAppointmentStatus(${a.id}, 'COMPLETED')">Done</button>
                                    <button class="btn btn-sm btn-outline-danger py-0 px-2" onclick="App.updateAppointmentStatus(${a.id}, 'CANCELLED')">Cancel</button>
                                ` : '-'}
                            </td>
                        </tr>
                    `).join('');
                }
            }
        } catch (error) {
            console.error('Failed to load dashboard:', error);
            this.showToast('Failed to load dashboard statistics', 'danger');
        }
    },

    // -------------------------------------------------------------
    // Patient Management Logic
    // -------------------------------------------------------------
    async loadPatients(search = '') {
        const tableBody = document.getElementById('patientsTableBody');
        if (!tableBody) return;

        tableBody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted"><div class="spinner-border spinner-border-sm text-primary me-2"></div>Loading patients...</td></tr>`;

        try {
            const res = await api.patients.getAll(search);
            const patients = res.data;
            this.patientsCache = patients;

            if (patients.length === 0) {
                tableBody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">No patients found. Click "+ Register Patient" to add one.</td></tr>`;
                return;
            }

            tableBody.innerHTML = patients.map(p => `
                <tr>
                    <td><strong>#${p.id}</strong></td>
                    <td><div class="fw-bold">${this.escapeHtml(p.patientName)}</div></td>
                    <td>${p.age}</td>
                    <td><span class="badge bg-light text-dark border">${p.gender}</span></td>
                    <td>${this.escapeHtml(p.phone)}</td>
                    <td>${this.escapeHtml(p.email || '-')}</td>
                    <td>
                        <div class="btn-group btn-group-sm">
                            <button class="btn btn-outline-primary" title="View Records" onclick="App.viewPatientRecords(${p.id})">
                                <i class="bi bi-file-medical"></i>
                            </button>
                            <button class="btn btn-outline-secondary" title="Edit Patient" onclick="App.openEditPatientModal(${p.id})">
                                <i class="bi bi-pencil"></i>
                            </button>
                            <button class="btn btn-outline-danger" title="Delete Patient" onclick="App.confirmDeletePatient(${p.id}, '${this.escapeHtml(p.patientName)}')">
                                <i class="bi bi-trash"></i>
                            </button>
                        </div>
                    </td>
                </tr>
            `).join('');
        } catch (error) {
            console.error('Failed to load patients:', error);
            tableBody.innerHTML = `<tr><td colspan="7" class="text-center text-danger py-4">Error loading patients: ${error.message}</td></tr>`;
        }
    },

    openAddPatientModal() {
        document.getElementById('patientModalTitle').textContent = 'Register New Patient';
        document.getElementById('patientForm').reset();
        document.getElementById('patientId').value = '';
        const modal = new bootstrap.Modal(document.getElementById('patientModal'));
        modal.show();
    },

    async openEditPatientModal(id) {
        try {
            const res = await api.patients.getById(id);
            const p = res.data;

            document.getElementById('patientModalTitle').textContent = `Edit Patient #${p.id}`;
            document.getElementById('patientId').value = p.id;
            document.getElementById('patientName').value = p.patientName;
            document.getElementById('patientAge').value = p.age;
            document.getElementById('patientGender').value = p.gender;
            document.getElementById('patientPhone').value = p.phone;
            document.getElementById('patientEmail').value = p.email || '';
            document.getElementById('patientAddress').value = p.address || '';

            const modal = new bootstrap.Modal(document.getElementById('patientModal'));
            modal.show();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    async savePatient() {
        const form = document.getElementById('patientForm');
        if (!form.checkValidity()) {
            form.reportValidity();
            return;
        }

        const id = document.getElementById('patientId').value;
        const patientData = {
            patientName: document.getElementById('patientName').value.trim(),
            age: parseInt(document.getElementById('patientAge').value),
            gender: document.getElementById('patientGender').value,
            phone: document.getElementById('patientPhone').value.trim(),
            email: document.getElementById('patientEmail').value.trim() || null,
            address: document.getElementById('patientAddress').value.trim() || null
        };

        try {
            if (id) {
                await api.patients.update(id, patientData);
                this.showToast('Patient updated successfully!', 'success');
            } else {
                await api.patients.create(patientData);
                this.showToast('Patient registered successfully!', 'success');
            }

            bootstrap.Modal.getInstance(document.getElementById('patientModal')).hide();
            this.loadPatients();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    confirmDeletePatient(id, name) {
        if (confirm(`Are you sure you want to delete patient "${name}" (ID #${id})?\n\nWarning: All related appointments and health records will also be removed!`)) {
            this.deletePatient(id);
        }
    },

    async deletePatient(id) {
        try {
            await api.patients.delete(id);
            this.showToast('Patient deleted successfully', 'success');
            this.loadPatients();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    // -------------------------------------------------------------
    // Appointment & Calendar Management Logic
    // -------------------------------------------------------------
    async loadAppointments() {
        await this.populatePatientDropdowns();
        this.initCalendar();
        this.loadAppointmentList();
    },

    async populatePatientDropdowns() {
        try {
            const res = await api.patients.getAll();
            const patients = res.data;
            this.patientsCache = patients;

            const appSelect = document.getElementById('appPatientSelect');
            const recSelect = document.getElementById('recPatientFilter');
            const newRecSelect = document.getElementById('newRecordPatientSelect');
            const aiPatientSelect = document.getElementById('aiPatientSelect');
            const aiHistoryFilter = document.getElementById('aiHistoryPatientFilter');

            const options = patients.map(p => `<option value="${p.id}">${this.escapeHtml(p.patientName)} (ID: ${p.id}, ${p.phone})</option>`).join('');

            if (appSelect) {
                appSelect.innerHTML = `<option value="">-- Choose Patient --</option>` + options;
            }
            if (recSelect) {
                recSelect.innerHTML = `<option value="">-- All Patients --</option>` + options;
            }
            if (newRecSelect) {
                newRecSelect.innerHTML = `<option value="">-- Choose Patient --</option>` + options;
            }
            if (aiPatientSelect) {
                const prev = aiPatientSelect.value;
                aiPatientSelect.innerHTML = `<option value="">-- Unlinked / General Report --</option>` + options;
                if (prev) aiPatientSelect.value = prev;
            }
            if (aiHistoryFilter) {
                const prev = aiHistoryFilter.value;
                aiHistoryFilter.innerHTML = `<option value="">-- All Patients --</option>` + options;
                if (prev) aiHistoryFilter.value = prev;
            }
        } catch (e) {
            console.error('Failed to populate patients:', e);
        }
    },

    initCalendar() {
        const calendarEl = document.getElementById('calendar');
        if (!calendarEl) return;

        if (this.calendar) {
            this.calendar.refetchEvents();
            return;
        }

        this.calendar = new FullCalendar.Calendar(calendarEl, {
            initialView: 'dayGridMonth',
            themeSystem: 'bootstrap5',
            headerToolbar: {
                left: 'prev,next today',
                center: 'title',
                right: 'dayGridMonth,timeGridWeek,timeGridDay,listWeek'
            },
            events: async (info, successCallback, failureCallback) => {
                try {
                    const events = await api.appointments.getCalendarEvents();
                    successCallback(events);
                } catch (error) {
                    failureCallback(error);
                }
            },
            eventClick: (info) => {
                this.openAppointmentDetailsModal(info.event);
            },
            dateClick: (info) => {
                this.openBookAppointmentModal(info.dateStr);
            }
        });

        this.calendar.render();
    },

    async loadAppointmentList() {
        const tableBody = document.getElementById('appointmentsTableBody');
        if (!tableBody) return;

        try {
            const res = await api.appointments.getAll();
            const appointments = res.data;

            if (appointments.length === 0) {
                tableBody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">No appointments booked yet.</td></tr>`;
                return;
            }

            tableBody.innerHTML = appointments.map(a => `
                <tr>
                    <td><strong>#${a.id}</strong></td>
                    <td><strong>${this.escapeHtml(a.patientName)}</strong></td>
                    <td>${this.escapeHtml(a.patientPhone || '-')}</td>
                    <td><i class="bi bi-calendar3 me-1 text-primary"></i> ${a.appointmentDate}</td>
                    <td><i class="bi bi-clock me-1 text-muted"></i> ${a.appointmentTime}</td>
                    <td>${this.renderStatusBadge(a.status)}</td>
                    <td>
                        <div class="btn-group btn-group-sm">
                            ${a.status === 'SCHEDULED' ? `
                                <button class="btn btn-outline-success" title="Mark Completed" onclick="App.updateAppointmentStatus(${a.id}, 'COMPLETED')">
                                    <i class="bi bi-check-lg"></i>
                                </button>
                                <button class="btn btn-outline-warning" title="Cancel Appointment" onclick="App.updateAppointmentStatus(${a.id}, 'CANCELLED')">
                                    <i class="bi bi-x-lg"></i>
                                </button>
                            ` : ''}
                            <button class="btn btn-outline-danger" title="Delete Appointment" onclick="App.deleteAppointment(${a.id})">
                                <i class="bi bi-trash"></i>
                            </button>
                        </div>
                    </td>
                </tr>
            `).join('');
        } catch (e) {
            console.error('Failed to load appointments list:', e);
        }
    },

    openBookAppointmentModal(dateStr = '') {
        document.getElementById('appointmentForm').reset();
        document.getElementById('appId').value = '';
        document.getElementById('appointmentConflictAlert').style.display = 'none';

        if (dateStr) {
            document.getElementById('appDate').value = dateStr;
        } else {
            const today = new Date().toISOString().split('T')[0];
            document.getElementById('appDate').value = today;
        }

        document.getElementById('appTime').value = '10:00';
        const modal = new bootstrap.Modal(document.getElementById('appointmentModal'));
        modal.show();
    },

    async saveAppointment() {
        const form = document.getElementById('appointmentForm');
        if (!form.checkValidity()) {
            form.reportValidity();
            return;
        }

        const patientId = document.getElementById('appPatientSelect').value;
        const appointmentDate = document.getElementById('appDate').value;
        const appointmentTime = document.getElementById('appTime').value;
        const description = document.getElementById('appDescription').value.trim();

        if (!patientId) {
            this.showToast('Please select a patient', 'warning');
            return;
        }

        const payload = {
            patientId: parseInt(patientId),
            appointmentDate,
            appointmentTime: appointmentTime.length === 5 ? `${appointmentTime}:00` : appointmentTime,
            status: 'SCHEDULED',
            description
        };

        const conflictAlert = document.getElementById('appointmentConflictAlert');
        conflictAlert.style.display = 'none';

        try {
            await api.appointments.create(payload);
            this.showToast('Appointment booked successfully!', 'success');
            bootstrap.Modal.getInstance(document.getElementById('appointmentModal')).hide();
            if (this.calendar) this.calendar.refetchEvents();
            this.loadAppointmentList();
        } catch (error) {
            conflictAlert.textContent = error.message;
            conflictAlert.style.display = 'block';
        }
    },

    openAppointmentDetailsModal(event) {
        const props = event.extendedProps;
        document.getElementById('detailAppId').textContent = `#${event.id}`;
        document.getElementById('detailPatientName').textContent = props.patientName;
        document.getElementById('detailPatientPhone').textContent = props.patientPhone || '-';
        document.getElementById('detailAppDateTime').textContent = `${event.start.toLocaleDateString()} at ${props.time}`;
        document.getElementById('detailAppStatus').innerHTML = this.renderStatusBadge(props.status);
        document.getElementById('detailAppDescription').textContent = props.description || 'No description provided';

        const btnComplete = document.getElementById('btnDetailComplete');
        const btnCancel = document.getElementById('btnDetailCancel');

        if (props.status === 'SCHEDULED') {
            btnComplete.style.display = 'inline-block';
            btnCancel.style.display = 'inline-block';
            btnComplete.onclick = () => {
                this.updateAppointmentStatus(event.id, 'COMPLETED');
                bootstrap.Modal.getInstance(document.getElementById('appointmentDetailsModal')).hide();
            };
            btnCancel.onclick = () => {
                this.updateAppointmentStatus(event.id, 'CANCELLED');
                bootstrap.Modal.getInstance(document.getElementById('appointmentDetailsModal')).hide();
            };
        } else {
            btnComplete.style.display = 'none';
            btnCancel.style.display = 'none';
        }

        const modal = new bootstrap.Modal(document.getElementById('appointmentDetailsModal'));
        modal.show();
    },

    async updateAppointmentStatus(id, status) {
        try {
            await api.appointments.updateStatus(id, status);
            this.showToast(`Appointment marked as ${status}`, 'success');
            if (this.calendar) this.calendar.refetchEvents();
            this.loadAppointmentList();
            this.loadDashboard();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    async deleteAppointment(id) {
        if (!confirm('Are you sure you want to delete this appointment?')) return;
        try {
            await api.appointments.delete(id);
            this.showToast('Appointment deleted', 'success');
            if (this.calendar) this.calendar.refetchEvents();
            this.loadAppointmentList();
            this.loadDashboard();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    // -------------------------------------------------------------
    // Health Records Management Logic
    // -------------------------------------------------------------
    async loadRecordsView() {
        await this.populatePatientDropdowns();
        this.filterRecords();
    },

    async filterRecords() {
        const patientId = document.getElementById('recPatientFilter')?.value;
        const container = document.getElementById('healthRecordsTimeline');
        if (!container) return;

        container.innerHTML = `<div class="text-center py-4 text-muted"><div class="spinner-border spinner-border-sm text-primary me-2"></div>Loading records...</div>`;

        try {
            let res;
            if (patientId) {
                res = await api.records.getByPatientId(patientId);
            } else {
                res = await api.records.getAll();
            }

            const records = res.data;
            if (records.length === 0) {
                container.innerHTML = `<div class="card card-custom text-center py-5 text-muted">
                    <i class="bi bi-clipboard2-pulse fs-1 text-secondary mb-2"></i>
                    <h6>No health records found</h6>
                    <p class="small">Click "+ Add Visit Record" to record clinical visit notes.</p>
                </div>`;
                return;
            }

            container.innerHTML = `
                <div class="record-timeline">
                    ${records.map(r => `
                        <div class="record-timeline-item">
                            <div class="record-timeline-marker"></div>
                            <div class="record-card">
                                <div class="d-flex justify-content-between align-items-start mb-2">
                                    <div>
                                        <h6 class="mb-1 text-primary fw-bold">
                                            <i class="bi bi-person-fill"></i> ${this.escapeHtml(r.patientName)}
                                            <span class="text-muted fw-normal small">(ID: #${r.patientId})</span>
                                        </h6>
                                        <div class="text-muted small">
                                            <i class="bi bi-calendar-event me-1"></i> Visit Date: <strong>${r.visitDate}</strong>
                                        </div>
                                    </div>
                                    <div class="btn-group btn-group-sm">
                                        <button class="btn btn-outline-danger btn-sm" onclick="App.deleteRecord(${r.id})">
                                            <i class="bi bi-trash"></i>
                                        </button>
                                    </div>
                                </div>
                                <div class="p-3 bg-light rounded mt-2 border text-secondary" style="white-space: pre-line; font-size: 0.92rem;">
                                    ${this.escapeHtml(r.medicalNotes)}
                                </div>
                                <div class="text-end text-muted small mt-2">
                                    Logged on: ${new Date(r.createdAt).toLocaleString()}
                                </div>
                            </div>
                        </div>
                    `).join('')}
                </div>
            `;
        } catch (error) {
            container.innerHTML = `<div class="alert alert-danger">Error: ${error.message}</div>`;
        }
    },

    openAddRecordModal(preselectedPatientId = null) {
        document.getElementById('recordForm').reset();
        const dateInput = document.getElementById('recVisitDate');
        dateInput.value = new Date().toISOString().split('T')[0];

        if (preselectedPatientId) {
            const select = document.getElementById('newRecordPatientSelect');
            if (select) select.value = preselectedPatientId;
        }

        const modal = new bootstrap.Modal(document.getElementById('recordModal'));
        modal.show();
    },

    async saveRecord() {
        const form = document.getElementById('recordForm');
        if (!form.checkValidity()) {
            form.reportValidity();
            return;
        }

        const patientId = document.getElementById('newRecordPatientSelect').value;
        const visitDate = document.getElementById('recVisitDate').value;
        const medicalNotes = document.getElementById('recMedicalNotes').value.trim();

        if (!patientId) {
            this.showToast('Please select a patient', 'warning');
            return;
        }

        try {
            await api.records.create({
                patientId: parseInt(patientId),
                visitDate,
                medicalNotes
            });
            this.showToast('Visit record added successfully!', 'success');
            bootstrap.Modal.getInstance(document.getElementById('recordModal')).hide();
            this.filterRecords();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    async deleteRecord(id) {
        if (!confirm('Are you sure you want to delete this medical visit record?')) return;
        try {
            await api.records.delete(id);
            this.showToast('Record deleted', 'success');
            this.filterRecords();
        } catch (error) {
            this.showToast(error.message, 'danger');
        }
    },

    viewPatientRecords(patientId) {
        this.switchTab('records');
        const filterSelect = document.getElementById('recPatientFilter');
        if (filterSelect) {
            filterSelect.value = patientId;
            this.filterRecords();
        }
    },

    // -------------------------------------------------------------
    // AI Health Report Explainer Logic
    // -------------------------------------------------------------
    async loadAIAssistant() {
        this.initAIAssistant();
        await this.populatePatientDropdowns();
        this.checkAIStatus();
        this.loadAIReportHistory();
    },

    initAIAssistant() {
        if (this.aiInitialized) return;
        this.aiInitialized = true;

        const dropZone = document.getElementById('aiDropZone');
        const fileInput = document.getElementById('aiReportFileInput');
        if (!dropZone || !fileInput) return;

        dropZone.addEventListener('click', () => fileInput.click());
        dropZone.addEventListener('keydown', (e) => {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                fileInput.click();
            }
        });

        fileInput.addEventListener('change', (e) => {
            const file = e.target.files && e.target.files[0];
            if (file) this.handleAIFileSelected(file);
        });

        ['dragenter', 'dragover'].forEach(evtName => {
            dropZone.addEventListener(evtName, (e) => {
                e.preventDefault();
                e.stopPropagation();
                dropZone.classList.add('dragover');
            });
        });

        ['dragleave', 'drop'].forEach(evtName => {
            dropZone.addEventListener(evtName, (e) => {
                e.preventDefault();
                e.stopPropagation();
                dropZone.classList.remove('dragover');
            });
        });

        dropZone.addEventListener('drop', (e) => {
            const file = e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0];
            if (file) this.handleAIFileSelected(file);
        });

        window.addEventListener('beforeunload', () => this.revokeAiPreviewUrl());
    },

    async checkAIStatus() {
        const banner = document.getElementById('aiConfigBanner');
        const bannerText = document.getElementById('aiConfigBannerText');

        try {
            const res = await api.ai.getStatus();
            const status = res.data || {};
            if (status.maxFileSizeMb) {
                this.aiMaxFileSizeBytes = status.maxFileSizeMb * 1024 * 1024;
            }

            if (status.configured) {
                if (banner) banner.classList.add('d-none');
            } else {
                if (banner && bannerText) {
                    bannerText.textContent = 'Google Gemini API key is not configured on the server. Set the GEMINI_API_KEY environment variable and restart the server to enable AI analysis.';
                    banner.classList.remove('d-none');
                    banner.classList.add('d-flex');
                }
            }
        } catch (error) {
            if (error.status === 401 || error.status === 403) {
                this.showAIError(error.message, error.status === 401);
            }
        }
    },

    handleAIFileSelected(file) {
        this.hideAIError();

        const name = file.name || '';
        if (!name.toLowerCase().endsWith('.pdf')) {
            this.showAIError('Invalid file type. Please upload a PDF (.pdf) medical report.');
            return;
        }

        if (file.size === 0) {
            this.showAIError('The selected PDF file is empty.');
            return;
        }

        if (file.size > this.aiMaxFileSizeBytes) {
            const maxMb = Math.round(this.aiMaxFileSizeBytes / (1024 * 1024));
            this.showAIError(`File is too large (${this.formatFileSize(file.size)}). Maximum allowed size is ${maxMb} MB.`);
            return;
        }

        this.aiSelectedFile = file;
        this.revokeAiPreviewUrl();
        this.aiPreviewUrl = URL.createObjectURL(file);

        const panel = document.getElementById('aiSelectedFilePanel');
        const nameEl = document.getElementById('aiSelectedFileName');
        const metaEl = document.getElementById('aiSelectedFileMeta');
        const previewFrame = document.getElementById('aiPdfPreviewFrame');
        const previewWrapper = document.getElementById('aiPdfPreviewWrapper');
        const toggleBtn = document.getElementById('btnTogglePdfPreview');

        if (nameEl) nameEl.textContent = name;
        if (metaEl) metaEl.textContent = `${this.formatFileSize(file.size)} · PDF Document`;
        if (previewFrame) previewFrame.src = this.aiPreviewUrl;
        if (previewWrapper) previewWrapper.classList.remove('d-none');
        if (toggleBtn) toggleBtn.innerHTML = `<i class="bi bi-eye-slash me-1"></i> Hide Preview`;
        if (panel) panel.classList.remove('d-none');

        const analyzeBtn = document.getElementById('btnAnalyzeReport');
        const clearBtn = document.getElementById('btnClearAIReport');
        if (analyzeBtn) analyzeBtn.disabled = false;
        if (clearBtn) clearBtn.disabled = false;

        // Hide previous results when selecting a new file
        const resultsEl = document.getElementById('aiResultsContainer');
        if (resultsEl) resultsEl.classList.add('d-none');
    },

    togglePdfPreview() {
        const wrapper = document.getElementById('aiPdfPreviewWrapper');
        const btn = document.getElementById('btnTogglePdfPreview');
        if (!wrapper || !btn) return;

        const isHidden = wrapper.classList.toggle('d-none');
        btn.innerHTML = isHidden
            ? `<i class="bi bi-eye me-1"></i> Show Preview`
            : `<i class="bi bi-eye-slash me-1"></i> Hide Preview`;
    },

    async analyzeReport() {
        if (!this.aiSelectedFile) {
            this.showAIError('Please select a PDF medical report first.');
            return;
        }

        const includeHinglish = Boolean(document.getElementById('aiIncludeHinglish')?.checked);
        const patientId = document.getElementById('aiPatientSelect')?.value || null;
        const analyzeBtn = document.getElementById('btnAnalyzeReport');
        const clearBtn = document.getElementById('btnClearAIReport');
        const loadingCard = document.getElementById('aiLoadingCard');
        const resultsEl = document.getElementById('aiResultsContainer');

        this.hideAIError();
        if (resultsEl) resultsEl.classList.add('d-none');
        if (loadingCard) loadingCard.classList.remove('d-none');
        if (analyzeBtn) {
            analyzeBtn.disabled = true;
            analyzeBtn.innerHTML = `<span class="spinner-border spinner-border-sm me-2"></span> Analyzing...`;
        }
        if (clearBtn) clearBtn.disabled = true;

        try {
            const res = await api.ai.explainReport(this.aiSelectedFile, includeHinglish, patientId);
            if (!res || !res.data) {
                throw new Error('Unexpected empty response from the server.');
            }
            this.aiLastReport = res.data;
            this.renderAIReport(res.data);
            this.loadAIReportHistory();
            this.showToast('Medical report analyzed and saved!', 'success');
        } catch (error) {
            this.showAIError(error.message || 'Unable to analyze report. Please try again.', error.status === 401);
            this.showToast(error.message || 'Analysis failed', 'danger');
        } finally {
            if (loadingCard) loadingCard.classList.add('d-none');
            if (analyzeBtn) {
                analyzeBtn.disabled = !this.aiSelectedFile;
                analyzeBtn.innerHTML = `<i class="bi bi-stars me-1"></i> Analyze Report`;
            }
            if (clearBtn) clearBtn.disabled = !this.aiSelectedFile && !this.aiLastReport;
        }
    },

    renderAIReport(report) {
        const resultsEl = document.getElementById('aiResultsContainer');
        if (!resultsEl) return;

        // Metadata & stats
        document.getElementById('aiResultFileName').textContent = report.fileName || 'Uploaded Report';
        const analyzedTime = report.analyzedAt ? new Date(report.analyzedAt).toLocaleString() : 'Just now';
        const patientSuffix = report.patientName ? ` · Patient: ${report.patientName}` : '';
        document.getElementById('aiResultMeta').textContent =
            `${report.pageCount || 1} page(s)${patientSuffix} · Analyzed ${analyzedTime}`;

        const params = Array.isArray(report.parameters) ? report.parameters : [];
        const alerts = Array.isArray(report.referenceRangeAlerts) ? report.referenceRangeAlerts : [];
        const terms = Array.isArray(report.medicalTerms) ? report.medicalTerms : [];
        const questions = Array.isArray(report.doctorDiscussionPoints) ? report.doctorDiscussionPoints : [];

        document.getElementById('aiStatParamsCount').textContent = `${params.length} Parameter${params.length === 1 ? '' : 's'}`;
        document.getElementById('aiStatOutOfRangeCount').textContent = `${report.outOfRangeCount || 0} Outside Range`;
        document.getElementById('aiStatTermsCount').textContent = `${terms.length} Term${terms.length === 1 ? '' : 's'}`;

        const truncEl = document.getElementById('aiTruncatedNotice');
        if (truncEl) truncEl.classList.toggle('d-none', !report.truncated);

        // Summary & English / Hinglish explanations
        document.getElementById('aiSummaryText').textContent = report.summary || 'No summary available.';
        document.getElementById('aiFriendlyEnglishText').textContent =
            report.patientFriendlyExplanation || report.summary || 'No explanation available.';

        const hinglishTextEl = document.getElementById('aiFriendlyHinglishText');
        const hinglishMissingEl = document.getElementById('aiHinglishNotRequested');
        if (report.hinglishIncluded && report.hinglishExplanation) {
            hinglishTextEl.textContent = report.hinglishExplanation;
            hinglishTextEl.classList.remove('d-none');
            hinglishMissingEl.classList.add('d-none');
        } else {
            hinglishTextEl.textContent = '';
            hinglishTextEl.classList.add('d-none');
            hinglishMissingEl.classList.remove('d-none');
        }
        this.switchExplanationLanguage('en');

        // Reference Range Highlights
        const alertsBody = document.getElementById('aiAlertsBody');
        if (alerts.length > 0) {
            alertsBody.innerHTML = `
                <p class="small text-muted mb-2">
                    The following values fall outside the reference ranges <strong>printed in this report</strong>. Being outside a reference range is <strong>not</strong> a medical diagnosis—please review them with your doctor:
                </p>
                <ul class="list-group list-group-flush">
                    ${alerts.map(a => `
                        <li class="list-group-item px-0 py-2 border-light d-flex align-items-start gap-2">
                            <i class="bi bi-exclamation-circle-fill text-danger mt-1 flex-shrink-0"></i>
                            <span class="small">${this.escapeHtml(a)}</span>
                        </li>
                    `).join('')}
                </ul>
            `;
        } else {
            alertsBody.innerHTML = `
                <div class="d-flex align-items-center gap-2 text-success small">
                    <i class="bi bi-check-circle-fill fs-5"></i>
                    <span>No parameters were flagged outside the supplied reference ranges in this report. Always confirm complete interpretation with your doctor.</span>
                </div>
            `;
        }

        // Parameter Explanation Cards
        const paramsGrid = document.getElementById('aiParametersGrid');
        if (params.length === 0) {
            paramsGrid.innerHTML = `<div class="col-12"><p class="text-muted small mb-0">No individual numeric or structured parameters were detected in this report.</p></div>`;
        } else {
            paramsGrid.innerHTML = params.map(p => {
                const statusBadge = this.renderAIParamBadge(p.status);
                const cardClass = p.outOfRange ? 'ai-param-card ai-param-out-of-range' : 'ai-param-card';
                const unitStr = p.unit ? ` ${this.escapeHtml(p.unit)}` : '';
                return `
                    <div class="col-md-6 col-xl-4">
                        <div class="${cardClass} h-100">
                            <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
                                <h6 class="fw-bold mb-0">${this.escapeHtml(p.name || 'Parameter')}</h6>
                                ${statusBadge}
                            </div>
                            <div class="ai-param-metrics mb-2">
                                <div>
                                    <span class="ai-metric-label">Reported Value</span>
                                    <div class="ai-metric-value">${this.escapeHtml(p.value || 'Not provided')}${unitStr}</div>
                                </div>
                                <div>
                                    <span class="ai-metric-label">Reference Range</span>
                                    <div class="ai-metric-range">${this.escapeHtml(p.referenceRange || 'Not provided')}</div>
                                </div>
                            </div>
                            <p class="small text-secondary mb-0">${this.escapeHtml(p.simpleExplanation || '')}</p>
                        </div>
                    </div>
                `;
            }).join('');
        }

        // Medical Terms
        const termsList = document.getElementById('aiTermsList');
        if (terms.length === 0) {
            termsList.innerHTML = `<p class="text-muted small mb-0">No complex medical terms needed separate definitions.</p>`;
        } else {
            termsList.innerHTML = `
                <div class="d-flex flex-column gap-2">
                    ${terms.map(t => `
                        <div class="ai-term-item">
                            <div class="fw-semibold text-primary small">${this.escapeHtml(t.term)}</div>
                            <div class="text-secondary small">${this.escapeHtml(t.simpleMeaning)}</div>
                        </div>
                    `).join('')}
                </div>
            `;
        }

        // Doctor Discussion Points
        const discussionList = document.getElementById('aiDiscussionList');
        if (questions.length === 0) {
            discussionList.innerHTML = `<p class="text-muted small mb-0">No specific follow-up questions generated.</p>`;
        } else {
            discussionList.innerHTML = `
                <ol class="ai-discussion-list mb-0">
                    ${questions.map(q => `<li class="small text-secondary">${this.escapeHtml(q)}</li>`).join('')}
                </ol>
            `;
        }

        // Disclaimer
        document.getElementById('aiResultDisclaimer').textContent =
            report.disclaimer || 'This AI explanation is informational only and does not replace professional medical advice.';

        resultsEl.classList.remove('d-none');
        resultsEl.scrollIntoView({ behavior: 'smooth', block: 'start' });
    },

    renderAIParamBadge(status) {
        const s = (status || 'NOT_SPECIFIED').toUpperCase();
        if (s === 'WITHIN_RANGE') {
            return `<span class="badge-status ai-badge-normal"><i class="bi bi-check-circle me-1"></i>In Range</span>`;
        }
        if (s === 'HIGH') {
            return `<span class="badge-status ai-badge-high"><i class="bi bi-arrow-up-circle me-1"></i>High</span>`;
        }
        if (s === 'LOW') {
            return `<span class="badge-status ai-badge-low"><i class="bi bi-arrow-down-circle me-1"></i>Low</span>`;
        }
        if (s === 'ABNORMAL') {
            return `<span class="badge-status ai-badge-high"><i class="bi bi-exclamation-triangle me-1"></i>Outside Range</span>`;
        }
        return `<span class="badge-status ai-badge-neutral">Not Specified</span>`;
    },

    switchExplanationLanguage(lang) {
        const enBtn = document.getElementById('btnLangEnglish');
        const hiBtn = document.getElementById('btnLangHinglish');
        const enPanel = document.getElementById('aiExplanationEnglish');
        const hiPanel = document.getElementById('aiExplanationHinglish');
        if (!enBtn || !hiBtn || !enPanel || !hiPanel) return;

        if (lang === 'hinglish') {
            enBtn.className = 'btn btn-outline-primary';
            hiBtn.className = 'btn btn-primary active';
            enPanel.classList.add('d-none');
            hiPanel.classList.remove('d-none');
        } else {
            enBtn.className = 'btn btn-primary active';
            hiBtn.className = 'btn btn-outline-primary';
            hiPanel.classList.add('d-none');
            enPanel.classList.remove('d-none');
        }
    },

    async copyDiscussionPoints() {
        const points = this.aiLastReport?.doctorDiscussionPoints || [];
        if (points.length === 0) {
            this.showToast('No discussion points to copy.', 'warning');
            return;
        }
        const text = points.map((q, idx) => `${idx + 1}. ${q}`).join('\n');
        try {
            await navigator.clipboard.writeText(text);
            this.showToast('Doctor discussion points copied!', 'success');
        } catch (e) {
            this.showToast('Unable to copy automatically. Please select and copy manually.', 'warning');
        }
    },

    clearAIReport() {
        this.aiSelectedFile = null;
        this.aiLastReport = null;
        this.revokeAiPreviewUrl();

        const fileInput = document.getElementById('aiReportFileInput');
        if (fileInput) fileInput.value = '';

        const previewFrame = document.getElementById('aiPdfPreviewFrame');
        if (previewFrame) previewFrame.src = '';

        document.getElementById('aiSelectedFilePanel')?.classList.add('d-none');
        document.getElementById('aiResultsContainer')?.classList.add('d-none');
        document.getElementById('aiLoadingCard')?.classList.add('d-none');
        this.hideAIError();

        const analyzeBtn = document.getElementById('btnAnalyzeReport');
        const clearBtn = document.getElementById('btnClearAIReport');
        if (analyzeBtn) analyzeBtn.disabled = true;
        if (clearBtn) clearBtn.disabled = true;
    },

    showAIError(message, showSignInLink = false) {
        const alertEl = document.getElementById('aiErrorAlert');
        const textEl = document.getElementById('aiErrorText');
        if (!alertEl || !textEl) return;

        if (showSignInLink) {
            textEl.innerHTML = `${this.escapeHtml(message)} <a href="login.html" class="alert-link ms-1" onclick="localStorage.removeItem('health_user')">Sign in again</a>`;
        } else {
            textEl.textContent = message;
        }
        alertEl.classList.remove('d-none');
        alertEl.classList.add('d-flex');
    },

    hideAIError() {
        const alertEl = document.getElementById('aiErrorAlert');
        if (alertEl) {
            alertEl.classList.add('d-none');
            alertEl.classList.remove('d-flex');
        }
    },

    revokeAiPreviewUrl() {
        if (this.aiPreviewUrl) {
            URL.revokeObjectURL(this.aiPreviewUrl);
            this.aiPreviewUrl = null;
        }
    },

    async loadAIReportHistory() {
        const tableBody = document.getElementById('aiHistoryTableBody');
        if (!tableBody) return;

        const patientId = document.getElementById('aiHistoryPatientFilter')?.value || '';
        tableBody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted"><div class="spinner-border spinner-border-sm text-primary me-2"></div>Loading saved reports...</td></tr>`;

        try {
            const res = await api.ai.getSavedReports(patientId);
            const reports = Array.isArray(res?.data) ? res.data : [];

            if (reports.length === 0) {
                tableBody.innerHTML = `<tr><td colspan="7" class="text-center text-muted py-4">No saved AI report explanations yet.</td></tr>`;
                return;
            }

            tableBody.innerHTML = reports.map(r => {
                const when = r.analyzedAt ? new Date(r.analyzedAt).toLocaleString() : '-';
                const patientCell = r.patientName
                    ? `<span class="fw-semibold">${this.escapeHtml(r.patientName)}</span> <span class="text-muted small">(#${r.patientId})</span>`
                    : `<span class="text-muted small">Unlinked</span>`;
                const summarySnippet = (r.summary || '').length > 90
                    ? `${r.summary.slice(0, 90)}...`
                    : (r.summary || '-');
                const flagBadge = r.outOfRangeCount > 0
                    ? `<span class="badge-status ai-badge-high">${r.outOfRangeCount} Outside</span>`
                    : `<span class="badge-status ai-badge-normal">0 Outside</span>`;
                return `
                    <tr>
                        <td class="small text-muted text-nowrap">${this.escapeHtml(when)}</td>
                        <td class="small fw-semibold">${this.escapeHtml(r.fileName || 'report.pdf')}</td>
                        <td class="small">${patientCell}</td>
                        <td class="small text-secondary">${this.escapeHtml(summarySnippet)}</td>
                        <td>${flagBadge}</td>
                        <td class="small text-muted">${this.escapeHtml(r.uploadedBy || '-')}</td>
                        <td>
                            <div class="btn-group btn-group-sm">
                                <button type="button" class="btn btn-outline-primary" title="View Explanation" onclick="App.viewSavedAIReport(${r.id})">
                                    <i class="bi bi-eye"></i>
                                </button>
                                <button type="button" class="btn btn-outline-danger" title="Delete" onclick="App.deleteSavedAIReport(${r.id})">
                                    <i class="bi bi-trash"></i>
                                </button>
                            </div>
                        </td>
                    </tr>
                `;
            }).join('');
        } catch (error) {
            tableBody.innerHTML = `<tr><td colspan="7" class="text-center text-danger py-4">${this.escapeHtml(error.message || 'Failed to load saved reports')}</td></tr>`;
        }
    },

    async viewSavedAIReport(id) {
        this.hideAIError();
        try {
            const res = await api.ai.getSavedReportById(id);
            if (!res || !res.data) {
                throw new Error('Saved explanation not found.');
            }
            this.aiLastReport = res.data;
            this.renderAIReport(res.data);
        } catch (error) {
            this.showAIError(error.message || 'Could not load saved report explanation.', error.status === 401);
        }
    },

    async deleteSavedAIReport(id) {
        if (!confirm('Delete this saved AI report explanation?')) return;
        try {
            await api.ai.deleteSavedReport(id);
            this.showToast('Saved AI report deleted', 'success');
            if (this.aiLastReport && this.aiLastReport.id === id) {
                this.aiLastReport = null;
                document.getElementById('aiResultsContainer')?.classList.add('d-none');
            }
            this.loadAIReportHistory();
        } catch (error) {
            this.showToast(error.message || 'Failed to delete saved report', 'danger');
        }
    },

    // -------------------------------------------------------------
    // Medical Reports (Admin / Staff)
    // -------------------------------------------------------------
    async loadReportsView() {
        try {
            const [patientsRes, reportsRes] = await Promise.all([
                api.patients.getAll(),
                api.reports.getAll()
            ]);
            const patients = patientsRes.data || [];
            const reports = reportsRes.data || [];

            const patientSelect = document.getElementById('staffReportPatientSelect');
            const filterSelect = document.getElementById('staffReportFilter');
            const options = patients.map(p =>
                `<option value="${p.id}">${this.escapeHtml(p.patientName)} (ID: ${p.id}, ${this.escapeHtml(p.phone)})</option>`
            ).join('');
            if (patientSelect) {
                const current = patientSelect.value;
                patientSelect.innerHTML = `<option value="">-- Select Patient --</option>${options}`;
                if (current && patients.some(p => String(p.id) === current)) patientSelect.value = current;
            }
            if (filterSelect) {
                const current = filterSelect.value;
                filterSelect.innerHTML = `<option value="">-- All Patients --</option>${options}`;
                if (current && patients.some(p => String(p.id) === current)) filterSelect.value = current;
            }

            const selectedPatient = filterSelect ? filterSelect.value : '';
            const visible = selectedPatient ? reports.filter(r => String(r.patientId) === selectedPatient) : reports;
            const tbody = document.getElementById('staffReportsTableBody');
            if (!tbody) return;
            if (visible.length === 0) {
                tbody.innerHTML = `<tr><td colspan="7" class="text-center py-4 text-muted">No medical reports uploaded yet.</td></tr>`;
                return;
            }
            tbody.innerHTML = visible.map(r => {
                const icon = r.reportType === 'PDF' ? 'bi-file-earmark-pdf-fill text-danger' : 'bi-file-earmark-image-fill text-primary';
                return `
                    <tr>
                        <td class="small text-muted">${new Date(r.uploadedAt).toLocaleString()}</td>
                        <td class="fw-semibold">${this.escapeHtml(r.patientName)} <span class="text-muted small">#${r.patientId}</span></td>
                        <td><i class="bi ${icon} me-1"></i>${this.escapeHtml(r.fileName)}<div class="text-muted small">${this.formatFileSize(r.fileSize)}</div></td>
                        <td><span class="badge bg-light text-dark border">${this.escapeHtml(r.reportType)}</span></td>
                        <td class="small">${this.escapeHtml(r.description || '-')}</td>
                        <td class="small">${this.escapeHtml(r.uploadedBy || '-')}</td>
                        <td>
                            <a class="btn btn-sm btn-outline-primary me-1" href="${api.reports.viewUrl(r.id)}" target="_blank" rel="noopener" title="View"><i class="bi bi-eye"></i></a>
                            <a class="btn btn-sm btn-outline-secondary me-1" href="${api.reports.downloadUrl(r.id)}" title="Download"><i class="bi bi-download"></i></a>
                            <button class="btn btn-sm btn-outline-danger" onclick="App.deleteStaffReport(${r.id})" title="Delete"><i class="bi bi-trash"></i></button>
                        </td>
                    </tr>
                `;
            }).join('');
        } catch (error) {
            if (error.status === 401) {
                this.revokeAiPreviewUrl();
                localStorage.removeItem('health_user');
                window.location.href = 'login.html';
                return;
            }
            this.showToast(error.message || 'Failed to load medical reports', 'danger');
        }
    },

    async uploadStaffReport() {
        const patientId = document.getElementById('staffReportPatientSelect')?.value;
        const fileInput = document.getElementById('staffReportFile');
        const description = document.getElementById('staffReportDescription')?.value || '';
        const btn = document.getElementById('staffReportUploadBtn');
        if (!patientId || !fileInput?.files?.length) {
            this.showToast('Select a patient and a report file', 'warning');
            return;
        }
        btn.disabled = true;
        try {
            await api.reports.upload(fileInput.files[0], patientId, description);
            this.showToast('Medical report uploaded successfully!', 'success');
            fileInput.value = '';
            document.getElementById('staffReportDescription').value = '';
            this.loadReportsView();
        } catch (error) {
            this.showToast(error.message || 'Upload failed', 'danger');
        } finally {
            btn.disabled = false;
        }
    },

    async deleteStaffReport(id) {
        if (!confirm('Delete this uploaded medical report?')) return;
        try {
            await api.reports.delete(id);
            this.showToast('Medical report deleted', 'success');
            this.loadReportsView();
        } catch (error) {
            this.showToast(error.message || 'Delete failed', 'danger');
        }
    },

    formatFileSize(bytes) {
        if (!bytes || bytes < 1024) return `${bytes || 0} B`;
        if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
        return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
    },

    // -------------------------------------------------------------
    // Helper Utilities
    // -------------------------------------------------------------
    renderStatusBadge(status) {
        const s = (status || 'SCHEDULED').toUpperCase();
        if (s === 'COMPLETED') return `<span class="badge-status status-completed"><i class="bi bi-check-circle me-1"></i>Completed</span>`;
        if (s === 'CANCELLED') return `<span class="badge-status status-cancelled"><i class="bi bi-x-circle me-1"></i>Cancelled</span>`;
        return `<span class="badge-status status-scheduled"><i class="bi bi-clock me-1"></i>Scheduled</span>`;
    },

    escapeHtml(str) {
        if (!str) return '';
        return str
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#039;');
    },

    showToast(message, type = 'primary') {
        const toastEl = document.getElementById('appToast');
        const toastBody = document.getElementById('toastBody');
        if (toastEl && toastBody) {
            toastEl.className = `toast align-items-center text-white bg-${type} border-0`;
            toastBody.textContent = message;
            const toast = new bootstrap.Toast(toastEl, { delay: 3500 });
            toast.show();
        } else {
            alert(message);
        }
    }
};

window.App = App;
document.addEventListener('DOMContentLoaded', () => {
    const path = window.location.pathname;
    if (!path.endsWith('login.html') && !path.endsWith('register.html')) {
        App.init();
    }
});
