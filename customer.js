// Customer Portal JavaScript Logic

let loggedInUser = null;
let selectedVehicle = null;
let couponDiscountPercent = 0.0;
const rentalUpiId = 'visionrentals@upi';

document.addEventListener('DOMContentLoaded', () => {
    // Validate session on load
    checkAuth('Customer').then(user => {
        if (user) {
            loggedInUser = user;
            document.getElementById('lblCustomerName').textContent = user.customer.name;
            
            // Set minimum dates for booking to today
            const todayStr = new Date().toISOString().split('T')[0];
            document.getElementById('bookStartDate').min = todayStr;
            document.getElementById('bookEndDate').min = todayStr;

            // Load Fleet catalog
            loadCatalog();
            // Load current rental registry
            loadCustomerRentals();
        }
    });
});

// Switch Dashboard Tabs
function switchCustomerTab(tab) {
    document.getElementById('tabCatalogBtn').classList.toggle('active', tab === 'catalog');
    document.getElementById('tabRentalsBtn').classList.toggle('active', tab === 'rentals');
    
    document.getElementById('panel-catalog').style.display = tab === 'catalog' ? 'block' : 'none';
    document.getElementById('panel-rentals').style.display = tab === 'rentals' ? 'block' : 'none';

    if (tab === 'catalog') loadCatalog();
    if (tab === 'rentals') loadCustomerRentals();
}

// Fetch and load catalog
function loadCatalog() {
    const type = document.getElementById('filterType').value;
    const maxPrice = document.getElementById('filterMaxPrice').value;

    let url = `/api/vehicles/search?type=${type}`;
    if (maxPrice) {
        url += `&maxPrice=${maxPrice}`;
    }

    fetch(url)
        .then(res => res.json())
        .then(vehicles => {
            renderCatalogGrid(vehicles);
        })
        .catch(err => {
            console.error("Failed to load vehicle catalog:", err);
            showToast("Failed to fetch fleet catalog.", "error");
        });
}

function renderCatalogGrid(vehicles) {
    const grid = document.getElementById('catalogGrid');
    if (vehicles.length === 0) {
        grid.innerHTML = `<div class="no-media-msg" style="grid-column:1/-1;">No vehicles available matching your search criteria.</div>`;
        return;
    }

    let html = '';
    vehicles.forEach(v => {
        const isAvailable = v.status === 'Available';
        const cardClass = !isAvailable ? v.status.toLowerCase() : '';
        const iconClass = v.type.toLowerCase() === 'car' ? 'fa-car' : 'fa-motorcycle';

        html += `
            <div class="vehicle-card ${cardClass}">
                <span class="vehicle-badge-type">${v.type.toUpperCase()}</span>
                <span class="vehicle-status ${v.status.toLowerCase()}">${v.status}</span>
                <div class="vehicle-card-header">
                    <i class="fa-solid ${iconClass} vehicle-icon-fallback"></i>
                </div>
                <div class="vehicle-details">
                    <div class="vehicle-name">${v.vehicleName}</div>
                    <div class="vehicle-price"><strong>Rs. ${v.rentPerDay.toFixed(0)}</strong> / Day</div>
                    ${isAvailable ? 
                        `<button class="btn btn-primary btn-full" onclick="openBookingModal(${v.vehicleId}, '${v.vehicleName}', ${v.rentPerDay})">
                            <i class="fa-solid fa-calendar-check"></i> Book Now
                         </button>` : 
                        `<button class="btn btn-secondary btn-full" disabled>Not Available</button>`
                    }
                </div>
            </div>
        `;
    });
    grid.innerHTML = html;
}

function resetCatalogFilters() {
    document.getElementById('filterType').value = 'All';
    document.getElementById('filterMaxPrice').value = '';
    loadCatalog();
}

