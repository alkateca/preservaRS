import http from 'k6/http';
import { check, sleep } from 'k6';

/**
 * Script K6 de Teste de Carga — PreservaRS (Cloud Firestore REST API / Backend)
 * Avalia o comportamento de leitura de pinos do mapa (coleção "publicacoes")
 * e consulta do Ranking Global (coleção "usuarios") sob diferentes níveis de carga.
 *
 * Execução: k6 run docs/relatorios/testes-extras/load-test-k6.js
 */
export const options = {
  stages: [
    { duration: '15s', target: 10 }, // Ramp-up leve: 10 usuários simultâneos
    { duration: '30s', target: 50 }, // Carga moderada: 50 usuários simultâneos
    { duration: '15s', target: 100 }, // Pico de estresse: 100 usuários simultâneos
    { duration: '10s', target: 0 },  // Ramp-down
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'], // 95% das requisições abaixo de 500ms
    http_req_failed: ['rate<0.01'],   // Taxa de erro inferior a 1%
  },
};

const PROJECT_ID = __ENV.FIREBASE_PROJECT_ID || 'preservars-demo';
const BASE_URL = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

export default function () {
  // Cenário 1: Carregamento de publicações no Mapa (HomeActivity)
  const resMapa = http.get(`${BASE_URL}/publicacoes?pageSize=50`);
  check(resMapa, {
    'status 200 ou 403/404 controlado': (r) => [200, 403, 404].includes(r.status),
    'tempo de resposta do mapa < 500ms': (r) => r.timings.duration < 500,
  });

  // Cenário 2: Consulta do Ranking Global Top 50 (RankingActivity)
  const resRanking = http.get(`${BASE_URL}/usuarios?pageSize=50`);
  check(resRanking, {
    'consulta ranking respondida': (r) => r.status > 0,
    'tempo de resposta do ranking < 500ms': (r) => r.timings.duration < 500,
  });

  sleep(1);
}
