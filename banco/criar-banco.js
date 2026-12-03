const banco = db.getSiblingDB("cinema");
banco.dropDatabase();
const textoOuNulo = { bsonType: ["string", "null"] };

banco.createCollection("funcionarios", {
  validator: { $jsonSchema: {
    bsonType: "object",
    required: ["_id", "nome", "cpf", "cargo"],
    properties: {
      _id:      { bsonType: "int" },
      nome:     { bsonType: "string", minLength: 1 },
      cpf:      { bsonType: "string", minLength: 1 },
      cargo:    { bsonType: "string", minLength: 1 },
      telefone: textoOuNulo
    }
  }}
});

banco.createCollection("filmes", {
  validator: { $jsonSchema: {
    bsonType: "object",
    required: ["_id", "titulo", "genero", "duracao_minutos", "classificacao_indicativa"],
    properties: {
      _id:                      { bsonType: "int" },
      titulo:                   { bsonType: "string", minLength: 1 },
      genero:                   { bsonType: "string", minLength: 1 },
      duracao_minutos:          { bsonType: "int", minimum: 1 },
      classificacao_indicativa: { bsonType: "string", minLength: 1 },
      sinopse:                  textoOuNulo
    }
  }}
});

banco.createCollection("salas", {
  validator: { $jsonSchema: {
    bsonType: "object",
    required: ["_id", "numero", "capacidade", "tipo_sala"],
    properties: {
      _id:        { bsonType: "int" },
      numero:     { bsonType: "int" },
      capacidade: { bsonType: "int", minimum: 1 },
      tipo_sala:  { bsonType: "string", minLength: 1 }
    }
  }}
});

banco.createCollection("clientes", {
  validator: { $jsonSchema: {
    bsonType: "object",
    required: ["_id", "nome", "cpf"],
    properties: {
      _id:      { bsonType: "int" },
      nome:     { bsonType: "string", minLength: 1 },
      cpf:      { bsonType: "string", minLength: 1 },
      email:    textoOuNulo,
      telefone: textoOuNulo
    }
  }}
});

banco.createCollection("sessoes", {
  validator: { $jsonSchema: {
    bsonType: "object",
    required: ["_id", "filme", "sala", "funcionario", "data_hora", "preco_ingresso", "ingressos"],
    properties: {
      _id: { bsonType: "int" },
      filme: {
        bsonType: "object", required: ["id_filme", "titulo"],
        properties: { id_filme: { bsonType: "int" }, titulo: { bsonType: "string" } }
      },
      sala: {
        bsonType: "object", required: ["id_sala", "numero"],
        properties: { id_sala: { bsonType: "int" }, numero: { bsonType: "int" } }
      },
      funcionario: {
        bsonType: "object", required: ["id_funcionario", "nome"],
        properties: { id_funcionario: { bsonType: "int" }, nome: { bsonType: "string" } }
      },
      data_hora:      { bsonType: "string", pattern: "^[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}$" },
      preco_ingresso: { bsonType: ["double", "int"], minimum: 0 },
      ingressos: {
        bsonType: "array",
        items: {
          bsonType: "object",
          required: ["id_ingresso", "cliente", "assento", "forma_pagamento", "valor_pago", "data_compra"],
          properties: {
            id_ingresso:     { bsonType: "int" },
            cliente: {
              bsonType: "object", required: ["id_cliente", "nome"],
              properties: { id_cliente: { bsonType: "int" }, nome: { bsonType: "string" } }
            },
            assento:         { bsonType: "string", minLength: 1 },
            forma_pagamento: { bsonType: "string", minLength: 1 },
            valor_pago:      { bsonType: ["double", "int"], minimum: 0 },
            data_compra:     { bsonType: "string" }
          }
        }
      }
    }
  }}
});

banco.createCollection("contadores");
banco.funcionarios.createIndex({ cpf: 1 }, { unique: true, name: "uk_funcionario_cpf" });
banco.clientes.createIndex({ cpf: 1 },     { unique: true, name: "uk_cliente_cpf" });
banco.salas.createIndex({ numero: 1 },     { unique: true, name: "uk_sala_numero" });

banco.sessoes.createIndex({ "sala.id_sala": 1, data_hora: 1 }, { unique: true, name: "uk_sessao_sala_horario" });
banco.sessoes.createIndex({ "filme.id_filme": 1 },             { name: "ix_sessao_filme" });
banco.sessoes.createIndex({ "funcionario.id_funcionario": 1 }, { name: "ix_sessao_funcionario" });
banco.sessoes.createIndex({ data_hora: 1 },                    { name: "ix_sessao_data_hora" });
banco.sessoes.createIndex({ "ingressos.id_ingresso": 1 }, {
  unique: true, name: "uk_ingresso_id",
  partialFilterExpression: { "ingressos.id_ingresso": { $exists: true } }
});
banco.sessoes.createIndex({ "ingressos.cliente.id_cliente": 1 }, { name: "ix_ingresso_cliente" });

const I = (n) => NumberInt(n);   

