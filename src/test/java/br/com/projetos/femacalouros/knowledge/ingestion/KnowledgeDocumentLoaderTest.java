package br.com.projetos.femacalouros.knowledge.ingestion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import tools.jackson.databind.json.JsonMapper;

class KnowledgeDocumentLoaderTest {

    private final KnowledgeDocumentLoader loader = new KnowledgeDocumentLoader(JsonMapper.builder().build());

    @Test
    void carregaDocumentosComMetadadosEConteudo() {
        List<Document> documents = loader.loadAll();

        assertFalse(documents.isEmpty(), "Os JSONs precisam estar no classpath");
        Document portal = documents.stream()
                .filter(document -> "acesso-portal-academico".equals(document.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals("Portal Acadêmico", portal.getMetadata().get("sistema"));
        assertEquals("https://portal.fema.edu.br/", portal.getMetadata().get("url"));
        assertNotNull(portal.getText());
        assertTrue(portal.getText().contains("CPF"));
    }

    @Test
    void naoDisponibilizaRascunhosParaUsoPublico() {
        List<Document> all = loader.loadAll();
        List<Document> published = loader.loadPublished();

        assertTrue(published.stream().allMatch(doc -> Boolean.TRUE.equals(doc.getMetadata().get("publicado"))));
        assertTrue(published.size() <= all.size());
        assertFalse(published.stream().anyMatch(doc -> "acesso-portal-academico".equals(doc.getId())));
    }
}
