const state = {
    token: sessionStorage.getItem("gridwatch.token"),
    email: sessionStorage.getItem("gridwatch.email"),
    role: sessionStorage.getItem("gridwatch.role"),
    authMode: "login",
    consumers: [],
    toastTimeout: null
};

const $ = (selector) => document.querySelector(selector);
const escapeHTML = (value) => String(value ?? "").replace(/[&<>"']/g, (character) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
})[character]);
const formatKwh = (value) => `${Number(value || 0).toLocaleString(undefined, {
    maximumFractionDigits: 2
})} kWh`;
const formatDate = (value) => value
    ? new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value))
    : "—";

async function api(path, options = {}) {
    const headers = { "Content-Type": "application/json", ...options.headers };
    if (state.token) headers.Authorization = `Bearer ${state.token}`;
    const response = await fetch(path, { ...options, headers });
    const text = await response.text();
    let payload = null;
    if (text) {
        try {
            payload = JSON.parse(text);
        } catch {
            payload = { detail: text };
        }
    }
    if (!response.ok) {
        if (response.status === 401 && state.token) signOut(false);
        throw new Error(payload?.detail || payload?.message || `Request failed (${response.status}).`);
    }
    return payload;
}

function showToast(message, success = false) {
    const toast = $("#toast");
    toast.textContent = message;
    toast.classList.toggle("success", success);
    toast.classList.add("visible");
    clearTimeout(state.toastTimeout);
    state.toastTimeout = setTimeout(() => toast.classList.remove("visible"), 4400);
}

function setBusy(button, busy, label) {
    if (!button.dataset.originalLabel) button.dataset.originalLabel = button.textContent;
    button.disabled = busy;
    button.textContent = busy ? label : button.dataset.originalLabel;
}

function showAuth() {
    $("#auth-screen").classList.remove("hidden");
    $("#app-shell").classList.add("hidden");
    const registering = state.authMode === "register";
    $("#auth-heading").textContent = registering ? "Start with a clearer view." : "A clearer view of energy.";
    $("#auth-submit").textContent = registering ? "Create account" : "Sign in";
    $("#auth-password").autocomplete = registering ? "new-password" : "current-password";
    $("#auth-password-label").textContent = registering ? "Password · at least 12 characters" : "Password";
    $("#auth-toggle-copy").replaceChildren(
        document.createTextNode(registering ? "Already have an account? " : "New to GridWatch? ")
    );
    const toggle = document.createElement("button");
    toggle.id = "auth-toggle";
    toggle.className = "text-button";
    toggle.type = "button";
    toggle.textContent = registering ? "Sign in" : "Create an account";
    toggle.addEventListener("click", () => {
        state.authMode = registering ? "login" : "register";
        showAuth();
    });
    $("#auth-toggle-copy").append(toggle);
}

function showApplication() {
    $("#auth-screen").classList.add("hidden");
    $("#app-shell").classList.remove("hidden");
    $("#user-email").textContent = state.email || "";
    $("#user-avatar").textContent = (state.email || "U").slice(0, 1).toUpperCase();
    $("#user-role").textContent = state.role || "USER";
    document.querySelectorAll(".admin-only").forEach((element) => {
        element.classList.toggle("hidden", state.role !== "ADMIN");
    });
    $("#dashboard-date").textContent = new Intl.DateTimeFormat(undefined, {
        weekday: "long", month: "long", day: "numeric"
    }).format(new Date());
}

function signOut(showMessage = true) {
    sessionStorage.removeItem("gridwatch.token");
    sessionStorage.removeItem("gridwatch.email");
    sessionStorage.removeItem("gridwatch.role");
    state.token = null;
    state.email = null;
    state.role = null;
    state.authMode = "login";
    if (showMessage) showToast("You have signed out.", true);
    showAuth();
}

async function signIn(email, password) {
    const result = await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password })
    });
    state.token = result.accessToken;
    state.email = result.email;
    state.role = result.role;
    sessionStorage.setItem("gridwatch.token", state.token);
    sessionStorage.setItem("gridwatch.email", state.email);
    sessionStorage.setItem("gridwatch.role", state.role);
    showApplication();
    await loadDashboard();
}

function cellMessage(target, message, columns = 1) {
    $(target).innerHTML = `<tr><td colspan="${columns}" class="empty-cell">${escapeHTML(message)}</td></tr>`;
}

