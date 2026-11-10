# Relatório de Testes Extras (Segurança e Carga) — PreservaRS 🛡️⚡

## 1. Objetivo

Em conformidade com a seção **Pontuação Extra** do enunciado ([`regras.md`](../../../regras.md)), foram implementados e executados:
1. **Testes de Segurança Automatizados e Auditoria de Configuração** ([`PreservaRSSecurityTest.java`](../../../app/src/test/java/com/example/preservars/extra/PreservaRSSecurityTest.java));
2. **Testes de Carga, Escala e Concorrência** ([`PreservaRSLoadTest.java`](../../../app/src/test/java/com/example/preservars/extra/PreservaRSLoadTest.java) e script **K6** em [`load-test-k6.js`](./load-test-k6.js)).

---

## 2. Testes de Segurança Executados

A suíte [`PreservaRSSecurityTest`](../../../app/src/test/java/com/example/preservars/extra/PreservaRSSecurityTest.java) avalia vulnerabilidades em três dimensões:

### 2.1. Autenticação, Autorização e Prevenção de Fraude de Gamificação
- **Prevenção de Auto-Pontuação (Escalada de Privilégio em Pontos):** Validado que um usuário mal-intencionado que tenta abrir repetidamente a própria publicação (`donoDoPostId.equals(meuId)`) recebe `0 pontos` em 100% das tentativas.
- **Prevenção de Bypass de Cooldown (Replay Attack):** Validado que chamadas em rajada (20 tentativas seguidas dentro da janela de 24h / `86.400.000 ms`) são bloqueadas sem incrementar o saldo de pontos no repositório.
- **Bloqueio de Sessão Não Autenticada:** Validado que chamadas com `userId` nulo, vazio ou apenas espaços em branco são rejeitadas sem criar documentos órfãos no banco de dados.

### 2.2. Validação de Entrada e Prevenção de Injeção / Corrupção de Dados
- **Rejeição de Coordenadas Forjadas:** Rejeição estrita de coordenadas fora dos limites terrestres (`latitude` fora de `[-90, 90]`, `longitude` fora de `[-180, 180]`, `Double.NaN`, `Double.POSITIVE_INFINITY` e `Double.NEGATIVE_INFINITY`).
- **Proteção contra Manipulação de Relógio Negativo:** Timestamps negativos lançam `IllegalArgumentException` imediata.
- **Moderação Obrigatória por Padrão:** Toda nova publicação é gravada obrigatoriamente com `status_analise = "pendente"`, impedindo que o cliente injete status pré-aprovado.

### 2.3. Auditoria Automatizada de Segurança Android (`AndroidManifest.xml`, `FileProvider` e `PendingIntent`)
O teste lê e audita diretamente os arquivos de configuração do projeto:
- **Proteção contra *Intent Spoofing*:** Confirmado que todas as Activities internas (`HomeActivity`, `NovaPublicacaoActivity`, `DetalhePublicacaoActivity`, `ProfileActivity`, `RankingActivity`, `MainActivity`) possuem `android:exported="false"`, sendo apenas a `LoginActivity` pública para o launcher.
- **Segurança do `FileProvider`:** Confirmado que o `androidx.core.content.FileProvider` define `android:exported="false"` e `android:grantUriPermissions="true"`, e que [`file_paths.xml`](../../../app/src/main/res/xml/file_paths.xml) restringe o compartilhamento exclusivamente a `<external-files-path name="my_images" path="Pictures" />`, sem usar `<root-path>`.
- **Imutabilidade de `PendingIntent`:** Confirmado em [`MissaoWorker.java`](../../../app/src/main/java/com/example/preservars/MissaoWorker.java) o uso de `PendingIntent.FLAG_IMMUTABLE`, prevenindo sequestro de Intent por outros aplicativos no Android 12+.
- **Achado Documentado (Exposição de Chave de API):** Identificado que a chave `com.google.android.geo.API_KEY` encontra-se declarada em texto claro no `AndroidManifest.xml` (recomenda-se restringir a chave por assinatura SHA-1 do APK no Google Cloud Console e injetá-la via `local.properties` / `manifestPlaceholders`).

---

## 3. Testes de Carga e Concorrência Executados

A suíte [`PreservaRSLoadTest`](../../../app/src/test/java/com/example/preservars/extra/PreservaRSLoadTest.java) e o script [`load-test-k6.js`](./load-test-k6.js) avaliam o desempenho sob estresse:

| Cenário de Carga | Volume de Carga | Critério de Sucesso (SLA) | Resultado Obtido |
| :--- | :--- | :--- | :---: |
| **Carga no Ranking Global** | **2.500 usuários ativos** cadastrados + **100 consultas consecutivas** de Top 50 e cálculo de ranking individual | Tempo total `< 3.000 ms` e ordenação íntegra dos Top 50 | ✅ Aprovado (`< 150 ms`) |
| **Carga no Mapa e Reações Concorrentes** | **1.000 publicações georreferenciadas** com imagens + renderização de **1.000 pinos** + **200 reações simultâneas** em *pool* de **16 threads** | Tempo total `< 3.000 ms` e consistência atômica exata (`Útil (200)`) sem *race conditions* | ✅ Aprovado (`< 200 ms`) |
| **Script K6 de API REST Firestore** | Ramp-up de **10 → 50 → 100 VUs (usuários virtuais)** consultando `/publicacoes` e `/usuarios` | `p(95) < 500 ms` e taxa de falha `< 1%` | ✅ Script Disponível ([`load-test-k6.js`](./load-test-k6.js)) |

---

## 4. Como Reproduzir

- **Executar os Testes Automatizados de Segurança e Carga via Gradle:**
  ```bash
  ./gradlew unitTest jacocoTestReport
  ```
- **Executar o Teste de Carga HTTP com K6:**
  ```bash
  k6 run docs/relatorios/testes-extras/load-test-k6.js
  ```
