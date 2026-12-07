# FEMA Calouros — etapa 3: busca RAG + ChatService + API REST

## Implementacao

- `ChatService`: busca por similaridade no pgvector (`topK=4`, similaridade >= 0.60) com filtro `publicado == true`. So envia contexto recuperado e aprovado ao Gemini.
- `ChatController`: `POST /api/chat`, aceita JSON e usa validacao de entrada (`pergunta` obrigatoria, no maximo 600 caracteres).
- `SecurityConfig`: chat publico via POST, outros endpoints permanecem protegidos com autenticacao basica provisoria.
- `ChatResponse`: reutiliza `conversaId`, `resposta` e `fontes` (titulo e link).
- Links oficiais do Moodle e Portal Academico sao anexados ao fim apenas quando a resposta usa fontes destes sistemas.
- Sem documentos aprovados, o backend retorna uma mensagem explicita sem chamar o Gemini.

### Limites do MVP

- `conversaId` identifica a conversa, mas o historico **ainda nao e armazenado nem enviado ao modelo**.
- `fontes` lista documentos recuperados e fornecidos ao Gemini; a citacao de trechos exatos ainda nao foi implementada.
- Modelo de resposta nao substitui aprovacao institucional. Nao expoe documentos com `publicado: false`.
- O endpoint publico precisa de rate limiting, protecoes contra abuso e politicas de cota antes de um deploy publico.

## Teste unitario (sem API ou banco)

```bash
./mvnw -Dtest=ChatServiceTest,DocumentIngestionServiceTest,KnowledgeDocumentLoaderTest test
```

## Para rodar localmente

1. Confira se o PostgreSQL com a extensao `vector` esta funcionando. Acesse um banco dedicado de desenvolvimento.
2. Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `GEMINI_API_KEY` em variaveis de ambiente (nao as inclua no Git).
3. No perfil `rag-local`, o chat usa `GEMINI_CHAT_MODEL` ou, por padrao, `gemini-2.5-flash-lite`. Verifique no Google AI Studio se esse modelo esta disponivel na sua chave. O embedding e `gemini-embedding-001` com 768 dimensoes.
4. Marque `publicado: true` em **um documento ja revisado e autorizado**, somente para testar a ingestao. Preserve as versoes originais em Git e nao confirme/publica documentos sem revisao.
5. Rode a sincronizacao explicitamente (consome requisicoes de embedding):

```bash
FEMA_KNOWLEDGE_INGESTION_ENABLED=true ./mvnw spring-boot:run -Dspring-boot.run.profiles=rag-local
```

6. Em outro terminal, teste o endpoint:

```bash
curl -i -X POST http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversaId":null,"pergunta":"Como acessar o Portal Acadêmico da FEMA?"}'
```

Se nenhum documento foi publicado/indexado, a resposta correta e: 'Ainda nao encontrei informacoes institucionais aprovadas ...'. Neste caso o Gemini nao sera chamado.

Para rodar **sem nova ingestao**, pare a aplicacao e reinicie com `FEMA_KNOWLEDGE_INGESTION_ENABLED=false` ou sem essa variavel, usando o mesmo perfil.

Observacao: o schema inicial do pgvector usa 768 dimensoes. Se a tabela ja existir com outro numero de dimensoes, nao apague nem recrie sem planejar a migracao.

## Proxima etapa

- Revisar estrutura de fontes, introduzir memoria conversacional e controles administrativos de publicacao.
- Integrar a tela Angular depois da validacao de ponta a ponta.
