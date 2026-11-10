# Relatório de Análise Estática — PreservaRS 🔍

## 1. Ferramenta e Integração ao Build

A análise estática foi configurada utilizando o **PMD 6.55.0** integrado diretamente ao ciclo de build do **Gradle** no módulo `:app` ([`app/build.gradle`](../../../app/build.gradle)), além do **Android Lint** nativo.

- **Arquivo de Regras (Ruleset):** [`app/config/pmd/pmd-ruleset.xml`](../../../app/config/pmd/pmd-ruleset.xml)
- **Categorias Analisadas:**
  - `bestpractices.xml` (Boas práticas da linguagem Java)
  - `errorprone.xml` (Construções propensas a falhas e vazamento de recursos)
  - `design.xml` (Complexidade cognitiva, acoplamento e estrutura de classes)
  - `performance.xml` (Otimização de memória e instanciação em laços)
  - `security.xml` (Vulnerabilidades estáticas de segurança)
  - `multithreading.xml` (Concorrência segura)

### Como Reproduzir a Execução
Na raiz do repositório, execute:
```bash
./gradlew pmd
```
> No Windows (PowerShell/CMD): `.\gradlew.bat pmd`

Os relatórios são gerados automaticamente em:
- `app/build/reports/pmd/pmd.html` (cópia versionada em [`docs/relatorios/analise-estatica/pmd.html`](./pmd.html))
- `app/build/reports/pmd/pmd.xml` (cópia versionada em [`docs/relatorios/analise-estatica/pmd.xml`](./pmd.xml))

---

## 2. Resumo dos Resultados Encontrados

O PMD inspecionou as 7 classes principais do domínio/aplicação (`DetalhePublicacaoActivity`, `HomeActivity`, `LoginActivity`, `MainActivity`, `MissaoWorker`, `NovaPublicacaoActivity`, `ProfileActivity` e `RankingActivity`) e identificou **42 apontamentos estáticos**, classificados abaixo por severidade e categoria:

### 2.1. Principais Apontamentos por Categoria

| Categoria | Regra PMD | Ocorrências | Arquivos Afetados | Descrição e Impacto |
| :--- | :--- | :---: | :--- | :--- |
| **Error Prone (Recursos)** | `CloseResource` | 2 | `NovaPublicacaoActivity.java` (linhas 138, 170) | Objetos `InputStream` abertos via `getContentResolver().openInputStream(...)` sem bloco `try-with-resources`, podendo causar vazamento de descritores de arquivo em caso de exceção. |
| **Error Prone (Internacionalização)** | `SimpleDateFormatNeedsLocale` | 1 | `NovaPublicacaoActivity.java` (linha 279) | Instanciação de `new SimpleDateFormat("yyyyMMdd_HHmmss")` sem especificar `Locale`, podendo gerar comportamento inesperado em diferentes regiões. |
| **Error Prone (Literais Mágicos)** | `AvoidLiteralsInIfCondition` / `AvoidDuplicateLiterals` | 7 | `HomeActivity.java`, `DetalhePublicacaoActivity.java`, `ProfileActivity.java`, `NovaPublicacaoActivity.java` | Uso direto do literal mágico `86400000` (24 horas em milissegundos) e chaves de banco repetidas (`"latitude"`, `"longitude"`, `"ultimoLogin"`) em vez de constantes (`static final`). |
| **Best Practices (Código Morto)** | `UnusedPrivateField` / `UnusedPrivateMethod` / `UnusedAssignment` | 4 | `NovaPublicacaoActivity.java` | Campos privados não utilizados (`storageRef`, `tirarFoto`) e método auxiliar `converterBitmapParaBase64(Bitmap)` substituído durante a evolução do código. |
| **Best Practices (Exceções e Logs)** | `AvoidPrintStackTrace` / `SwitchStmtsShouldHaveDefault` | 3 | `DetalhePublicacaoActivity.java`, `NovaPublicacaoActivity.java` | Uso de `e.printStackTrace()` em vez de `Log.e(...)` do Android e `switch` de orientação EXIF sem cláusula `default`. |
| **Design (Complexidade)** | `CognitiveComplexity` / `NPathComplexity` | 3 | `ProfileActivity.java`, `DetalhePublicacaoActivity.java` | Métodos `carregarDadosDoUsuario()` e `carregarDetalhesDaPlanta()` acumulam responsabilidades de busca no banco, regra de negócio de gamificação e atualização de UI. |
| **Performance** | `AvoidInstantiatingObjectsInLoops` | 3 | `HomeActivity.java`, `RankingActivity.java` | Instanciação de objetos de modelo/marcadores dentro do laço de leitura de documentos do Firestore. |
| **Code Style / Design** | `OneDeclarationPerLine`, `SingularField`, `ImmutableField`, `CollapsibleIfStatements` | 19 | Diversas Activities | Declarações múltiplas de componentes de UI na mesma linha e campos que podem ser locais ou `final`. |

---

## 3. Conclusão e Ações Decorrentes

A análise estática evidenciou pontos importantes para a etapa seguinte de **Testes Unitários e de Componente**:
1. A presença de alta complexidade cognitiva e literais mágicos (`86400000`) motivou o isolamento das regras de negócio de gamificação, validação de publicações e redimensionamento de imagens em classes/métodos testáveis de domínio.
2. Os relatórios completos em formato HTML e XML encontram-se disponíveis neste diretório ([`pmd.html`](./pmd.html) e [`pmd.xml`](./pmd.xml)).
