package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.ProductImportRow;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class XlsxProductImporter {

    private static final String SPREADSHEET_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final Pattern COLUMN_LETTERS = Pattern.compile("^([A-Za-z]+)");

    public XlsxParseResult readProducts(Path path) {
        try (ZipFile zipFile = new ZipFile(path.toFile())) {
            List<String> sharedStrings = readSharedStrings(zipFile);
            ZipEntry worksheet = zipFile.getEntry("xl/worksheets/sheet1.xml");
            if (worksheet == null) {
                throw new ServiceException("No se encontró la primera hoja del archivo Excel.");
            }

            Document doc = parseXml(zipFile.getInputStream(worksheet));
            NodeList rowNodes = doc.getElementsByTagNameNS(SPREADSHEET_NS, "row");
            if (rowNodes.getLength() == 0) {
                return new XlsxParseResult(List.of(), 0);
            }

            Map<String, String> rawHeaders = readRow((Element) rowNodes.item(0), sharedStrings);
            Map<String, String> normalizedHeaders = new HashMap<>();
            for (Map.Entry<String, String> entry : rawHeaders.entrySet()) {
                normalizedHeaders.put(entry.getKey(), normalizeHeader(entry.getValue()));
            }

            String idCol = findColumn(normalizedHeaders, "id");
            String barcodeCol = findColumn(normalizedHeaders, "codigobarra", "codigodebarra", "codigobarras", "barcode", "barras");
            String nameCol = findColumn(normalizedHeaders, "producto", "nombre", "nombreproducto");
            String priceCol = findColumn(normalizedHeaders, "precio", "precioventa");
            String costCol = findColumn(normalizedHeaders, "costo", "costoprecio", "preciocompra", "preciocosto");
            String categoryCol = findColumn(normalizedHeaders, "categoria");

            if (idCol == null || barcodeCol == null || nameCol == null || priceCol == null || categoryCol == null) {
                throw new ServiceException("El Excel debe tener columnas: id, codigo de barra, producto, precio y categoria.");
            }

            List<ProductImportRow> products = new ArrayList<>();
            int invalidRows = 0;

            for (int i = 1; i < rowNodes.getLength(); i++) {
                Element rowElem = (Element) rowNodes.item(i);
                Map<String, String> cells = readRow(rowElem, sharedStrings);

                String idText = cells.getOrDefault(idCol, "");
                String barcode = cells.getOrDefault(barcodeCol, "");
                String name = cells.getOrDefault(nameCol, "");
                String priceText = cells.getOrDefault(priceCol, "");
                String costText = costCol != null ? cells.getOrDefault(costCol, "0") : "0";
                String category = cells.getOrDefault(categoryCol, "");

                Integer id = tryParseId(idText);
                BigDecimal price = tryParsePrice(priceText);
                if (id == null || name.isBlank() || price == null || category.isBlank()) {
                    invalidRows++;
                    continue;
                }

                BigDecimal cost = tryParsePrice(costText);
                if (cost == null) {
                    cost = BigDecimal.ZERO;
                }

                products.add(new ProductImportRow(
                        id,
                        barcode.trim(),
                        name.trim(),
                        price,
                        cost,
                        category.trim()));
            }

            return new XlsxParseResult(products, invalidRows);
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ServiceException("Error al leer el archivo Excel: " + ex.getMessage(), ex);
        }
    }

    private List<String> readSharedStrings(ZipFile zipFile) throws Exception {
        ZipEntry entry = zipFile.getEntry("xl/sharedStrings.xml");
        if (entry == null) {
            return List.of();
        }
        Document doc = parseXml(zipFile.getInputStream(entry));
        NodeList siNodes = doc.getElementsByTagNameNS(SPREADSHEET_NS, "si");
        List<String> values = new ArrayList<>(siNodes.getLength());
        for (int i = 0; i < siNodes.getLength(); i++) {
            Element si = (Element) siNodes.item(i);
            values.add(concatTextNodes(si));
        }
        return values;
    }

    private Map<String, String> readRow(Element row, List<String> sharedStrings) {
        Map<String, String> values = new HashMap<>();
        NodeList children = row.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element cell && "c".equals(cell.getLocalName())) {
                String ref = cell.getAttribute("r");
                if (ref == null || ref.isBlank()) {
                    continue;
                }
                Matcher matcher = COLUMN_LETTERS.matcher(ref);
                if (matcher.find()) {
                    String col = matcher.group(1).toUpperCase(Locale.ROOT);
                    values.put(col, readCellValue(cell, sharedStrings));
                }
            }
        }
        return values;
    }

    private String readCellValue(Element cell, List<String> sharedStrings) {
        String type = cell.getAttribute("t");
        if ("s".equals(type)) {
            String rawIndex = getDirectChildText(cell, "v");
            try {
                int idx = Integer.parseInt(rawIndex.trim());
                if (idx >= 0 && idx < sharedStrings.size()) {
                    return sharedStrings.get(idx);
                }
            } catch (NumberFormatException ignored) {
            }
            return "";
        }
        if ("inlineStr".equals(type)) {
            return concatTextNodes(cell);
        }
        return getDirectChildText(cell, "v");
    }

    private String concatTextNodes(Element parent) {
        NodeList tNodes = parent.getElementsByTagNameNS(SPREADSHEET_NS, "t");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tNodes.getLength(); i++) {
            sb.append(tNodes.item(i).getTextContent());
        }
        return sb.toString();
    }

    private String getDirectChildText(Element parent, String localName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element elem && localName.equals(elem.getLocalName())) {
                return elem.getTextContent();
            }
        }
        return "";
    }

    private Document parseXml(InputStream stream) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        try (InputStream in = stream) {
            return builder.parse(in);
        }
    }

    private String findColumn(Map<String, String> headers, String... names) {
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            for (String candidate : names) {
                if (candidate.equals(entry.getValue())) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private Integer tryParseId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
        }
        try {
            BigDecimal dec = new BigDecimal(trimmed);
            if (dec.compareTo(BigDecimal.ZERO) > 0 && dec.stripTrailingZeros().scale() <= 0) {
                return dec.intValueExact();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private BigDecimal tryParsePrice(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String cleaned = value.trim().replace("$", "").replace(" ", "");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException ignored) {
        }
        try {
            String esAr = cleaned.replace(".", "").replace(",", ".");
            return new BigDecimal(esAr);
        } catch (NumberFormatException ignored) {
        }
        try {
            return new BigDecimal(cleaned.replace(",", "."));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String normalizeHeader(String value) {
        String decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(decomposed.length());
        for (int i = 0; i < decomposed.length(); i++) {
            char ch = decomposed.charAt(i);
            if (Character.getType(ch) != Character.NON_SPACING_MARK && Character.isLetterOrDigit(ch)) {
                sb.append(Character.toLowerCase(ch));
            }
        }
        return sb.toString();
    }
}
