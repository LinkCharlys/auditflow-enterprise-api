package com.tecnologico.auditflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddCommentRequest(

        @NotBlank(message = "El comentario es obligatorio")
        @Size(max = 500, message = "El comentario no debe exceder 500 caracteres")
        String comment
) {
}
