package br.com.projetos.femacalouros.knowledge.ingestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyList;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

class DocumentIngestionServiceTest {

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void indexaApenasPublicadosComIdsDeterministicos() {
        var loader = mock(KnowledgeDocumentLoader.class);
        var vectorStore = mock(VectorStore.class);
        var approved = document("acesso-moodle", true);
        var draft = document("rascunho", false);
        when(loader.loadAll()).thenReturn(List.of(approved, draft));

        var result = new DocumentIngestionService(loader, vectorStore).ingestPublished();

        ArgumentCaptor<List<Document>> docs = ArgumentCaptor.forClass((Class) List.class);
        verify(vectorStore).add(docs.capture());

        assertEquals(1, result.indexed());
        assertEquals(1, result.withdrawn());
        assertEquals(1, docs.getValue().size());
        assertEquals("acesso-moodle", docs.getValue().getFirst().getMetadata().get("knowledgeId"));
        assertEquals(DocumentIngestionService.stableVectorId("acesso-moodle"), docs.getValue().getFirst().getId());
        UUID.fromString(docs.getValue().getFirst().getId());
        verify(vectorStore).delete(List.of(DocumentIngestionService.stableVectorId("rascunho")));
    }

    @Test
    void rascunhosNaoSaoEnviadosParaGerarEmbeddings() {
        var loader = mock(KnowledgeDocumentLoader.class);
        var vectorStore = mock(VectorStore.class);
        when(loader.loadAll()).thenReturn(List.of(document("apenas-rascunho", false)));

        var result = new DocumentIngestionService(loader, vectorStore).ingestPublished();

        assertEquals(0, result.indexed());
        verify(vectorStore, never()).add(anyList());
        verify(vectorStore).delete(List.of(DocumentIngestionService.stableVectorId("apenas-rascunho")));
    }

    @Test
    void mesmoDocumentoSempreGeraMesmoIdVetorial() {
        String a = DocumentIngestionService.stableVectorId("frequencia-aluno");
        String b = DocumentIngestionService.stableVectorId("frequencia-aluno");
        assertEquals(a, b);
        assertTrue(!a.equals(DocumentIngestionService.stableVectorId("boletim-notas")));
    }

    private static Document document(String id, boolean published) {
        return Document.builder().id(id).text("Conteudo de teste").metadata(Map.of(
                "publicado", published,
                "titulo", id,
                "sistema", "Portal Acadêmico")).build();
    }
}