// Booking Modal Controls
function openBookingModal(vehicleId, vehicleName, rentPerDay) {
    selectedVehicle = { id: vehicleId, name: vehicleName, price: rentPerDay };
    couponDiscountPercent = 0.0;

    document.getElementById('bookVehicleId').value = vehicleId;
    document.getElementById('bookVehicleName').textContent = vehicleName;
    document.getElementById('bookVehiclePrice').textContent = `Rs. ${rentPerDay.toFixed(2)}`;
    
    // Clear inputs
    document.getElementById('bookStartDate').value = '';
    document.getElementById('bookEndDate').value = '';
    document.getElementById('bookCouponCode').value = '';
    document.getElementById('couponValidationFeedback').className = '';
    document.getElementById('couponValidationFeedback').textContent = '';
    
    // Reset costs
    document.getElementById('lblBaseCost').textContent = 'Rs. 0.00';
    document.getElementById('lblDiscountCost').textContent = '- Rs. 0.00';
    document.getElementById('lblTotalCost').textContent = 'Rs. 0.00';
    document.getElementById('bookPaymentMode').value = 'Card';
    document.getElementById('cardHolderName').value = '';
    document.getElementById('cardNumber').value = '';
    document.getElementById('cardExpiry').value = '';
    document.getElementById('cardCvv').value = '';
    updatePaymentMethod();

    document.getElementById('bookingModal').classList.add('active');
}

function closeBookingModal() {
    document.getElementById('bookingModal').classList.remove('active');
    selectedVehicle = null;
}

// Cost calculation
function calculateBookingCosts() {
    if (!selectedVehicle) return;

    const startVal = document.getElementById('bookStartDate').value;
    const endVal = document.getElementById('bookEndDate').value;

    if (!startVal || !endVal) return;

    const startDate = new Date(startVal);
    const endDate = new Date(endVal);

    if (endDate <= startDate) {
        document.getElementById('lblBaseCost').textContent = 'Rs. 0.00';
        document.getElementById('lblDiscountCost').textContent = '- Rs. 0.00';
        document.getElementById('lblTotalCost').textContent = 'Rs. 0.00';
        return;
    }

    const diffTime = Math.abs(endDate - startDate);
    const diffDays = Math.max(1, Math.ceil(diffTime / (1000 * 60 * 60 * 24)));

    const baseAmount = selectedVehicle.price * diffDays;
    const discountAmount = baseAmount * (couponDiscountPercent / 100.0);
    const totalAmount = baseAmount - discountAmount;

    document.getElementById('lblBaseCost').textContent = `Rs. ${baseAmount.toFixed(2)} (${diffDays} Day${diffDays > 1 ? 's' : ''})`;
    document.getElementById('lblDiscountCost').textContent = `- Rs. ${discountAmount.toFixed(2)}`;
    document.getElementById('lblTotalCost').textContent = `Rs. ${totalAmount.toFixed(2)}`;
    updateUpiQrCode();
}

function bookingTotal() {
    if (!selectedVehicle) return 0;
    const start = document.getElementById('bookStartDate').value;
    const end = document.getElementById('bookEndDate').value;
    if (!start || !end) return 0;
    const days = Math.ceil((new Date(end) - new Date(start)) / (1000 * 60 * 60 * 24));
    return days > 0 ? selectedVehicle.price * days * (1 - couponDiscountPercent / 100) : 0;
}

function updatePaymentMethod() {
    const paymentMode = document.getElementById('bookPaymentMode').value;
    document.getElementById('cardPaymentDetails').style.display = paymentMode === 'Card' ? 'block' : 'none';
    document.getElementById('upiPaymentDetails').style.display = paymentMode === 'UPI' ? 'block' : 'none';
    if (paymentMode === 'UPI') updateUpiQrCode();
}

