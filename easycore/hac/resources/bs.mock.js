// Initialize hac global object if not already present
if (typeof hac === 'undefined') {
  var hac = {};
}
if (typeof hac.global === 'undefined') {
  hac.global = {};
}

// global settings
hac.global.timeToFade = hac.global.timeToFade || 1000; // ms

hac.global.err = hac.global.err || ((errorThrown) => {
  console.error(errorThrown);
});

/**
 * Displays global notice message using UI5 Toast
 * Only override if not already defined or if it's just a console.log implementation
 */
if (!hac.global.notify || hac.global.notify.toString().includes('console.log')) {
  hac.global.notify = (msg) => {
    console.log(msg);

    // Show UI5 Toast notification
    if (typeof ui5 !== 'undefined' && ui5.webcomponents && ui5.webcomponents.base) {
      // Use UI5 Toast if available
      const Toast = customElements.get('ui5-toast');
      if (Toast) {
        let toast = document.getElementById('hac-notification-toast');
        if (!toast) {
          toast = document.createElement('ui5-toast');
          toast.id = 'hac-notification-toast';
          toast.placement = 'TopCenter';
          document.body.appendChild(toast);
        }
        toast.textContent = msg;
        toast.show();
      } else {
        showFallbackNotification(msg, 'success');
      }
    } else {
      showFallbackNotification(msg, 'success');
    }
  };
}

/**
 * Displays global error message using UI5 Toast
 * Only override if not already defined or if it's just a console.error implementation
 */
if (!hac.global.error || hac.global.error.toString().includes('console.error')) {
  hac.global.error = (msg) => {
    console.error(msg);

    // Show UI5 Toast notification
    if (typeof ui5 !== 'undefined' && ui5.webcomponents && ui5.webcomponents.base) {
      const Toast = customElements.get('ui5-toast');
      if (Toast) {
        let toast = document.getElementById('hac-error-toast');
        if (!toast) {
          toast = document.createElement('ui5-toast');
          toast.id = 'hac-error-toast';
          toast.placement = 'TopCenter';
          document.body.appendChild(toast);
        }
        toast.textContent = msg;
        toast.show();
      } else {
        showFallbackNotification(msg, 'error');
      }
    } else {
      showFallbackNotification(msg, 'error');
    }
  };
}

/**
 * Fallback notification using native browser alert-style notification
 */
function showFallbackNotification(msg, type) {
  const notification = document.createElement('div');
  notification.textContent = msg;
  notification.style.cssText = `
    position: fixed;
    top: 20px;
    right: 20px;
    padding: 16px 24px;
    background: ${type === 'error' ? '#fef4f5' : '#f1fdf6'};
    border-left: 4px solid ${type === 'error' ? '#e02323' : '#30914c'};
    color: ${type === 'error' ? '#8b0000' : '#0b5c2b'};
    border-radius: 4px;
    box-shadow: 0 2px 8px rgba(0,0,0,0.15);
    z-index: 10000;
    max-width: 400px;
    font-family: "72", "72full", Arial, Helvetica, sans-serif;
    font-size: 14px;
    animation: slideIn 0.3s ease-out;
  `;

  document.body.appendChild(notification);

  setTimeout(() => {
    notification.style.animation = 'slideOut 0.3s ease-out';
    setTimeout(() => notification.remove(), 300);
  }, 5000);
}

// Add CSS animations
if (!document.getElementById('hac-notification-styles')) {
  const style = document.createElement('style');
  style.id = 'hac-notification-styles';
  style.textContent = `
    @keyframes slideIn {
      from { transform: translateX(100%); opacity: 0; }
      to { transform: translateX(0); opacity: 1; }
    }
    @keyframes slideOut {
      from { transform: translateX(0); opacity: 1; }
      to { transform: translateX(100%); opacity: 0; }
    }
  `;
  document.head.appendChild(style);
}
