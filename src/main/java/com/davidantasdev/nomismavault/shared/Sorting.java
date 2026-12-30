package com.davidantasdev.nomismavault.shared;

import java.util.Set;
import org.springframework.data.domain.Pageable;

/** Restricts sorting to public fields so the URL cannot reach internal columns. */
public final class Sorting {

  private Sorting() {}

  public static Pageable allow(Pageable pageable, String... properties) {
    Set<String> allowed = Set.of(properties);
    boolean valid =
        pageable.getSort().stream().allMatch(order -> allowed.contains(order.getProperty()));
    if (!valid) {
      throw new BusinessException("Campo de ordenação inválido");
    }
    return pageable;
  }
}
