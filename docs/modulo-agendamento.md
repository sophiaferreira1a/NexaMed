# Módulo: Agendamento de Atendimentos

Documentação do módulo de **Agendamento** (Sprint 3 – Programação Modular).
Stack real do projeto: Java 17, Spring Boot 3.3.5, Spring Data MongoDB, Maven, JUnit 5/Mockito, front-end HTML/CSS/JS estático.

## Regras de negócio implementadas

- Um profissional não pode ter dois atendimentos ativos no mesmo horário (`AtendimentoIndisponivelException`, HTTP 422, código `ATENDIMENTO_INDISPONIVEL`). Cancelamentos e faltas liberam o horário.
- Um paciente não pode ter dois atendimentos ativos simultâneos, na mesma data e horário (`AtendimentoIndisponivelException`, HTTP 422).
- Um procedimento cirúrgico exige `salaCirurgica`. A sala não pode ter outro procedimento ativo no mesmo dia e horário (`AtendimentoIndisponivelException`, HTTP 422).
- Compatibilidade entre profissional e modalidade (`ProfissionalIncompativelException`, HTTP 422, código `PROFISSIONAL_INCOMPATIVEL`):
  - consulta de rotina exige clínico geral;
  - consulta especializada exige especialista da mesma área;
  - procedimento cirúrgico exige cirurgião.
- As regras de agenda valem na criação e também na alteração de data ou horário do atendimento.

## Endpoints

Base URL: `http://localhost:8080`

### Consultas

| Método | Endpoint | Descrição | Status |
|---|---|---:|---|
| POST | `/consultas` | Agenda consulta de rotina ou especializada | 201 |
| GET | `/consultas` | Lista consultas (`?pacienteId=&tipo=&situacao=`) | 200 |
| PUT | `/consultas/{id}` | Altera data, horário ou observações | 200 |

#### Exemplo – agendar consulta especializada

Request:
```http
POST /consultas
Content-Type: application/json

{
  "tipo": "ESPECIALIZADA",
  "pacienteId": "<ID_PACIENTE>",
  "profissionalId": "<ID_ESPECIALISTA>",
  "especialidade": "CARDIOLOGIA",
  "data": "2026-11-20",
  "horario": "14:00"
}
```

Response `422` quando o profissional não é cardiologista:
```json
{
  "timestamp": "2026-11-20T10:00:00",
  "status": 422,
  "erro": "PROFISSIONAL_INCOMPATIVEL",
  "mensagem": "O profissional deve ser um especialista em CARDIOLOGIA."
}
```

### Procedimentos cirúrgicos

| Método | Endpoint | Descrição | Status |
|---|---|---:|---|
| POST | `/profissionais/{id}/procedimentos` | Agenda procedimento cirúrgico do cirurgião `{id}` | 201 |
| GET | `/profissionais/{id}/procedimentos` | Lista procedimentos do cirurgião | 200 |

#### Exemplo – agendar procedimento

Request:
```http
POST /profissionais/<ID_CIRURGIAO>/procedimentos
Content-Type: application/json

{
  "tipo": "CIRURGICO",
  "pacienteId": "<ID_PACIENTE>",
  "data": "2026-11-20",
  "horario": "08:00",
  "descricaoProcedimento": "Apendicectomia",
  "tipoCirurgia": "Eletiva",
  "salaCirurgica": "SALA-1"
}
```

Response `422` quando a sala já está reservada no mesmo horário:
```json
{
  "timestamp": "2026-11-20T10:00:00",
  "status": 422,
  "erro": "ATENDIMENTO_INDISPONIVEL",
  "mensagem": "A sala SALA-1 já está reservada em 2026-11-20 às 08:00."
}
```

## Como executar os testes

```bash
mvn test -Dtest='AtendimentoCompatibilidadeTest,AgendaAtendimentoServiceTest,ProfissionalDisponibilidadeTest'
```

Os testes usam Mockito para os services. Eles precisam de JDK 17: com JDK 21 ou 25 o Mockito deste projeto pode falhar ao criar os mocks.

## Testes

| Classe | O que cobre |
|---|---|
| `AtendimentoCompatibilidadeTest` | Compatibilidade entre profissional e modalidade, e exigência de sala cirúrgica |
| `AgendaAtendimentoServiceTest` | Conflito de profissional, de paciente e de sala; horário liberado por cancelamento |
| `ProfissionalDisponibilidadeTest` | Disponibilidade do profissional: livre, ocupado, cancelado e remarcação do próprio atendimento |

## Limitações conhecidas

- A sala cirúrgica é um texto livre (`salaCirurgica`), sem cadastro próprio de salas.
- O conflito de sala considera apenas data e horário iguais, porque o modelo não guarda duração do atendimento.
- A tela de procedimentos em `profissionais.html` ainda não envia `salaCirurgica`. A tela de consultas em `consultas.html` já funciona com a API.
