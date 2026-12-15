export const environment = {
  production: false,
  /**
   * URL base del backend. En desarrollo es relativa: `npm start` redirige /api
   * al backend con proxy.conf.js. En produccion, sirve el frontend y el backend
   * bajo el mismo dominio (o cambia este valor por la URL completa del backend).
   */
  apiUrl: 'http://localhost:8080/api',
};
