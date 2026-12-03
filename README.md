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
Variáveis disponíveis: `DB_NAME`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`EVENTIF_ADMIN_EMAIL`, `EVENTIF_ADMIN_PASSWORD`, `EVENTIF_ORGANIZADOR_EMAIL`,
`EVENTIF_ORGANIZADOR_PASSWORD`, `EVENTIF_PARTICIPANTE_EMAIL` e
`EVENTIF_PARTICIPANTE_PASSWORD`.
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

> O login fica em <http://localhost:8080/login>. As rotas públicas são `/`,
> `/eventos/**`, `/cadastro` e `/login`; as demais exigem autenticação.

## Área administrativa

As rotas `/admin` e `/admin/**` exigem `ROLE_ADMIN`:

| Rota | Funcionalidade |
| --- | --- |
| `/admin` | painel com atalhos e totais |
| `/admin/categorias` | listar, criar, editar e excluir categorias |
| `/admin/usuarios` | listar usuários e conceder/retirar `ORGANIZADOR` |

Categorias com eventos vinculados não podem ser excluídas. Na tela de usuários, os
dados de autenticação (nome, e-mail, senha e situação) são apenas exibidos; o perfil
`ADMIN` não é removível e o `PARTICIPANTE` é mantido como perfil padrão.

## Área do organizador

As rotas `/organizador/eventos` e `/organizador/eventos/**` exigem `ROLE_ORGANIZADOR`:

| Rota | Funcionalidade |
| --- | --- |
| `/organizador/eventos` | listar os eventos do organizador autenticado |
| `/organizador/eventos/novo` | formulário de criação |
| `/organizador/eventos/{id}` | detalhes do evento |
| `/organizador/eventos/{id}/editar` | formulário de edição |
| `/organizador/eventos/{id}/publicar` | publicar um rascunho |
| `/organizador/eventos/{id}/encerrar` | encerrar um evento publicado |
| `/organizador/eventos/{id}/excluir` | excluir um evento em rascunho |

O organizador é sempre obtido do usuário autenticado, nunca do formulário. Todo evento
nasce como `RASCUNHO` e só pode ser excluído nesse estado e sem atividades cadastradas.
As transições permitidas são `RASCUNHO -> PUBLICADO -> ENCERRADO`; eventos encerrados
não podem ser editados. Um organizador só acessa os próprios eventos: tentativas de
abrir ou alterar o evento de outro proprietário recebem HTTP 403.

## Área do participante

As rotas `/minhas-inscricoes` e `/minhas-inscricoes/**` exigem `ROLE_PARTICIPANTE`:

| Rota | Funcionalidade |
| --- | --- |
| `GET /minhas-inscricoes` | listar as próprias inscrições com evento, atividade, data, horário e presença |
| `GET /minhas-inscricoes/certificados/{eventoId}` | emitir o certificado imprimível do próprio participante |
| `POST /minhas-inscricoes/atividades/{atividadeId}` | inscrever-se em uma atividade |
| `POST /minhas-inscricoes/{inscricaoId}/cancelar` | cancelar uma inscrição própria antes do início da atividade |

O participante é sempre obtido da sessão autenticada; campos `usuarioId` enviados
pelo formulário são ignorados. A inscrição exige evento publicado, impede duplicidade
e respeita o total de vagas do evento. O cancelamento só é permitido antes do início
da atividade e nunca sobre inscrição de outra pessoa (HTTP 403). A página de detalhes
do evento exibe o botão de inscrição apenas para participantes autenticados.

O certificado (RF14) só é liberado para evento `ENCERRADO` em que o participante tenha
presença em pelo menos uma atividade. A página é montada a partir das inscrições,
atividades, evento e usuário, sem entidade JPA de certificado. A carga horária é a soma
das durações das atividades frequentadas (diferença entre início e fim de cada uma).
A tela é própria para impressão, com botão "Imprimir certificado" e regras `@media print`
que ocultam menus, botões e ações.

## Acesso de demonstração

Na primeira execução, `DataInitializer` cria os perfis `ADMIN`, `ORGANIZADOR` e
`PARTICIPANTE`, três usuários, duas categorias e dois eventos com atividades. A
rotina verifica cada registro antes de inserir, portanto reiniciar a aplicação
não duplica os dados.

| Perfil | Email padrão | Senha padrão |
| --- | --- | --- |
| ADMIN | `admin@eventif.local` | `admin1234` |
| ORGANIZADOR | `organizador@eventif.local` | `organizador1234` |
| PARTICIPANTE | `participante@eventif.local` | `participante1234` |

As credenciais são apenas valores de desenvolvimento e podem ser trocadas pelas
variáveis `EVENTIF_*_EMAIL` e `EVENTIF_*_PASSWORD` descritas acima. Nenhum segredo
real é versionado.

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
| `perfis` | perfis de acesso dos usuários autenticados (`ADMIN`, `ORGANIZADOR` e `PARTICIPANTE`); visitante é o acesso anônimo |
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
