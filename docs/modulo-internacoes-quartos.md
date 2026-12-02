# Módulo: Internações e Quartos

Documentação do módulo de **Internações e Quartos** (Sprint 2 – Programação Modular).  
Stack real do projeto: Java 17, Spring Boot 3.3.5, Spring Data MongoDB, Maven, JUnit 5/Mockito, front-end HTML/CSS/JS estático.

## Regras de negócio implementadas

- Não é permitido internar um paciente em um quarto sem vagas disponíveis (`QuartoSemVagasException`, HTTP 409).
- A quantidade de pacientes internados em um quarto não pode ultrapassar a capacidade máxima (validação no domínio `Quarto.ocupar()`).
- A alta de um paciente atualiza a disponibilidade do quarto, liberando a vaga.
- O sistema mantém histórico de internações: data de entrada, data de saída e quarto utilizado. Internações não são apagadas.
- Um paciente não pode ter internações simultâneas: apenas uma internação ativa por vez (`InternacaoAtivaException`, HTTP 409).
- Consulta de quartos disponíveis para internação (`GET /quartos/disponiveis`), com filtro por `Predicate<Quarto>` + Streams.

## Endpoints

Base URL: `http://localhost:8080`

### Quartos

| Método | Endpoint | Descrição | Status |
|---|---|---:|---|
| POST | `/quartos` | Cadastra quarto | 201 |
| GET | `/quartos` | Lista quartos (`?tipo=&disponiveis=true` opcionais) | 200 |
| GET | `/quartos/disponiveis` | Lista quartos com vaga | 200 |
| GET | `/quartos/{id}` | Busca quarto por ID | 200 |
| PUT | `/quartos/{id}` | Atualiza quarto | 200 |
| DELETE | `/quartos/{id}` | Remove quarto sem ocupação | 204 |

#### Exemplo – criar quarto

Request:
```http
POST /quartos
Content-Type: application/json

{
  "numId": "101",
  "andar": 1,
  "capacidadeMax": 2,
  "tipo": "ENFERMARIA"
}
```

Response `201`:
```json
{
  "id": "665f...",
  "numId": "101",
  "andar": 1,
  "capacidadeMax": 2,
  "ocupacaoAtual": 0,
  "vagasDisponiveis": 2,
  "tipo": "ENFERMARIA",
  "situacao": "DISPONIVEL"
}
```

### Internações

| Método | Endpoint | Descrição | Status |
|---|---|---:|---|
| POST | `/internacoes` | Interna paciente em quarto | 201 |
| PUT | `/internacoes/{id}/alta` | Dá alta na internação | 200 |
| GET | `/internacoes` | Lista internações (`?pacienteId=` opcional) | 200 |
| GET | `/internacoes/{id}` | Busca internação | 200 |
| GET | `/internacoes/paciente/{pacienteId}` | Histórico por paciente | 200 |
| GET | `/internacoes/quarto/{quartoId}` | Histórico por quarto | 200 |

#### Exemplo – internar

Request:
```http
POST /internacoes
Content-Type: application/json

{
  "pacienteId": "<id-paciente>",
  "quartoId": "<id-quarto>"
}
```

Response `201`:
```json
{
  "id": "6660...",
  "pacienteId": "<id-paciente>",
  "profissionalId": null,
  "quartoId": "<id-quarto>",
  "numeroQuarto": "101",
  "dataEntrada": "2026-12-02",
  "dataPrevistaAlta": null,
  "dataSaida": null,
  "observacoes": null,
  "ativa": true
}
```

#### Exemplo – dar alta

Request:
```http
PUT /internacoes/{id}/alta
```

Response `200`: internação com `dataSaida` preenchida e `ativa: false`.

#### Exemplo – histórico por paciente

Request:
```http
GET /internacoes/paciente/{pacienteId}
```

Response `200`:
```json
[
  {
    "internacaoId": "6660...",
    "pacienteId": "<id-paciente>",
    "quartoId": "<id-quarto>",
    "numeroQuarto": "101",
    "dataEntrada": "2026-12-02",
    "dataSaida": "2026-12-05"
  }
]
```

## Erros do módulo

O `GlobalExceptionHandler` padroniza erros com `timestamp`, `status`, `erro` e `mensagem`.

Exemplo – quarto sem vagas (`409`):
```json
{
  "timestamp": "2026-12-02T00:00:00",
  "status": 409,
  "erro": "QUARTO_SEM_VAGAS",
  "mensagem": "O quarto 101 não possui vagas disponíveis para internação."
}
```

Exemplo – internação simultânea (`409`):
```json
{
  "status": 409,
  "erro": "INTERNACAO_ATIVA",
  "mensagem": "O paciente <id> já possui uma internação ativa."
}
```

## Como rodar os testes do módulo

Compilar:
```powershell
.\mvnw.cmd -q -DskipTests compile
```

Testes do módulo (entidade, service, exceção e controller):
```powershell
.\mvnw.cmd -q "-Dtest=QuartoTest,QuartoServiceTest,InternacaoServiceTest,QuartoSemVagasExceptionTest,InternacaoControllerTest" "-DargLine=-Dnet.bytebuddy.experimental=true" test
```

> Observação: o `argLine` com `net.bytebuddy.experimental=true` foi necessário apenas em ambiente com Java 25 por limitação do Byte Buddy/Mockito inline; no Java 17 padrão do projeto, normalmente não é necessário.

## Decisões de design

- **MongoDB em vez de JPA/SQL**: o projeto usa Spring Data MongoDB. O “mapeamento” é feito com `@Document`, e não há migração SQL; a consistência é tratada no domínio/service.
- **Ocupação persistida no Quarto**: `ocupacaoAtual` é campo persistido no documento. Em MongoDB, isso permite validar/atualizar vaga com lock otimista `@Version`, evitando contagem custosa e condição de corrida na última vaga.
- **Concorrência**: `Quarto` usa `@Version`; conflitos de atualização otimista são tratados como conflito de vaga. Em MongoDB standalone não há transação multi-documento garantida; o service usa compensação (desfaz ocupação se o save da internação falhar; desfaz alta se liberar quarto falhar).
- **Compatibilidade com outros módulos**: `Internacao` mantém campos já existentes (`profissionalId`, `dataPrevistaAlta`, `observacoes`, `dataEfetivaAlta`) e adiciona `isAtiva()`/`dataSaida` como alias de domínio. Controllers aceitam DTOs e mantêm rotas antigas quando possível.
- **Filtro de quartos disponíveis**: implementado com `Predicate<Quarto> comVaga = Quarto::temVagaDisponivel` e Streams, com `listarFiltrados(Predicate<Quarto>)` como ponto de extensão para filtro genérico da pessoa 3.
- **Erros padronizados**: handler inclui `erro` e `mensagem` (e mantém `timestamp/status`) para compatibilidade.
