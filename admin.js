// Admin Portal JavaScript Logic

let revenueChart = null;
let inventoryChart = null;
let allVehicles = [];
let allRentals = [];

document.addEventListener('DOMContentLoaded', () => {
    // Validate session on load
    checkAuth('Admin').then(user => {
        if (user) {
            // Set minimum dates for coupon expiry
            const todayStr = new Date().toISOString().split('T')[0];
            document.getElementById('couponExpiry').min = todayStr;

            // Load panel stats & logs
            loadDashboardStats();
            loadFleetInventory();
            loadCoupons();
            loadRentalLogs();
        }
    });
});

// Switch Dashboard Tabs
function switchAdminTab(tab) {
    document.getElementById('tabDashboardBtn').classList.toggle('active', tab === 'dashboard');
    document.getElementById('tabFleetBtn').classList.toggle('active', tab === 'fleet');
    document.getElementById('tabCouponsBtn').classList.toggle('active', tab === 'coupons');
    document.getElementById('tabRentalsBtn').classList.toggle('active', tab === 'rentals');
    
    document.getElementById('panel-dashboard').style.display = tab === 'dashboard' ? 'block' : 'none';
    document.getElementById('panel-fleet').style.display = tab === 'fleet' ? 'block' : 'none';
    document.getElementById('panel-coupons').style.display = tab === 'coupons' ? 'block' : 'none';
    document.getElementById('panel-rentals').style.display = tab === 'rentals' ? 'block' : 'none';

    if (tab === 'dashboard') loadDashboardStats();
    if (tab === 'fleet') loadFleetInventory();
    if (tab === 'coupons') loadCoupons();
    if (tab === 'rentals') loadRentalLogs();
}

// Fetch dashboard reports & charts
function loadDashboardStats() {
    fetch('/api/reports/dashboard')
        .then(res => res.json())
        .then(data => {
            // Update labels
            document.getElementById('lblTotalRevenue').textContent = `Rs. ${data.totalRevenue.toFixed(2)}`;
            document.getElementById('lblActiveRentals').textContent = data.activeRentals;
            document.getElementById('lblFleetSize').textContent = data.inventoryStatus.Total;
            document.getElementById('lblAvailableCount').textContent = data.inventoryStatus.Available;

            // Render Chart.js
            renderRevenueChart(data.monthlyRevenue);
            renderInventoryChart(data.inventoryStatus);

            // Render completed rentals table
            renderCompletedRentalsTable(data.completedRentals);
        })
        .catch(err => {
            console.error("Dashboard stats failed to load:", err);
            showToast("Failed to fetch analytical summaries.", "error");
        });
}

// Chart 1: Revenue Line Graph
function renderRevenueChart(monthlyRevenue) {
    const ctx = document.getElementById('adminRevenueChart').getContext('2d');
    
    const labels = Object.keys(monthlyRevenue);
    const dataset = Object.values(monthlyRevenue);

    if (revenueChart) {
        revenueChart.destroy();
    }

    revenueChart = new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels.length > 0 ? labels : ["No data"],
            datasets: [{
                label: 'Monthly Revenue (Rs.)',
                data: dataset.length > 0 ? dataset : [0],
                borderColor: '#00f2fe',
                backgroundColor: 'rgba(0, 242, 254, 0.08)',
                borderWidth: 2,
                fill: true,
                tension: 0.3
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: { grid: { color: 'rgba(255,255,255,0.05)' } },
                x: { grid: { color: 'rgba(255,255,255,0.05)' } }
            },
            plugins: {
                legend: { display: false }
            }
        }
    });
}

// Chart 2: Inventory Distribution Pie
function renderInventoryChart(status) {
    const ctx = document.getElementById('adminInventoryChart').getContext('2d');

    if (inventoryChart) {
        inventoryChart.destroy();
    }

    inventoryChart = new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: ["Available", "Rented", "Maintenance"],
            datasets: [{
                data: [status.Available, status.Rented, status.Maintenance],
                backgroundColor: ['#10b981', '#f97316', '#ef4444'],
                borderWidth: 1,
                borderColor: 'rgba(15, 20, 35, 0.8)'
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom',
                    labels: { color: '#94a3b8', boxWidth: 10, font: { family: 'Outfit', size: 11 } }
                }
            }
        }
    });
}