function statusPill(status) {
    const suspicious = status === "SUSPICIOUS";
    return `<span class="status-pill${suspicious ? " status-suspicious" : ""}">${suspicious ? "Potential review" : "Normal"}</span>`;
}

function renderReadingRows(readings, target) {
    if (!readings.length) return cellMessage(target, "No readings yet. Record one to see it here.", 6);
    $(target).innerHTML = readings.map((reading) => `
        <tr>
            <td><span class="primary-cell">${escapeHTML(reading.consumerName)}</span></td>
            <td>${escapeHTML(reading.meterNumber)}</td>
            <td><span class="primary-cell">${formatKwh(reading.consumptionKwh)}</span></td>
            <td><span class="source-pill${reading.source === "SIMULATED" ? " source-simulated" : ""}">${escapeHTML(reading.source)}</span></td>
            <td title="${escapeHTML(reading.detectionReason)}">${statusPill(reading.detectionStatus)}</td>
            <td>${escapeHTML(formatDate(reading.recordedAt))}</td>
        </tr>`).join("");
}

function drawTrend(points) {
    const canvas = $("#trend-chart");
    const rect = canvas.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    const ratio = window.devicePixelRatio || 1;
    canvas.width = Math.floor(rect.width * ratio);
    canvas.height = Math.floor(rect.height * ratio);
    const context = canvas.getContext("2d");
    context.scale(ratio, ratio);
    const width = rect.width;
    const height = rect.height;
    const pad = { top: 14, right: 9, bottom: 25, left: 39 };
    const chartWidth = width - pad.left - pad.right;
    const chartHeight = height - pad.top - pad.bottom;
    const values = points.map((point) => Number(point.consumptionKwh || 0));
    const max = Math.max(...values, 1) * 1.2;
    context.font = "10px system-ui, sans-serif";
    context.textBaseline = "middle";
    for (let index = 0; index <= 3; index++) {
        const y = pad.top + (chartHeight * index) / 3;
        context.beginPath();
        context.moveTo(pad.left, y);
        context.lineTo(width - pad.right, y);
        context.strokeStyle = "#edf0f5";
        context.stroke();
        context.fillStyle = "#a0a9b5";
        context.textAlign = "right";
        context.fillText((max * (3 - index) / 3).toFixed(0), pad.left - 8, y);
    }
    if (!points.length) return;
    const coordinates = points.map((point, index) => ({
        x: pad.left + chartWidth * (points.length === 1 ? 0.5 : index / (points.length - 1)),
        y: pad.top + chartHeight * (1 - Number(point.consumptionKwh || 0) / max),
        date: point.date
    }));
    context.beginPath();
    coordinates.forEach((point, index) => {
        if (index === 0) context.moveTo(point.x, point.y);
        else context.lineTo(point.x, point.y);
    });
    context.strokeStyle = "#637df1";
    context.lineWidth = 2.5;
    context.lineJoin = "round";
    context.stroke();
    const gradient = context.createLinearGradient(0, pad.top, 0, height - pad.bottom);
    gradient.addColorStop(0, "#637df126");
    gradient.addColorStop(1, "#637df100");
    context.lineTo(coordinates[coordinates.length - 1].x, height - pad.bottom);
    context.lineTo(coordinates[0].x, height - pad.bottom);
    context.closePath();
    context.fillStyle = gradient;
    context.fill();
    coordinates.forEach((point, index) => {
        context.beginPath();
        context.arc(point.x, point.y, 3.5, 0, Math.PI * 2);
        context.fillStyle = "#fff";
        context.fill();
        context.strokeStyle = "#637df1";
        context.lineWidth = 2;
        context.stroke();
        context.fillStyle = "#98a2b1";
        context.textAlign = "center";
        context.textBaseline = "alphabetic";
        context.fillText(new Intl.DateTimeFormat(undefined, { weekday: "short" }).format(
            new Date(`${point.date}T12:00:00Z`)
        ), point.x, height - 5);
        if (index === coordinates.length - 1) context.textBaseline = "middle";
    });
}

