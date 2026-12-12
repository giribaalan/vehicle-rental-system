// Common App Utilities and Authentication Helper

// Toast notification helper
function showToast(message, type = 'info') {
    let container = document.getElementById('toastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toastContainer';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }
    
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    
    let icon = 'fa-info-circle';
    if (type === 'success') icon = 'fa-circle-check';
    if (type === 'error') icon = 'fa-triangle-exclamation';
    
    toast.innerHTML = `
        <i class="fa-solid ${icon}"></i>
        <div>${message}</div>
    `;
    
    container.appendChild(toast);
    
    setTimeout(() => {
        toast.style.opacity = '0';
        setTimeout(() => toast.remove(), 400);
    }, 4000);
}

// Global Auth Check
function checkAuth(allowedRole = null) {
    return fetch('/api/auth/current')
        .then(res => {
            if (!res.ok) {
                window.location.href = '/index.html';
                return null;
            }
            return res.json();
        })
        .then(user => {
            if (user && allowedRole && user.role !== allowedRole) {
                showToast("Access Denied. Redirecting...", "error");
                setTimeout(() => {
                    window.location.href = user.role === 'Admin' ? '/admin.html' : '/customer.html';
                }, 1500);
                return null;
            }
            return user;
        })
        .catch(err => {
            console.error("Auth check failed:", err);
            window.location.href = '/index.html';
            return null;
        });
}

// Log out user
function logout() {
    fetch('/api/auth/logout', { method: 'POST' })
        .then(() => {
            showToast("Logged out successfully", "success");
            setTimeout(() => {
                window.location.href = '/index.html';
            }, 800);
        })
        .catch(err => console.error("Logout failed:", err));
}
