// Redirige /api al backend durante `npm start`.
// El destino sale de API_TARGET: primero de la variable de entorno y, si no
// esta definida, del .env de la raiz del monorepo.
const fs = require('fs');
const path = require('path');

function readEnvFile(file) {
  if (!fs.existsSync(file)) return {};
  const vars = {};
  for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const match = line.match(/^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$/);
    if (match) vars[match[1]] = match[2].replace(/^(['"])(.*)\1$/, '$2');
  }
  return vars;
}

const fileEnv = readEnvFile(path.resolve(__dirname, '../.env'));
const target = process.env.API_TARGET || fileEnv.API_TARGET || 'http://localhost:8080';

module.exports = {
  '/api': {
    target,
    secure: false,
    changeOrigin: true,
  },
};
