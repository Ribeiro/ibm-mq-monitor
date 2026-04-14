# ibm-mq-monitor

Monitor de conexão dinâmico para IBM MQ com failover automático usando Spring Boot 3 + Java 21.

## Pré-requisitos
- Java 21+
- Maven 3.8+
- Docker (apenas para testes de integração)

## ⚠️ Primeiro uso — limpeza obrigatória

Após clonar ou substituir os arquivos do projeto, **sempre execute**:

```bash
mvn clean install -DskipTests
```

Isso garante que o Maven baixe todas as dependências e gere os class files, evitando
erros de "cannot be resolved" no IDE (VSCode / IntelliJ / Eclipse).

Após isso, faça **Reload Maven Project** na IDE.

## Executar testes unitários (sem Docker)

```bash
mvn test
```

## Executar testes de integração (requer Docker)

```bash
mvn verify
```

## Dependências IBM MQ no Maven Central

| Artefato | Versão |
|---|---|
| `com.ibm.mq:mq-jms-spring-boot-starter` | `3.3.5` |
| `com.ibm.mq:com.ibm.mq.jakarta.client` | `9.3.5.1` |