function updateUpiQrCode() {
    const container = document.getElementById('upiQrCode');
    const summary = document.getElementById('upiPaymentSummary');
    if (!container || !summary) return;
    const amount = bookingTotal();
    const upiUri = `upi://pay?pa=${encodeURIComponent(rentalUpiId)}&pn=${encodeURIComponent('Vision Vehicle Rentals')}&am=${amount.toFixed(2)}&cu=INR`;
    container.replaceChildren();
    if (typeof QRCode !== 'undefined') {
        new QRCode(container, { text: upiUri, width: 180, height: 180, correctLevel: QRCode.CorrectLevel.M });
    } else {
        container.textContent = 'QR code could not be loaded.';
    }
    summary.textContent = amount > 0
        ? `Pay Rs. ${amount.toFixed(2)} to ${rentalUpiId}`
        : `Select valid rental dates to create the payment amount for ${rentalUpiId}.`;
}

function validCardNumber(number) {
    const digits = number.replace(/\s/g, '');
    if (!/^\d{13,19}$/.test(digits)) return false;
    let sum = 0;
    let doubleDigit = false;
    for (let i = digits.length - 1; i >= 0; i--) {
        let digit = Number(digits[i]);
        if (doubleDigit && (digit *= 2) > 9) digit -= 9;
        sum += digit;
        doubleDigit = !doubleDigit;
    }
    return sum % 10 === 0;
}

function validCardExpiry(expiry) {
    const match = /^(0[1-9]|1[0-2])\/(\d{2})$/.exec(expiry);
    if (!match) return false;
    const expiryDate = new Date(2000 + Number(match[2]), Number(match[1]), 0);
    return expiryDate >= new Date(new Date().getFullYear(), new Date().getMonth(), 1);
}

// Validate Promo Code
function verifyCouponCode() {
    const code = document.getElementById('bookCouponCode').value.trim();
    const feedback = document.getElementById('couponValidationFeedback');

    if (!code) {
        feedback.textContent = "";
        couponDiscountPercent = 0.0;
        calculateBookingCosts();
        return;
    }

    fetch(`/api/coupons/validate?code=${code}`)
        .then(res => {
            if (!res.ok) throw new Error();
            return res.json();
        })
        .then(coupon => {
            couponDiscountPercent = coupon.discountPercent;
            feedback.className = "coupon-valid-badge";
            feedback.textContent = `✔ Applied! ${coupon.discountPercent.toFixed(0)}% Off discount.`;
            calculateBookingCosts();
            showToast("Promo coupon code applied!", "success");
        })
        .catch(() => {
            couponDiscountPercent = 0.0;
            feedback.className = "help-text";
            feedback.style.color = "var(--accent-red)";
            feedback.textContent = "❌ Invalid or expired coupon code.";
            calculateBookingCosts();
        });
}

