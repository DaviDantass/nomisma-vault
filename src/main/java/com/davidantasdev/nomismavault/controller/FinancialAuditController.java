package com.davidantasdev.nomismavault.controller;

import com.davidantasdev.nomismavault.dto.response.FinancialAuditResponse;
import com.davidantasdev.nomismavault.dto.response.PageResponse;
import com.davidantasdev.nomismavault.security.AuthenticatedUserProvider;
import com.davidantasdev.nomismavault.service.FinancialAuditService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Histórico de operações do usuário, inclusive das carteiras já arquivadas. */
@RestController
@RequestMapping("/api/v1/me/audit")
@RequiredArgsConstructor
@Tag(name = "Auditoria", description = "Operações financeiras do usuário autenticado")
public class FinancialAuditController {

  private final FinancialAuditService financialAuditService;
  private final AuthenticatedUserProvider authenticatedUserProvider;

  @GetMapping
  public PageResponse<FinancialAuditResponse> findAll(Pageable pageable) {
    return PageResponse.from(
        financialAuditService.findAllByUser(
            authenticatedUserProvider.getCurrentUserId(), Sorting.allow(pageable)));
  }
}