function renderCompletedRentalsTable(rentals) {
    const tbody = document.getElementById('completedRentalsTableBody');
    if (rentals.length === 0) {
        tbody.innerHTML = `<tr><td colspan="8" class="text-center empty-msg">No completed transactions on record.</td></tr>`;
        return;
    }

    // Fetch vehicles to map names
    fetch('/api/vehicles')
        .then(res => res.json())
        .then(vehicles => {
            const vehicleMap = {};
            vehicles.forEach(v => { vehicleMap[v.vehicleId] = v.vehicleName; });

            let html = '';
            // Limit to last 5 completed rentals for summary page
            const recentCompleted = rentals.slice(0, 5);
            
            recentCompleted.forEach(r => {
                const name = vehicleMap[r.vehicleId] || `Vehicle #${r.vehicleId}`;
                html += `
                    <tr>
                        <td><strong>#${r.rentalId}</strong></td>
                        <td>#${r.customerId}</td>
                        <td>${name}</td>
                        <td>${r.startDate}</td>
                        <td>${r.endDate}</td>
                        <td>${r.actualReturnDate}</td>
                        <td>Rs. ${r.lateFee.toFixed(2)}</td>
                        <td style="color: var(--accent-green); font-weight:700;">Rs. ${r.totalAmount.toFixed(2)}</td>
                    </tr>
                `;
            });
            tbody.innerHTML = html;
        });
}

// Fleet Inventory CRUD Controls
function loadFleetInventory() {
    fetch('/api/vehicles')
        .then(res => res.json())
        .then(vehicles => {
            allVehicles = vehicles;
            renderFleetGrid(vehicles);
        })
        .catch(err => {
            console.error("Failed to load inventory:", err);
            showToast("Failed to fetch fleet inventory.", "error");
        });
}

function renderFleetGrid(vehicles) {
    const grid = document.getElementById('adminFleetGrid');
    if (vehicles.length === 0) {
        grid.innerHTML = `<div class="no-media-msg" style="grid-column:1/-1;">No vehicles exist in inventory. Click Add to insert.</div>`;
        return;
    }

    let html = '';
    vehicles.forEach(v => {
        const iconClass = v.type.toLowerCase() === 'car' ? 'fa-car' : 'fa-motorcycle';
        html += `
            <div class="vehicle-card ${v.status.toLowerCase()}">
                <span class="vehicle-badge-type">${v.type.toUpperCase()}</span>
                <span class="vehicle-status ${v.status.toLowerCase()}">${v.status}</span>
                <div class="vehicle-card-header">
                    <i class="fa-solid ${iconClass} vehicle-icon-fallback"></i>
                </div>
                <div class="vehicle-details">
                    <div class="vehicle-name">${v.vehicleName}</div>
                    <div class="vehicle-price"><strong>Rs. ${v.rentPerDay.toFixed(0)}</strong> / Day</div>
                    <div class="media-actions" style="margin-top: 0.5rem;">
                        <button class="btn btn-secondary" onclick="openVehicleModal(${v.vehicleId})">
                            <i class="fa-solid fa-pen-to-square"></i> Edit
                        </button>
                        <button class="btn btn-danger" onclick="deleteVehicle(${v.vehicleId})">
                            <i class="fa-solid fa-trash-can"></i> Delete
                        </button>
                    </div>
                </div>
            </div>
        `;
    });
    grid.innerHTML = html;
}

