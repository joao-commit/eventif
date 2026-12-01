# AGENTS.md

Instruções permanentes para qualquer agente de código (OpenCode, Claude Code, Copilot, etc.)
que trabalhe neste repositório. Leia este arquivo antes de qualquer alteração.

---

## PROJETO

**EventIF** — Sistema de Gestão de Eventos Acadêmicos.

---

## TECNOLOGIAS OBRIGATÓRIAS

- Java 21
- Spring Boot 3.x
- Spring MVC
- Thymeleaf
- Spring Data JPA
- Hibernate
- Spring Security 6
- PostgreSQL
- Maven
- Docker

Não introduza bibliotecas, frameworks ou serviços fora desta lista sem aprovação explícita.
Em caso de conflito entre este arquivo e o estado atual do repositório, **este arquivo prevalece**
e a divergência deve ser reportada ao responsável.

---

## ARQUITETURA

| Camada | Responsabilidade |
| --- | --- |
| **Controller** | Recebe requisições e controla respostas. |
| **Service** | Concentra as regras de negócio. |
| **Repository** | Acesso e consultas ao banco. |
| **Model** | Entidades JPA. |
| **DTO** | Objetos de transferência e formulários. |
| **Config** | Configurações da aplicação e segurança. |
| **Enums** | Tipos e estados do sistema. |

Os pacotes devem ser criados dentro do pacote-base da aplicação, um por camada
(`controller`, `service`, `repository`, `model`, `dto`, `config`, `enums`).
As páginas Thymeleaf ficam em `src/main/resources/templates`.

---

## REGRAS DE DESENVOLVIMENTO

1. Não utilizar React, Angular ou arquitetura SPA.
2. Utilizar Thymeleaf para renderizar as páginas.
3. Não colocar regras de negócio nos Controllers.
4. Não realizar consultas ao banco diretamente nos Controllers.
5. Utilizar injeção de dependências por construtor.
6. Não utilizar Lombok; escrever explicitamente os métodos Java.
7. Utilizar Bean Validation.
8. Utilizar BCrypt para senhas.
9. Utilizar transações quando necessário.
10. Não duplicar código ou criar abstrações desnecessárias.
11. Não armazenar senhas reais ou segredos no Git.
12. Não alterar arquivos sem relação com a etapa solicitada.
13. Manter o código simples, organizado e compreensível para estudantes.
14. Documentar decisões importantes.
15. Executar testes e verificar compilação após cada etapa.

---

## MODELO OBRIGATÓRIO

- `Usuario`
- `Perfil`
- `Categoria`
- `Evento`
- `Atividade`
- `Inscricao`

---

## REQUISITOS

O sistema deverá atender aos 14 requisitos funcionais, às 7 regras de negócio e aos
7 requisitos de segurança especificados no trabalho.

O sistema atende quatro perfis: **visitante**, **participante**, **organizador** e
**administrador**.

---

## COMANDOS

```bash
./mvnw spring-boot:run     # executar a aplicação
./mvnw test                # executar os testes
./mvnw clean package       # compilar e empacotar
docker compose up -d       # subir o PostgreSQL (quando o compose existir)
```

---

## PENDÊNCIAS DA AUDITORIA INICIAL (2026-12-01)

Registro do estado encontrado. Remover cada item conforme for resolvido:

- O repositório está vazio: `pom.xml`, `src/`, `mvnw`, `.gitignore` e `README.md` não existem.
- Não há repositório Git inicializado nem identidade Git configurada (`user.name`/`user.email`).
- O scaffold anterior usava Spring Boot **4.2.0**, mas a tecnologia obrigatória é **3.x**.
- O scaffold anterior incluía **Lombok**, proibido pela regra 6.
- O scaffold anterior usava o nome/artefato/pacote `crudJava`; o projeto é **EventIF**.
- Não há `Dockerfile` nem `docker-compose.yml`, embora Docker seja obrigatório.
- O banco `crudjava` não existe no PostgreSQL local; conexões TCP exigem senha.
