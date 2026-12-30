package com.davidantasdev.nomismavault.identity;

import java.time.LocalDateTime;

/**
 * Publicado na mesma transação da exclusão: cada módulo apaga os dados pessoais que guarda, e uma
 * falha em qualquer um desfaz tudo.
 */
public record AccountDeleted(Long userId, LocalDateTime when) {}