// Vehicle Modal Setup
function openVehicleModal(vehicleId = null) {
    const modal = document.getElementById('vehicleModal');
    const title = document.getElementById('vehicleModalTitle');
    
    // Clear inputs
    document.getElementById('modalVehicleId').value = '';
    document.getElementById('modalVehicleName').value = '';
    document.getElementById('modalVehicleType').value = 'Car';
    document.getElementById('modalVehiclePrice').value = '';
    document.getElementById('modalVehicleStatus').value = 'Available';

    if (vehicleId) {
        title.innerHTML = `<i class="fa-solid fa-pen-to-square"></i> Modify Fleet Vehicle Details`;
        const v = allVehicles.find(item => item.vehicleId === vehicleId);
        if (v) {
            document.getElementById('modalVehicleId').value = v.vehicleId;
            document.getElementById('modalVehicleName').value = v.vehicleName;
            document.getElementById('modalVehicleType').value = v.type;
            document.getElementById('modalVehiclePrice').value = v.rentPerDay.toFixed(0);
            document.getElementById('modalVehicleStatus').value = v.status;
        }
    } else {
        title.innerHTML = `<i class="fa-solid fa-plus-circle"></i> Add New Vehicle to Fleet`;
    }

    modal.classList.add('active');
}

function closeVehicleModal() {
    document.getElementById('vehicleModal').classList.remove('active');
}

