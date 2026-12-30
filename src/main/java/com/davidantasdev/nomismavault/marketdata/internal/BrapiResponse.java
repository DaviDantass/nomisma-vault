package com.davidantasdev.nomismavault.marketdata.internal;

import java.util.List;

public record BrapiResponse(List<BrapiQuote> results) {}
