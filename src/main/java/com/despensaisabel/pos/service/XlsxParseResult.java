package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.ProductImportRow;

import java.util.List;

public record XlsxParseResult(List<ProductImportRow> rows, int invalidRows) {
}