async function loadDashboard() {
    const summary = await api("/api/dashboard");
    $("#metric-consumers").textContent = Number(summary.totalConsumers).toLocaleString();
    $("#metric-consumption").textContent = formatKwh(summary.totalConsumptionKwh);
    $("#metric-normal").textContent = Number(summary.normalReadings).toLocaleString();
    $("#metric-suspicious").textContent = Number(summary.suspiciousReadings).toLocaleString();
    $("#metric-unreviewed").textContent = Number(summary.unreviewedAlerts).toLocaleString();
    const count = Number(summary.unreviewedAlerts);
    $("#nav-alert-count").textContent = count > 99 ? "99+" : String(count);
    $("#nav-alert-count").classList.toggle("hidden", state.role !== "ADMIN" || count === 0);
    drawTrend(summary.sevenDayTrend);
    if (state.role === "ADMIN") {
        const readings = await api("/api/readings");
        renderReadingRows(readings.slice(0, 7), "#recent-readings");
    } else {
        cellMessage("#recent-readings", "Ask your administrator to assign a consumer account to your email.", 6);
    }
}

async function loadConsumers() {
    state.consumers = await api("/api/consumers");
    $("#consumer-count").textContent = `${state.consumers.length} record${state.consumers.length === 1 ? "" : "s"}`;
    if (!state.consumers.length) {
        cellMessage("#consumer-table", "No consumers yet. Add one using the form.", 4);
    } else {
        $("#consumer-table").innerHTML = state.consumers.map((consumer) => `
            <tr>
                <td><span class="primary-cell">${escapeHTML(consumer.name)}</span><span class="secondary-cell">${escapeHTML(consumer.address)}</span></td>
                <td>${escapeHTML(consumer.meterNumber)}</td>
                <td>${consumer.ownerEmail ? escapeHTML(consumer.ownerEmail) : '<span class="secondary-cell">Not assigned</span>'}</td>
                <td><div class="row-actions"><button class="table-action" data-edit-consumer="${consumer.id}">Edit</button><button class="table-action" data-delete-consumer="${consumer.id}">Delete</button></div></td>
            </tr>`).join("");
    }
    const options = `<option value="">Select a consumer</option>` + state.consumers.map((consumer) =>
        `<option value="${consumer.id}">${escapeHTML(consumer.name)} · ${escapeHTML(consumer.meterNumber)}</option>`
    ).join("");
    $("#reading-consumer").innerHTML = options;
    $("#simulation-consumer").innerHTML = options;
}

async function loadReadings() {
    renderReadingRows(await api("/api/readings"), "#readings-table");
}

async function loadAlerts() {
    const alerts = await api("/api/alerts");
    const pending = alerts.filter((alert) => !alert.reviewed).length;
    $("#alert-count").textContent = `${alerts.length} alert${alerts.length === 1 ? "" : "s"}`;
    $("#metric-unreviewed").textContent = String(pending);
    $("#nav-alert-count").textContent = pending > 99 ? "99+" : String(pending);
    $("#nav-alert-count").classList.toggle("hidden", pending === 0);
    if (!alerts.length) {
        cellMessage("#alerts-table", "No suspicious activity alerts. Unusual readings will appear here for review.", 6);
        return;
    }
    $("#alerts-table").innerHTML = alerts.map((alert) => `
        <tr>
            <td><span class="primary-cell">${escapeHTML(alert.consumerName)}</span><span class="secondary-cell">${escapeHTML(alert.meterNumber)}</span></td>
            <td><span class="primary-cell">${formatKwh(alert.consumptionKwh)}</span><span class="secondary-cell">Baseline ${formatKwh(alert.baselineKwh)}</span></td>
            <td><span class="status-pill status-suspicious">${Number(alert.deviationPercent).toFixed(1)}%</span></td>
            <td title="${escapeHTML(alert.reason)}">${escapeHTML(alert.reason)}</td>
            <td>${escapeHTML(formatDate(alert.createdAt))}</td>
            <td>${alert.reviewed
                ? '<span class="status-pill status-reviewed">Reviewed</span>'
                : `<button class="table-action" data-review-alert="${alert.id}">Mark reviewed</button>`}</td>
        </tr>`).join("");
}

function displayView(name) {
    const titles = { dashboard: "Overview", consumers: "Consumers", readings: "Meter readings", alerts: "Alerts", reports: "Reports" };
    if (state.role !== "ADMIN" && ["consumers", "readings", "alerts"].includes(name)) return;
    document.querySelectorAll(".view").forEach((view) => view.classList.add("hidden"));
    const view = $(`#view-${name}`);
    if (!view) return;
    view.classList.remove("hidden");
    document.querySelectorAll(".navigation .nav-link").forEach((link) =>
        link.classList.toggle("active", link.dataset.viewLink === name)
    );
    $("#page-title").textContent = titles[name] || "Overview";
    if (name === "dashboard") loadDashboard().catch((error) => showToast(error.message));
    if (name === "consumers" || name === "readings") {
        loadConsumers().then(() => name === "readings" ? loadReadings() : undefined)
            .catch((error) => showToast(error.message));
    }
    if (name === "alerts") loadAlerts().catch((error) => showToast(error.message));
}

