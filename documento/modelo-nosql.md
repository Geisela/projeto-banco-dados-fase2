SS# Fase 2 – Modelo de Dados NoSQL (MongoDB)
## Sistema de Gerenciamento de Cinema

### 1. Escolha do banco

Foi escolhido o **MongoDB**, um banco NoSQL **orientado a documentos**. Os dados são
gravados em documentos BSON (parecidos com JSON) agrupados em coleções. O modelo de
documentos permite guardar, dentro de um mesmo registro, informações que no modelo
relacional ficavam espalhadas em várias tabelas ligadas por chaves estrangeiras.

A aplicação continua em Java (console) e acessa o banco pelo driver oficial
`mongodb-driver-sync`.

### 2. Mapeamento do modelo relacional para o modelo de documentos

| Fase 1 (tabela SQLite) | Fase 2 (MongoDB) | Estratégia |
|---|---|---|
| `funcionario` | coleção `funcionarios` | documento próprio (entidade independente) |
| `filme` | coleção `filmes` | documento próprio |
| `sala` | coleção `salas` | documento próprio |
| `cliente` | coleção `clientes` | documento próprio |
| `sessao` | coleção `sessoes` | documento próprio com **cópias resumidas** (desnormalização) do filme, da sala e do funcionário |
| `ingresso` | array `ingressos` dentro de cada sessão | **documento embutido** (embedding) |
| `AUTOINCREMENT` | coleção `contadores` | `$inc` atômico gera o próximo id inteiro |

**Por que embutir os ingressos na sessão?** Um ingresso só existe dentro de uma
sessão, é sempre consultado junto com ela e o número de ingressos é limitado pela
capacidade da sala (no máximo algumas centenas por sessão, longe do limite de 16 MB
por documento). Assim:
- ler uma sessão já traz todos os seus ingressos, sem JOIN;
- cancelar uma sessão remove os ingressos no mesmo comando (`deleteOne`), sem a
  transação com dois `DELETE` que era necessária na Fase 1;
- vender um ingresso é um `$push` no array da sessão.

**Por que copiar dados de filme, sala, funcionário e cliente?** As listagens e os
relatórios precisam do título do filme, número da sala, nome do responsável e nome
do cliente. Guardar essas cópias evita consultas extras (os antigos JOINs). Em troca,
quando um desses dados é alterado, a aplicação atualiza também as cópias
(`updateMany` nas sessões; para o nome do cliente, o operador posicional `$[i]` com
`arrayFilters`). Dados que mudam e são usados em cálculos, como a **capacidade da
sala**, não são copiados: o relatório de ocupação busca o valor atual com `$lookup`.

### 3. Exemplo de documento da coleção `sessoes`

```json
{
  "_id": 1,
  "filme":       { "id_filme": 1, "titulo": "Duna: Parte Dois" },
  "sala":        { "id_sala": 3, "numero": 3 },
  "funcionario": { "id_funcionario": 1, "nome": "Carlos Mendes" },
  "data_hora": "2026-09-10 19:30",
  "preco_ingresso": 32.0,
  "ingressos": [
    { "id_ingresso": 1, "cliente": { "id_cliente": 1, "nome": "Mariana Souza" },
      "assento": "F10", "forma_pagamento": "Pix", "valor_pago": 32.0, "data_compra": "2026-09-09 10:15" },
    { "id_ingresso": 2, "cliente": { "id_cliente": 2, "nome": "Pedro Henrique" },
      "assento": "F11", "forma_pagamento": "Cartão", "valor_pago": 32.0, "data_compra": "2026-09-09 10:20" }
  ]
}
```

### 4. Restrições de integridade

| Restrição na Fase 1 | Como foi garantida na Fase 2 |
|---|---|
| `NOT NULL`, tipos das colunas | validação de esquema `$jsonSchema` em cada coleção (ex.: `data_hora` precisa seguir o formato `AAAA-MM-DD HH:MM`) |
| `UNIQUE (cpf)` em funcionário e cliente, `UNIQUE (numero)` em sala | índices únicos |
| `UNIQUE (id_sala, data_hora)` em sessão | índice único composto `{ "sala.id_sala": 1, "data_hora": 1 }` |
| `UNIQUE (id_sessao, assento)` em ingresso | update atômico condicional: `updateOne({ _id: sessao, "ingressos.assento": { $ne: assento } }, { $push: ... })` – só grava se o assento estiver livre |
| `FOREIGN KEY` (inserção) | ao agendar uma sessão ou vender um ingresso, a aplicação confere se filme, sala, funcionário e cliente existem |
| `FOREIGN KEY` (exclusão) | antes de remover filme, sala, funcionário ou cliente, a aplicação verifica se há sessões/ingressos que dependem dele e bloqueia a exclusão |

### 5. Operações e consultas (equivalência com a Fase 1)

| Operação | Fase 1 (SQL) | Fase 2 (MongoDB) |
|---|---|---|
| CRUD de entidades | `INSERT` / `SELECT` / `UPDATE` / `DELETE` | `insertOne` / `find` / `updateOne` (+ `updateMany` nas cópias) / `deleteOne` |
| Agendar sessão | `INSERT INTO sessao` | `insertOne` em `sessoes` com as cópias de filme, sala e funcionário |
| Listar sessões | `SELECT` com 3 `JOIN` | `find` com projeção (sem o array de ingressos), ordenado por `data_hora` |
| Cancelar sessão | transação com 2 `DELETE` | `deleteOne` (os ingressos estão dentro do documento) |
| Vender ingresso | `INSERT INTO ingresso` | `updateOne` com `$push` condicional |
| Listar ingressos | `SELECT` com 3 `JOIN` | agregação `$unwind` + `$project` |
| Cancelar ingresso | `DELETE FROM ingresso` | `updateOne` com `$pull` |
| Relatório: sessões de um filme em um período | `LIKE` + `BETWEEN` | `find` com `$regex` (sem diferenciar maiúsculas) + `$gte`/`$lte` |
| Relatório: faturamento por sessão | `LEFT JOIN` + `GROUP BY` + `SUM` | `$project` com `$size` e `$sum` sobre o array |
| Relatório: clientes que mais compraram | `JOIN` + `GROUP BY` + `COUNT`/`SUM` | `$unwind` + `$group` + `$sort` |
| Relatório: ocupação das salas | `JOIN` + `LEFT JOIN` + `GROUP BY` | `$lookup` em `salas` + `$size` do array |

### 6. Limitações conhecidas

- A atualização de um cadastro e de suas cópias nas sessões são comandos separados.
  Como o servidor local roda em modo *standalone* (sem replica set), não foram usadas
  transações multi-documento; se a aplicação parar entre os dois comandos, basta
  repetir a alteração para sincronizar as cópias.
- As datas continuam gravadas como texto no formato `AAAA-MM-DD HH:MM` (igual à
  Fase 1). Como esse formato ordena corretamente, as comparações por período funcionam.
