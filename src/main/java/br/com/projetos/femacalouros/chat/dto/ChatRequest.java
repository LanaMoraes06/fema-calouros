package br.com.projetos.femacalouros.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @Size(max = 80) String conversaId,
        @NotBlank @Size(max = 600) String pergunta
) {}
