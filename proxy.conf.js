// Redirige /api al backend durante `npm start`.
// Cambia el destino con la variable API_TARGET, por ejemplo:
//   API_TARGET=http://localhost:8090 npm start
module.exports = {
  '/api': {
    target: process.env.API_TARGET || 'http://localhost:8080',
    secure: false,
    changeOrigin: true,
  },
};
