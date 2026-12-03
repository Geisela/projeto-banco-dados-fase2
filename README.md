# Sistema de Cinema - Fase 2 (MongoDB)

Continuação do projeto da Fase 1 (SQLite): o banco relacional foi substituído por um
banco **NoSQL orientado a documentos (MongoDB)** e a aplicação Java (console) foi
ajustada para fazer todas as operações e consultas sobre o novo banco.

- `src/` – código-fonte da aplicação (Java 17+, driver oficial `mongodb-driver-sync`)
- `banco/criar-banco.js` – script de criação do banco (coleções, validação, índices e dados)
- `instrucoes.txt` – como compilar e executar
- `documento/modelo-nosql.md` – modelo de dados NoSQL e mapeamento a partir do modelo relacional