// Submit Reservation booking
function submitRentalBooking() {
    const vehicleId = document.getElementById('bookVehicleId').value;
    const startDate = document.getElementById('bookStartDate').value;
    const endDate = document.getElementById('bookEndDate').value;
    const couponCode = document.getElementById('bookCouponCode').value.trim();
    const paymentMode = document.getElementById('bookPaymentMode').value;

    if (!startDate || !endDate) {
        showToast("Please pick start and end dates.", "error");
        return;
    }

    if (new Date(endDate) <= new Date(startDate)) {
        showToast("Return date must be after the booking start date.", "error");
        return;
    }

    if (paymentMode === 'Card') {
        const holder = document.getElementById('cardHolderName').value.trim();
        const number = document.getElementById('cardNumber').value;
        const expiry = document.getElementById('cardExpiry').value.trim();
        const cvv = document.getElementById('cardCvv').value;
        if (!holder || !validCardNumber(number) || !validCardExpiry(expiry) || !/^\d{3,4}$/.test(cvv)) {
            showToast('Enter valid cardholder, card number, expiry date, and CVV.', 'error');
            return;
        }
    }

    const payload = {
        vehicleId: vehicleId,
        startDate: startDate,
        endDate: endDate,
        couponCode: couponCode,
        paymentMode: paymentMode
    };

    fetch('/api/rentals/book', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    })
    .then(res => {
        if (!res.ok) return res.json().then(d => { throw new Error(d.message); });
        return res.json();
    })
    .then(data => {
        showToast(data.message, "success");
        closeBookingModal();
        switchCustomerTab('rentals');
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}

// Get customer rental logs
function loadCustomerRentals() {
    fetch('/api/rentals/customer')
        .then(res => res.json())
        .then(rentals => {
            renderRentalsTable(rentals);
        })
        .catch(err => {
            console.error("Failed to load user rentals:", err);
            showToast("Failed to fetch bookings register.", "error");
        });
}

// Fetch all vehicles once so that we can map vehicle_id to vehicle_name in the table!
function renderRentalsTable(rentals) {
    const tbody = document.getElementById('rentalsTableBody');
    if (rentals.length === 0) {
        tbody.innerHTML = `<tr><td colspan="9" class="text-center empty-msg">You have no active or completed rentals.</td></tr>`;
        return;
    }

    // Fetch vehicles list to map names
    fetch('/api/vehicles')
        .then(res => res.json())
        .then(vehicles => {
            const vehicleMap = {};
            vehicles.forEach(v => { vehicleMap[v.vehicleId] = v.vehicleName; });

            let html = '';
            rentals.forEach(r => {
                const vehicleName = vehicleMap[r.vehicleId] || `Vehicle #${r.vehicleId}`;
                const statusBadge = r.status.toLowerCase();
                
                const isBookingActive = r.status === 'Active';
                const today = new Date().toISOString().split('T')[0];
                const startDateStr = r.startDate.toString();
                
                // Allow cancellation if active and hasn't started yet
                const canCancel = isBookingActive && (startDateStr > today);

                let actionButtonHtml = '';
                if (isBookingActive) {
                    if (canCancel) {
                        actionButtonHtml = `
                            <button class="btn btn-danger" style="padding: 0.3rem 0.6rem; font-size: 0.72rem;" onclick="cancelBooking(${r.rentalId})">
                                <i class="fa-solid fa-ban"></i> Cancel
                            </button>
                        `;
                    } else {
                        actionButtonHtml = `
                            <button class="btn btn-success" style="padding: 0.3rem 0.6rem; font-size: 0.72rem;" onclick="returnVehicle(${r.rentalId})">
                                <i class="fa-solid fa-key"></i> Return Fleet
                            </button>
                        `;
                    }
                } else {
                    actionButtonHtml = `<span style="color:var(--text-muted); font-size:0.75rem;">Closed</span>`;
                }

                html += `
                    <tr>
                        <td><strong>#${r.rentalId}</strong></td>
                        <td>${vehicleName}</td>
                        <td><span style="font-family: 'JetBrains Mono'; font-size:0.78rem;">${r.startDate}</span></td>
                        <td><span style="font-family: 'JetBrains Mono'; font-size:0.78rem;">${r.endDate}</span></td>
                        <td>${r.couponCode ? `<span class="coupon-valid-badge">${r.couponCode}</span>` : 'None'}</td>
                        <td><strong>Rs. ${r.totalAmount.toFixed(2)}</strong></td>
                        <td><span class="badge-state ${statusBadge}">${r.status}</span></td>
                        <td>${actionButtonHtml}</td>
                        <td>
                            <button class="btn btn-secondary" style="padding: 0.3rem 0.6rem; font-size: 0.72rem;" onclick="openReceiptModal(${r.rentalId}, '${vehicleName}')">
                                <i class="fa-solid fa-file-invoice"></i> Receipt
                            </button>
                        </td>
                    </tr>
                `;
            });
            tbody.innerHTML = html;
        })
        .catch(err => {
            console.error("Error mapping vehicle names in rentals table:", err);
        });
}

// Return vehicle action
function returnVehicle(rentalId) {
    if (!confirm(`Are you returning this vehicle today?\nSystem will calculate any late return charges (flat Rs. 300 per day past agreed end date).`)) {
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
        showToast(data.message, "success");
        loadCustomerRentals();
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}

// Cancel booking action
function cancelBooking(rentalId) {
    if (!confirm("Are you sure you want to cancel this booking reservation? A full refund will be processed to your account mode.")) {
        return;
    }

    fetch('/api/rentals/cancel', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ rentalId: rentalId })
    })
    .then(res => {
        if (!res.ok) return res.json().then(d => { throw new Error(d.message); });
        return res.json();
    })
    .then(data => {
        showToast(data.message, "success");
        loadCustomerRentals();
    })
    .catch(err => {
        showToast(err.message, "error");
    });
}

