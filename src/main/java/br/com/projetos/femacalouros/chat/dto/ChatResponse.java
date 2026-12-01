package br.com.projetos.femacalouros.chat.dto;

import java.util.List;

public record ChatResponse(
        String conversaId,
        String resposta,
        List<FonteResponse> fontes
) {}
