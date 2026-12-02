# EventIF

Sistema de Gestão de Eventos Acadêmicos — IFCE (Tópicos em Java para a Web).

## Stack

- Java 21
- Spring Boot 3.5.16 (Spring MVC, Thymeleaf, Spring Data JPA/Hibernate, Spring Security 6)
- PostgreSQL na aplicação e H2 nos testes
- Maven (wrapper incluso)
- Docker (PostgreSQL local)

## Configuração

Copie o exemplo e ajuste os valores se necessário:

```bash
cp .env.example .env
```

O `.env` não é versionado e é lido pelo Spring Boot **e** pelo `docker compose`.
Variáveis disponíveis: `DB_NAME`, `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.
Sem o `.env`, a aplicação usa os valores padrão de desenvolvimento declarados em
`src/main/resources/application.properties`.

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

O `docker-compose.yml` cria o banco `eventif` com usuário/senha `eventif` (valores de
desenvolvimento, sobrescritos pelas variáveis do `.env`). Não há credenciais reais no
repositório.

## Testes

```bash
./mvnw test
```

Os testes usam H2 em memória (`src/test/resources/application.properties`), então não
dependem do PostgreSQL nem do Docker.

## Modelo de dados

| Tabela | Conteúdo |
| --- | --- |
| `usuarios` | contas do sistema (email único, senha com hash) |
| `perfis` | perfis de acesso (visitante, participante, organizador, administrador) |
| `usuarios_perfis` | associação N:N entre usuários e perfis |
| `categorias` | categorias dos eventos |
| `eventos` | eventos acadêmicos, com categoria e organizador |
| `atividades` | palestras, minicursos e oficinas de um evento |
| `inscricoes` | inscrição de um usuário em uma atividade (única por par) |

As entidades ficam em `br.edu.ifce.eventif.model` e os enums em `br.edu.ifce.eventif.enums`.

## Estrutura

```
src/main/java/br/edu/ifce/eventif/     codigo da aplicacao
src/main/resources/templates/          paginas Thymeleaf
src/main/resources/static/             CSS, JS e imagens
```

As regras permanentes do projeto estão em [AGENTS.md](AGENTS.md).
