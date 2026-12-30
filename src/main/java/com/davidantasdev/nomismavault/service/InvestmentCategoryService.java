package com.davidantasdev.nomismavault.service;

import com.davidantasdev.nomismavault.dto.request.InvestmentCategoryRequest;
import com.davidantasdev.nomismavault.dto.response.InvestmentCategoryResponse;
import com.davidantasdev.nomismavault.entity.InvestmentCategory;
import com.davidantasdev.nomismavault.exception.ConflictException;
import com.davidantasdev.nomismavault.exception.ResourceNotFoundException;
import com.davidantasdev.nomismavault.mapper.InvestmentCategoryMapper;
import com.davidantasdev.nomismavault.repository.AssetRepository;
import com.davidantasdev.nomismavault.repository.InvestmentCategoryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InvestmentCategoryService {
  private final InvestmentCategoryRepository categoryRepository;
  private final AssetRepository assetRepository;
  private final InvestmentCategoryMapper categoryMapper;

  public List<InvestmentCategoryResponse> findAll() {
    return categoryMapper.toResponseList(categoryRepository.findAll());
  }

  public InvestmentCategoryResponse findById(Long id) {
    InvestmentCategory category =
        categoryRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));
    return categoryMapper.toResponse(category);
  }

  @Transactional
  public InvestmentCategoryResponse create(InvestmentCategoryRequest request) {
    if (categoryRepository.existsByName(request.name())) {
      throw new ConflictException("Já existe uma categoria com o nome " + request.name());
    }

    InvestmentCategory category = categoryMapper.toEntity(request);
    InvestmentCategory saved = categoryRepository.save(category);
    return categoryMapper.toResponse(saved);
  }

  @Transactional
  public InvestmentCategoryResponse update(Long id, InvestmentCategoryRequest request) {
    InvestmentCategory category =
        categoryRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));

    if (!category.getName().equals(request.name())
        && categoryRepository.existsByName(request.name())) {
      throw new ConflictException("Já existe uma categoria com o nome " + request.name());
    }

    categoryMapper.updateEntityFromRequest(request, category);
    return categoryMapper.toResponse(category);
  }

  @Transactional
  public void delete(Long id) {
    InvestmentCategory category =
        categoryRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));

    if (assetRepository.existsByCategory(category)) {
      throw new ConflictException("Categoria em uso não pode ser excluída");
    }
    categoryRepository.delete(category);
  }
}
