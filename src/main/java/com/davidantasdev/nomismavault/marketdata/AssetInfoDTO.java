package com.davidantasdev.nomismavault.marketdata;

import java.math.BigDecimal;

public record AssetInfoDTO(String ticker, String name, BigDecimal price) {}
