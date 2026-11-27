// Singurul loc cu adresa serverului. Nu importa nimic din proiect, ca api.js si ws.js
// sa nu depinda unul de altul la incarcare.
export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8083/api'

// http://localhost:8083/api -> ws://localhost:8083/ws
export const WS_URL = API_URL.replace(/^http/, 'ws').replace(/\/api$/, '/ws')