function submitVehicleForm() {
    const id = document.getElementById('modalVehicleId').value;
    const name = document.getElementById('modalVehicleName').value.trim();
    const type = document.getElementById('modalVehicleType').value;
    const price = document.getElementById('modalVehiclePrice').value;
    const status = document.getElementById('modalVehicleStatus').value;

    if (!name || !price) {
        showToast("Model Name and Price are required.", "error");
        return;
    }

    const payload = {
        vehicleName: name,
        type: type,
        rentPerDay: parseFloat(price),
        status: status
    };

    let url = '/api/vehicles/add';
    if (id) {
        payload.vehicleId = parseInt(id);
        url = '/api/vehicles/update';
    }

    fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    })
    .then(res => {
        if (!res.ok) throw new Error("Database update failed.");
        return res.json();
    })
    .then(data => {
        showToast(data.message, "success");
        closeVehicleModal();
        loadFleetInventory();
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}

function deleteVehicle(vehicleId) {
    if (!confirm("Are you sure you want to delete this vehicle from inventory database?")) {
        return;
    }

    fetch('/api/vehicles/delete', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ vehicleId: vehicleId })
    })
    .then(res => {
        if (!res.ok) throw new Error("Delete failed. Vehicle may have active rental logs.");
        return res.json();
    })
    .then(data => {
        showToast(data.message, "success");
        loadFleetInventory();
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}

// Coupon Administration Controls
function loadCoupons() {
    fetch('/api/coupons')
        .then(res => res.json())
        .then(coupons => {
            renderCouponsTable(coupons);
        })
        .catch(err => {
            console.error("Failed to load coupons:", err);
            showToast("Failed to fetch discount coupons.", "error");
        });
}

function renderCouponsTable(coupons) {
    const tbody = document.getElementById('couponsTableBody');
    if (coupons.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="text-center empty-msg">No coupons are currently active.</td></tr>`;
        return;
    }

    let html = '';
    coupons.forEach(c => {
        html += `
            <tr>
                <td><strong>#${c.couponId}</strong></td>
                <td><span class="coupon-valid-badge">${c.code}</span></td>
                <td><strong>${c.discountPercent.toFixed(0)}% Off</strong></td>
                <td><span style="font-family:'JetBrains Mono';">${c.validUntil}</span></td>
                <td><span class="badge-state ${c.active ? 'completed' : 'cancelled'}">${c.active ? 'Active' : 'Expired'}</span></td>
            </tr>
        `;
    });
    tbody.innerHTML = html;
}

function createPromoCoupon() {
    const code = document.getElementById('couponCode').value.trim();
    const discount = document.getElementById('couponDiscount').value;
    const expiry = document.getElementById('couponExpiry').value;

    if (!code || !discount || !expiry) {
        showToast("All fields are required to create a coupon.", "error");
        return;
    }

    const payload = {
        code: code,
        discountPercent: parseFloat(discount),
        validUntil: expiry
    };

    fetch('/api/coupons/add', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    })
    .then(res => {
        if (!res.ok) throw new Error("Coupon creation failed. Code may already exist.");
        return res.json();
    })
    .then(data => {
        showToast(data.message, "success");
        // Clear fields
        document.getElementById('couponCode').value = '';
        document.getElementById('couponDiscount').value = '';
        document.getElementById('couponExpiry').value = '';
        loadCoupons();
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}

// Rental Log administration
function loadRentalLogs() {
    fetch('/api/rentals/all')
        .then(res => res.json())
        .then(rentals => {
            allRentals = rentals;
            applyRentalSearch();
        })
        .catch(err => {
            console.error("Failed to load rental logs:", err);
            showToast("Failed to fetch system rental logs.", "error");
        });
}

function applyRentalSearch() {
    const query = document.getElementById('inputRentalSearch').value.trim().toLowerCase();
    
    let filtered = allRentals;
    if (query) {
        filtered = allRentals.filter(r => {
            return (
                r.rentalId.toString().includes(query) ||
                r.customerId.toString().includes(query) ||
                r.status.toLowerCase().includes(query) ||
                (r.couponCode && r.couponCode.toLowerCase().includes(query))
            );
        });
    }

    renderRentalLogsTable(filtered);
}

function renderRentalLogsTable(rentals) {
    const tbody = document.getElementById('adminRentalsTableBody');
    if (rentals.length === 0) {
        tbody.innerHTML = `<tr><td colspan="12" class="text-center empty-msg">No rental transaction matches.</td></tr>`;
        return;
    }

    // Fetch vehicles to map names
    fetch('/api/vehicles')
        .then(res => res.json())
        .then(vehicles => {
            const vehicleMap = {};
            vehicles.forEach(v => { vehicleMap[v.vehicleId] = v.vehicleName; });

            let html = '';
            rentals.forEach(r => {
                const name = vehicleMap[r.vehicleId] || `Vehicle #${r.vehicleId}`;
                const returnDate = r.actualReturnDate ? r.actualReturnDate : 'Not returned';
                const isPersonActive = r.status === 'Active';
                
                let actionHtml = '';
                if (isPersonActive) {
                    actionHtml = `
                        <button class="btn btn-success" style="padding: 0.25rem 0.5rem; font-size: 0.7rem;" onclick="forceReturnVehicle(${r.rentalId})">
                            <i class="fa-solid fa-key"></i> Force Return
                        </button>
                    `;
                } else {
                    actionHtml = `<span style="color:var(--text-muted); font-size:0.75rem;">Closed</span>`;
                }

                html += `
                    <tr>
                        <td><strong>#${r.rentalId}</strong></td>
                        <td>#${r.customerId}</td>
                        <td>${name}</td>
                        <td><span style="font-family:'JetBrains Mono'; font-size:0.75rem;">${r.startDate}</span></td>
                        <td><span style="font-family:'JetBrains Mono'; font-size:0.75rem;">${r.endDate}</span></td>
                        <td><span style="font-family:'JetBrains Mono'; font-size:0.75rem;">${returnDate}</span></td>
                        <td>Rs. ${r.baseAmount.toFixed(0)}</td>
                        <td style="color:var(--accent-red);">-Rs. ${r.discountAmount.toFixed(0)}</td>
                        <td style="color:var(--accent-orange);">+Rs. ${r.lateFee.toFixed(0)}</td>
                        <td style="color:var(--accent-green); font-weight:700;">Rs. ${r.totalAmount.toFixed(0)}</td>
                        <td><span class="badge-state ${r.status.toLowerCase()}">${r.status}</span></td>
                        <td>${actionHtml}</td>
                    </tr>
                `;
            });
            tbody.innerHTML = html;
        });
}

function forceReturnVehicle(rentalId) {
    if (!confirm(`Are you closing this rental ID #${rentalId} on behalf of customer?\nSystem will calculate any late fee penalties.`)) {
        return;
    }

    fetch('/api/rentals/return', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ rentalId: rentalId })
    })
    .then(res => {
        if (!res.ok) return res.json().then(d => { throw new Error(d.message); });
        return res.json();
    })
    .then(data => {
        showToast("Vehicle returned and rental completed successfully!", "success");
        loadRentalLogs();
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}