function resetConsumerForm() {
    $("#consumer-form").reset();
    $("#consumer-id").value = "";
    $("#consumer-form-title").textContent = "Add a consumer";
    $("#consumer-submit").textContent = "Add consumer";
    $("#consumer-cancel").classList.add("hidden");
}

async function runReport() {
    const period = $("#report-period").value;
    let path;
    if (period === "daily") {
        const date = $("#report-date").value || new Date().toISOString().slice(0, 10);
        path = `/api/reports/daily?date=${encodeURIComponent(date)}`;
    } else {
        const value = $("#report-month").value || new Date().toISOString().slice(0, 7);
        const [year, month] = value.split("-");
        path = `/api/reports/monthly?year=${encodeURIComponent(year)}&month=${encodeURIComponent(month)}`;
    }
    const report = await api(path);
    $("#report-summary").classList.remove("hidden");
    $("#report-period-value").textContent = report.period;
    $("#report-total").textContent = formatKwh(report.totalConsumptionKwh);
    $("#report-consumer-total").textContent = String(report.consumers.length);
    $("#report-suspicious-total").textContent = String(report.suspiciousReadings.length);
    if (!report.consumers.length) {
        cellMessage("#report-consumers", "No meter readings were recorded in this period.", 3);
    } else {
        $("#report-consumers").innerHTML = report.consumers.map((item) => `
            <tr><td><span class="primary-cell">${escapeHTML(item.consumerName)}</span></td>
            <td>${Number(item.readingCount).toLocaleString()}</td><td>${formatKwh(item.consumptionKwh)}</td></tr>`).join("");
    }
    if (!report.suspiciousReadings.length) {
        cellMessage("#report-suspicious", "No potentially suspicious readings were recorded in this period.", 5);
    } else {
        $("#report-suspicious").innerHTML = report.suspiciousReadings.map((item) => `
            <tr><td>${escapeHTML(item.consumerName)}</td><td>${formatKwh(item.consumptionKwh)}</td>
            <td>${item.baselineKwh == null ? "—" : formatKwh(item.baselineKwh)}</td>
            <td>${item.deviationPercent == null ? "—" : `${Number(item.deviationPercent).toFixed(1)}%`}</td>
            <td title="${escapeHTML(item.reason)}">${escapeHTML(item.reason)}</td></tr>`).join("");
    }
}

$("#auth-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = $("#auth-submit");
    const email = $("#auth-email").value.trim();
    const password = $("#auth-password").value;
    setBusy(button, true, state.authMode === "register" ? "Creating account…" : "Signing in…");
    try {
        if (state.authMode === "register") {
            await api("/api/auth/register", {
                method: "POST",
                body: JSON.stringify({ email, password })
            });
        }
        await signIn(email, password);
        showToast("You are signed in.", true);
    } catch (error) {
        showToast(error.message);
    } finally {
        setBusy(button, false);
    }
});

$("#auth-toggle").addEventListener("click", () => {
    state.authMode = state.authMode === "login" ? "register" : "login";
    showAuth();
});

document.querySelectorAll("[data-view-link]").forEach((button) => {
    button.addEventListener("click", () => displayView(button.dataset.viewLink));
});

$("#sign-out").addEventListener("click", () => signOut());

$("#consumer-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const id = $("#consumer-id").value;
    const button = $("#consumer-submit");
    setBusy(button, true, id ? "Saving…" : "Adding…");
    try {
        const consumer = {
            name: $("#consumer-name").value.trim(),
            address: $("#consumer-address").value.trim(),
            meterNumber: $("#consumer-meter").value.trim(),
            ownerEmail: $("#consumer-owner").value.trim() || null
        };
        await api(id ? `/api/consumers/${id}` : "/api/consumers", {
            method: id ? "PUT" : "POST", body: JSON.stringify(consumer)
        });
        resetConsumerForm();
        await loadConsumers();
        await loadDashboard();
        showToast(id ? "Consumer updated." : "Consumer added.", true);
    } catch (error) {
        showToast(error.message);
    } finally {
        setBusy(button, false);
    }
});

$("#consumer-cancel").addEventListener("click", resetConsumerForm);

