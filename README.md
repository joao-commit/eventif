# EventIF

Sistema de Gestão de Eventos Acadêmicos — IFCE (Tópicos em Java para a Web).

## Stack

- Java 21
- Spring Boot 3.5.16 (Spring MVC, Thymeleaf, Spring Data JPA/Hibernate, Spring Security 6)
- PostgreSQL
- Maven (wrapper incluso)
- Docker (PostgreSQL local)

## Como executar

1. Suba o banco de dados (porta **5433**, para não conflitar com um PostgreSQL já instalado):

   ```bash
   docker compose up -d
   ```

2. Execute a aplicação:

   ```bash
   ./mvnw spring-boot:run
   ```

3. Acesse <http://localhost:8080>.

> O Spring Security protege todas as rotas por padrão. A senha do usuário `user`
> é gerada no log de inicialização até que exista uma configuração de segurança própria.

## Banco de dados

O `docker-compose.yml` cria o banco `eventif` (usuário/senha `eventif`) e também o
banco `eventif_test`, usado pelos testes automatizados.

As credenciais de desenvolvimento podem ser sobrescritas por variáveis de ambiente
(`POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`) e a aplicação aceita
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `DB_TEST_URL`.

## Testes

```bash
docker compose up -d   # necessario: os testes usam o banco eventif_test
./mvnw test
```

## Estrutura

```
src/main/java/br/edu/ifce/eventif/     codigo da aplicacao
src/main/resources/templates/        paginas Thymeleaf
src/main/resources/static/           CSS, JS e imagens
docker/init/                         scripts de inicializacao do PostgreSQL
```

As regras permanentes do projeto estão em [AGENTS.md](AGENTS.md).
