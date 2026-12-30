package com.davidantasdev.nomismavault.exception;

/** O pedido é válido, mas colide com dados que já existem. */
public class ConflictException extends BusinessException {
  public ConflictException(String message) {
    super(message);
  }
}
