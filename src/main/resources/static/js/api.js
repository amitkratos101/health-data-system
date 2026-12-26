/**
 * Health Data Management and Informatics System
 * API Client Module using Fetch API / AJAX
 */

const API_BASE_URL = window.location.origin.includes('http') && !window.location.origin.startsWith('file:')
    ? '/api'
    : 'http://localhost:8080/api';

const api = {
    async request(endpoint, options = {}) {
        const url = `${API_BASE_URL}${endpoint}`;
        const isFormData = options.body instanceof FormData;
        const headers = {
            'Accept': 'application/json',
            ...(isFormData ? {} : { 'Content-Type': 'application/json' }),
            ...(options.headers || {})
        };

        const config = {
            credentials: 'same-origin',
            ...options,
            headers
        };

        try {
            const response = await fetch(url, config);
            const contentType = response.headers.get('content-type');
            let data = null;

            if (contentType && contentType.includes('application/json')) {
                data = await response.json();
            } else {
                data = await response.text();
            }

            if (!response.ok) {
                const errorMessage = (data && (data.message || data.error)) || `HTTP Error ${response.status}`;
                const error = new Error(errorMessage);
                error.status = response.status;
                throw error;
            }

            return data;
        } catch (error) {
            console.error(`API Request failed for ${endpoint}:`, error.message || error);
            throw error;
        }
    },

    // -------------------------------------------------------------
    // Authentication Endpoints
    // -------------------------------------------------------------
    auth: {
        login(username, password) {
            return api.request('/auth/login', {
                method: 'POST',
                body: JSON.stringify({ username, password })
            });
        },
        register(username, password, role = 'STAFF') {
            return api.request('/auth/register', {
                method: 'POST',
                body: JSON.stringify({ username, password, role })
            });
        },
        logout() {
            return api.request('/auth/logout', { method: 'POST' });
        }
    },

    // -------------------------------------------------------------
    // Dashboard Endpoints
    // -------------------------------------------------------------
    dashboard: {
        getStats() {
            return api.request('/dashboard/stats', { method: 'GET' });
        }
    },

    // -------------------------------------------------------------
    // Patient Management Endpoints
    // -------------------------------------------------------------
    patients: {
        getAll(search = '') {
            const query = search ? `?search=${encodeURIComponent(search)}` : '';
            return api.request(`/patients${query}`, { method: 'GET' });
        },
        getById(id) {
            return api.request(`/patients/${id}`, { method: 'GET' });
        },
        create(patientData) {
            return api.request('/patients', {
                method: 'POST',
                body: JSON.stringify(patientData)
            });
        },
        update(id, patientData) {
            return api.request(`/patients/${id}`, {
                method: 'PUT',
                body: JSON.stringify(patientData)
            });
        },
        delete(id) {
            return api.request(`/patients/${id}`, { method: 'DELETE' });
        }
    },

    // -------------------------------------------------------------
    // Appointment Management Endpoints
    // -------------------------------------------------------------
    appointments: {
        getAll() {
            return api.request('/appointments', { method: 'GET' });
        },
        getToday() {
            return api.request('/appointments/today', { method: 'GET' });
        },
        getCalendarEvents() {
            return api.request('/appointments/calendar', { method: 'GET' });
        },
        getByPatientId(patientId) {
            return api.request(`/appointments/patient/${patientId}`, { method: 'GET' });
        },
        getById(id) {
            return api.request(`/appointments/${id}`, { method: 'GET' });
        },
        create(appointmentData) {
            return api.request('/appointments', {
                method: 'POST',
                body: JSON.stringify(appointmentData)
            });
        },
        update(id, appointmentData) {
            return api.request(`/appointments/${id}`, {
                method: 'PUT',
                body: JSON.stringify(appointmentData)
            });
        },
        updateStatus(id, status) {
            return api.request(`/appointments/${id}/status`, {
                method: 'PATCH',
                body: JSON.stringify({ status })
            });
        },
        delete(id) {
            return api.request(`/appointments/${id}`, { method: 'DELETE' });
        }
    },

    // -------------------------------------------------------------
    // Health Records Management Endpoints
    // -------------------------------------------------------------
    records: {
        getAll() {
            return api.request('/records', { method: 'GET' });
        },
        getById(id) {
            return api.request(`/records/${id}`, { method: 'GET' });
        },
        getByPatientId(patientId) {
            return api.request(`/records/patient/${patientId}`, { method: 'GET' });
        },
        create(recordData) {
            return api.request('/records', {
                method: 'POST',
                body: JSON.stringify(recordData)
            });
        },
        update(id, recordData) {
            return api.request(`/records/${id}`, {
                method: 'PUT',
                body: JSON.stringify(recordData)
            });
        },
        delete(id) {
            return api.request(`/records/${id}`, { method: 'DELETE' });
        }
    },

    // -------------------------------------------------------------
    // AI Health Report Explainer Endpoints
    // -------------------------------------------------------------
    ai: {
        getStatus() {
            return api.request('/ai/status', { method: 'GET' });
        },
        explainReport(file, includeHinglish = false, patientId = null) {
            const formData = new FormData();
            formData.append('file', file);
            formData.append('includeHinglish', includeHinglish ? 'true' : 'false');
            if (patientId) {
                formData.append('patientId', patientId);
            }
            return api.request('/ai/explain-report', {
                method: 'POST',
                body: formData
            });
        },
        getSavedReports(patientId = '') {
            const query = patientId ? `?patientId=${encodeURIComponent(patientId)}` : '';
            return api.request(`/ai/reports${query}`, { method: 'GET' });
        },
        getSavedReportById(id) {
            return api.request(`/ai/reports/${id}`, { method: 'GET' });
        },
        deleteSavedReport(id) {
            return api.request(`/ai/reports/${id}`, { method: 'DELETE' });
        }
    }
};

window.api = api;