banco.funcionarios.insertMany([
  { _id: I(1), nome: "Carlos Mendes", cpf: "111.111.111-11", cargo: "Gerente",           telefone: "(11) 91111-1111" },
  { _id: I(2), nome: "Ana Beatriz",   cpf: "222.222.222-22", cargo: "Operador de Caixa", telefone: "(11) 92222-2222" },
  { _id: I(3), nome: "João Pereira",  cpf: "333.333.333-33", cargo: "Projecionista",     telefone: "(11) 93333-3333" }
]);

banco.filmes.insertMany([
  { _id: I(1), titulo: "Duna: Parte Dois", genero: "Ficção Científica", duracao_minutos: I(166),
    classificacao_indicativa: "14", sinopse: "Paul Atreides une-se aos Fremen para vingar sua família." },
  { _id: I(2), titulo: "Divertida Mente 2", genero: "Animação", duracao_minutos: I(96),
    classificacao_indicativa: "Livre", sinopse: "Riley enfrenta novas emoções na adolescência." },
  { _id: I(3), titulo: "Oppenheimer", genero: "Drama/Biografia", duracao_minutos: I(180),
    classificacao_indicativa: "16", sinopse: "A história do físico J. Robert Oppenheimer." },
  { _id: I(4), titulo: "Um Lugar Silencioso: Dia Um", genero: "Terror", duracao_minutos: I(99),
    classificacao_indicativa: "16", sinopse: "O início da invasão alienígena silenciosa em Nova York." }
]);

banco.salas.insertMany([
  { _id: I(1), numero: I(1), capacidade: I(80),  tipo_sala: "2D" },
  { _id: I(2), numero: I(2), capacidade: I(60),  tipo_sala: "3D" },
  { _id: I(3), numero: I(3), capacidade: I(120), tipo_sala: "IMAX" }
]);

banco.clientes.insertMany([
  { _id: I(1), nome: "Mariana Souza",  cpf: "444.444.444-44", email: "mariana.souza@email.com",  telefone: "(11) 94444-4444" },
  { _id: I(2), nome: "Pedro Henrique", cpf: "555.555.555-55", email: "pedro.henrique@email.com", telefone: "(11) 95555-5555" },
  { _id: I(3), nome: "Larissa Costa",  cpf: "666.666.666-66", email: "larissa.costa@email.com",  telefone: "(11) 96666-6666" }
]);

const refFilme = (id) => ({ id_filme: I(id), titulo: banco.filmes.findOne({ _id: id }).titulo });
const refSala  = (id) => ({ id_sala: I(id), numero: banco.salas.findOne({ _id: id }).numero });
const refFunc  = (id) => ({ id_funcionario: I(id), nome: banco.funcionarios.findOne({ _id: id }).nome });
const ingresso = (id, idCliente, assento, pagamento, valor, data) => ({
  id_ingresso: I(id),
  cliente: { id_cliente: I(idCliente), nome: banco.clientes.findOne({ _id: idCliente }).nome },
  assento: assento, forma_pagamento: pagamento, valor_pago: valor, data_compra: data
});

banco.sessoes.insertMany([
  { _id: I(1), filme: refFilme(1), sala: refSala(3), funcionario: refFunc(1),
    data_hora: "2026-09-10 19:30", preco_ingresso: 32.00,
    ingressos: [
      ingresso(1, 1, "F10", "Pix",    32.00, "2026-09-09 10:15"),
      ingresso(2, 2, "F11", "Cartão", 32.00, "2026-09-09 10:20")
    ] },
  { _id: I(2), filme: refFilme(2), sala: refSala(1), funcionario: refFunc(2),
    data_hora: "2026-09-10 16:00", preco_ingresso: 22.00,
    ingressos: [ ingresso(3, 3, "C05", "Dinheiro", 22.00, "2026-09-09 11:00") ] },
  { _id: I(3), filme: refFilme(3), sala: refSala(2), funcionario: refFunc(1),
    data_hora: "2026-09-11 20:00", preco_ingresso: 28.00,
    ingressos: [ ingresso(4, 1, "D02", "Pix", 28.00, "2026-09-09 14:30") ] },
  { _id: I(4), filme: refFilme(1), sala: refSala(1), funcionario: refFunc(3),
    data_hora: "2026-09-11 22:00", preco_ingresso: 25.00,
    ingressos: [ ingresso(5, 2, "A01", "Cartão", 25.00, "2026-09-09 15:00") ] }
]);

banco.contadores.insertMany([
  { _id: "funcionarios", seq: I(3) },
  { _id: "filmes",       seq: I(4) },
  { _id: "salas",        seq: I(3) },
  { _id: "clientes",     seq: I(3) },
  { _id: "sessoes",      seq: I(4) },
  { _id: "ingressos",    seq: I(5) }
]);

print("Banco 'cinema' criado com sucesso:");
["funcionarios", "filmes", "salas", "clientes", "sessoes", "contadores"].forEach(c =>
  print("  " + c.padEnd(13) + banco.getCollection(c).countDocuments() + " documento(s)"));