// Receipt Modal View
function openReceiptModal(rentalId, vehicleName) {
    fetch(`/api/rentals/customer`)
        .then(res => res.json())
        .then(rentals => {
            const r = rentals.find(item => item.rentalId === rentalId);
            if (!r) {
                showToast("Receipt details not found.", "error");
                return;
            }

            // Render receipt HTML
            const actualReturn = r.actualReturnDate ? r.actualReturnDate : 'Not returned yet';
            const statusColor = r.status === 'Completed' ? 'var(--accent-green)' : (r.status === 'Cancelled' ? 'var(--accent-red)' : 'var(--accent-blue)');
            
            // Format days
            const d1 = new Date(r.startDate);
            const d2 = new Date(r.endDate);
            const daysDiff = Math.max(1, Math.ceil(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)));

            let html = `
                <div class="receipt-title">VISION VEHICLE RENTAL INVOICE</div>
                <div class="receipt-row"><span>Receipt ID:</span><strong>#TXN-${r.rentalId}-${Math.floor(Math.random() * 9000 + 1000)}</strong></div>
                <div class="receipt-row"><span>Customer:</span><span>${loggedInUser.customer.name}</span></div>
                <div class="receipt-row"><span>Fleet Model:</span><strong>${vehicleName}</strong></div>
                <div class="receipt-row"><span>Start Date:</span><span>${r.startDate}</span></div>
                <div class="receipt-row"><span>End Date:</span><span>${r.endDate}</span></div>
                <div class="receipt-row"><span>Returned Date:</span><span>${actualReturn}</span></div>
                <div class="receipt-row"><span>Duration:</span><span>${daysDiff} Days</span></div>
                <div class="receipt-row"><span>Status:</span><span style="color: ${statusColor}; font-weight:700;">${r.status.toUpperCase()}</span></div>
                <hr style="border: 0; border-top: 1px dashed rgba(255,255,255,0.15); margin: 0.75rem 0;">
                <div class="receipt-row"><span>Base Rent Cost:</span><span>Rs. ${r.baseAmount.toFixed(2)}</span></div>
                <div class="receipt-row"><span>Promo Discount:</span><span style="color: var(--accent-red);">- Rs. ${r.discountAmount.toFixed(2)}</span></div>
                <div class="receipt-row"><span>Late Fee Penalty:</span><span style="color: var(--accent-orange);">+ Rs. ${r.lateFee.toFixed(2)}</span></div>
                <hr style="border: 0; border-top: 1px dashed rgba(255,255,255,0.15); margin: 0.75rem 0;">
                <div class="receipt-row receipt-total"><span>TOTAL PAID AMOUNT:</span><span>Rs. ${r.totalAmount.toFixed(2)}</span></div>
            `;
            
            document.getElementById('receiptBoxContent').innerHTML = html;
            document.getElementById('receiptModal').classList.add('active');
        })
        .catch(err => {
            console.error("Receipt loading failed:", err);
            showToast("Failed to fetch rental transaction details.", "error");
        });
}

function closeReceiptModal() {
    document.getElementById('receiptModal').classList.remove('active');
}
