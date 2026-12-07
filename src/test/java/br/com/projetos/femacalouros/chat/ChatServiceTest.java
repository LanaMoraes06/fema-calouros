package br.com.projetos.femacalouros.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import br.com.projetos.femacalouros.chat.dto.ChatRequest;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

class ChatServiceTest {

    @Test
    void semDocumentosAprovadosNaoChamaGemini() {
        var vectorStore = mock(VectorStore.class);
        var chatClient = mock(ChatClient.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        var resposta = new ChatService(vectorStore, chatClient)
                .responder(new ChatRequest(null, "Como acessar o Moodle?"));

        assertTrue(resposta.resposta().contains("não encontrei"));
        assertTrue(resposta.fontes().isEmpty());
        assertFalse(resposta.conversaId().isBlank());
        verifyNoInteractions(chatClient);
    }

    @Test
    void naoUtilizaDocumentoComPublicadoFalsoMesmoSeVectorStoreRetornar() {
        var vectorStore = mock(VectorStore.class);
        var chatClient = mock(ChatClient.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                document("Falso", "Portal Acadêmico", "https://portal.fema.edu.br/", false)));

        var resposta = new ChatService(vectorStore, chatClient)
                .responder(new ChatRequest("conversa-123", "Pergunta"));

        assertEquals("conversa-123", resposta.conversaId());
        assertTrue(resposta.fontes().isEmpty());
        verifyNoInteractions(chatClient);
    }

    @Test
    void acrescentaLinksSemRepetir() {
        var portal = document("Portal", "Portal Acadêmico", "https://portal.fema.edu.br/", true);
        var moodle = document("Moodle", "Moodle da FEMA", "https://moodle.fema.edu.br/login/index.php", true);

        String resposta = ChatService.adicionarLinksOficiais("Siga os passos.", List.of(portal, moodle));

        assertTrue(resposta.contains("Portal Acadêmico da FEMA: https://portal.fema.edu.br/"));
        assertTrue(resposta.contains("Moodle da FEMA: https://moodle.fema.edu.br/login/index.php"));

        String jaContemLink = ChatService.adicionarLinksOficiais(
                "Acesse https://portal.fema.edu.br/", List.of(portal));
        assertEquals("Acesse https://portal.fema.edu.br/", jaContemLink);
    }

    private static Document document(String titulo, String sistema, String url, boolean publicado) {
        return Document.builder().text("Conteúdo de teste").metadata(Map.of(
                "titulo", titulo,
                "sistema", sistema,
                "url", url,
                "publicado", publicado)).build();
    }
}