$("#consumer-table").addEventListener("click", async (event) => {
    const edit = event.target.closest("[data-edit-consumer]");
    const remove = event.target.closest("[data-delete-consumer]");
    if (edit) {
        const consumer = state.consumers.find((item) => item.id === Number(edit.dataset.editConsumer));
        if (!consumer) return;
        $("#consumer-id").value = String(consumer.id);
        $("#consumer-name").value = consumer.name;
        $("#consumer-address").value = consumer.address;
        $("#consumer-meter").value = consumer.meterNumber;
        $("#consumer-owner").value = consumer.ownerEmail || "";
        $("#consumer-form-title").textContent = "Update consumer";
        $("#consumer-submit").textContent = "Save changes";
        $("#consumer-cancel").classList.remove("hidden");
        $("#consumer-name").focus();
    }
    if (remove && window.confirm("Delete this consumer? Consumers with meter readings cannot be deleted.")) {
        try {
            await api(`/api/consumers/${remove.dataset.deleteConsumer}`, { method: "DELETE" });
            await loadConsumers();
            await loadDashboard();
            showToast("Consumer deleted.", true);
        } catch (error) {
            showToast(error.message);
        }
    }
});

$("#reading-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = event.submitter;
    setBusy(button, true, "Recording…");
    try {
        const recordedAt = $("#reading-time").value
            ? new Date($("#reading-time").value).toISOString() : null;
        const reading = await api("/api/readings", {
            method: "POST",
            body: JSON.stringify({
                consumerId: Number($("#reading-consumer").value),
                consumptionKwh: Number($("#reading-kwh").value),
                recordedAt,
                source: $("#reading-source").value
            })
        });
        $("#reading-form").reset();
        await refreshReadingViews();
        showToast(reading.detectionStatus === "SUSPICIOUS"
            ? "Reading recorded and flagged for administrator review. This is not proof of theft."
            : "Reading recorded and analyzed.", true);
    } catch (error) {
        showToast(error.message);
    } finally {
        setBusy(button, false);
    }
});

$("#simulation-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = event.submitter;
    setBusy(button, true, "Generating…");
    try {
        const readings = await api("/api/readings/simulate", {
            method: "POST",
            body: JSON.stringify({
                consumerId: Number($("#simulation-consumer").value),
                count: Number($("#simulation-count").value),
                includeAnomaly: $("#simulation-anomaly").checked
            })
        });
        await refreshReadingViews();
        const flagged = readings.filter((reading) => reading.detectionStatus === "SUSPICIOUS").length;
        showToast(`${readings.length} clearly labelled simulated reading(s) created. ${flagged} flagged for review; no theft determination was made.`, true);
    } catch (error) {
        showToast(error.message);
    } finally {
        setBusy(button, false);
    }
});

async function refreshReadingViews() {
    await Promise.all([loadDashboard(), loadReadings(), loadAlerts()]);
}

$("#alerts-table").addEventListener("click", async (event) => {
    const button = event.target.closest("[data-review-alert]");
    if (!button) return;
    try {
        await api(`/api/alerts/${button.dataset.reviewAlert}/review`, { method: "PATCH" });
        await Promise.all([loadAlerts(), loadDashboard()]);
        showToast("Alert marked as reviewed.", true);
    } catch (error) {
        showToast(error.message);
    }
});

$("#report-period").addEventListener("change", () => {
    const monthly = $("#report-period").value === "monthly";
    $("#report-date-label").classList.toggle("hidden", monthly);
    $("#report-date").classList.toggle("hidden", monthly);
    $("#report-month-label").classList.toggle("hidden", !monthly);
    $("#report-month").classList.toggle("hidden", !monthly);
});

$("#report-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
        await runReport();
    } catch (error) {
        showToast(error.message);
    }
});

let chartResize;
window.addEventListener("resize", () => {
    clearTimeout(chartResize);
    chartResize = setTimeout(() => {
        if (!$("#view-dashboard").classList.contains("hidden")) loadDashboard().catch((error) => showToast(error.message));
    }, 140);
});

async function start() {
    const today = new Date();
    $("#report-date").value = today.toISOString().slice(0, 10);
    $("#report-month").value = today.toISOString().slice(0, 7);
    if (!state.token) {
        showAuth();
        return;
    }
    try {
        showApplication();
        await loadDashboard();
    } catch (error) {
        showToast(error.message);
        if (!state.token) showAuth();
    }
}

start();
