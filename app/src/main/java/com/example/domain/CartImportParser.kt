package com.example.domain

import com.example.data.ImpulseCategory
import java.util.Locale
import kotlin.math.roundToLong

enum class CartImportFormat { CSV, JSON, TEXT }

data class CartImportItem(
  val id: Int,
  val title: String,
  val unitPriceCents: Long,
  val quantity: Int = 1,
  val totalPriceCents: Long,
  val url: String = "",
  val category: ImpulseCategory = ImpulseCategory.SONSTIGES,
  val humorComment: String = "",
  val selected: Boolean = totalPriceCents > 0L,
)

data class CartImportResult(
  val items: List<CartImportItem> = emptyList(),
  val format: CartImportFormat = CartImportFormat.TEXT,
)

object CartImportParser {

  private const val MAX_INPUT_CHARS = 500_000
  private const val MAX_ITEMS = 100
  private const val MAX_PRICE_CENTS = 100_000_000L

  private val urlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
  private val priceNumberPattern =
    """(?:\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?|\d+(?:[.,](?:\d{1,2}|[-–—]))?)"""
  private val currencyPriceRegex = Regex(
    """(?:(?:€|\$|(?<![a-zA-Z])(?:EUR|EURO|USD|CHF)(?![a-zA-Z]))\s*($priceNumberPattern))|(?:($priceNumberPattern)\s*(?:€|\$|(?<![a-zA-Z])(?:EUR|EURO|USD|CHF)(?![a-zA-Z])))""",
    RegexOption.IGNORE_CASE,
  )
  private val leadingQtyRegex = Regex("""^[-•*+·>\d.)\s]*?(\d{1,3})\s*[x×]\s+(.+)$""", RegexOption.IGNORE_CASE)
  private val trailingQtyRegex = Regex("""\s*\(\s*(?:menge|qty|anzahl|stk\.?|pcs\.?)?\s*:?\s*(\d{1,3})\s*[x×]?\s*\)$""", RegexOption.IGNORE_CASE)
  private val standaloneQtyRegex = Regex("""^(?:menge|qty|quantity|anzahl|stk\.?)\s*[:=]?\s*(\d{1,3})$""", RegexOption.IGNORE_CASE)
  private val standalonePriceRegex = Regex(
    """^(?:(?:einzelpreis|preis|price)\s*:\s*)?(?:(?:€|\$|(?<![a-zA-Z])(?:EUR|EURO|USD|CHF)(?![a-zA-Z]))\s*($priceNumberPattern)|($priceNumberPattern)\s*(?:€|\$|(?<![a-zA-Z])(?:EUR|EURO|USD|CHF)(?![a-zA-Z])))$""",
    RegexOption.IGNORE_CASE,
  )
  private val leadingBulletRegex = Regex("""^[\s•*\-–—·]+|^\d+[.)]\s+""")

  private val summaryLineKeywords = listOf(
    "zwischensumme", "subtotal", "gesamtsumme", "gesamtbetrag", "endbetrag",
    "versandkosten", "lieferkosten", "delivery fee", "zahlbetrag",
    "order total", "grand total", "cart total", "summe:", "total:", "gesamt:",
    "inkl. mwst", "zzgl. versand", "hinweis:", "alle preise",
  )
  private val summaryPrefixKeywords = listOf(
    "mwst", "vat", "steuer", "rabatt", "discount", "gutschein", "coupon", "shipping",
  )
  private val summaryPrefixRegex = Regex(
    """^(?:${summaryPrefixKeywords.joinToString("|") { Regex.escape(it) }})(?:[\s.:%€$0-9]|$)""",
    RegexOption.IGNORE_CASE,
  )
  private val noiseLineKeywords = setOf(
    "auf lager", "in stock", "sofort lieferbar", "lieferbar", "löschen", "entfernen",
    "delete", "remove", "merken", "save for later", "auf die liste", "vergleich",
    "versandkostenfrei", "kostenloser versand", "free shipping", "kostenlose lieferung",
    "verkauf durch", "sold by", "artikel", "produkt", "preis", "menge", "einzelpreis",
    "gesamtpreis", "qty", "quantity", "price", "total", "item", "product",
  )

  private val titleHeaders = setOf(
    "title", "name", "product", "product name", "product_name", "product_title",
    "produkt", "produktname", "artikel", "artikelname", "bezeichnung", "item",
    "item name", "description", "beschreibung", "modell", "model",
  )
  private val totalPriceHeaders = setOf(
    "total", "total price", "total_price", "line_price", "final_line_price",
    "gesamt", "gesamtpreis", "summe", "zeilensumme", "line total", "subtotal", "betrag",
  )
  private val unitPriceHeaders = setOf(
    "price", "unit price", "unit_price", "final_price", "preis", "einzelpreis",
    "stückpreis", "cost", "kosten", "amount", "preis (eur)", "preis (€)", "price_cents",
    "pricecents", "einzelpreis (€)", "vk",
  )
  private val qtyHeaders = setOf(
    "qty", "quantity", "menge", "anzahl", "stück", "stückzahl", "stk", "stk.", "count", "amount_qty", "anz",
  )
  private val urlHeaders = setOf(
    "url", "link", "href", "product_url", "produktlink", "shop_url", "shop-link", "product link",
  )

  /**
   * API-24-compatible bounded UTF-8 stream reader (avoids Java 11 InputStream.readNBytes, which requires API 33+).
   */
  fun readStreamBounded(stream: java.io.InputStream, maxBytes: Int): String {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var remaining = maxBytes.coerceAtLeast(1)
    while (remaining > 0) {
      val read = stream.read(buffer, 0, minOf(buffer.size, remaining))
      if (read <= 0) break
      out.write(buffer, 0, read)
      remaining -= read
    }
    return String(out.toByteArray(), Charsets.UTF_8)
  }

  fun isLikelyCartShare(rawText: String, locale: Locale = Locale.getDefault()): Boolean {
    val result = parse(rawText, locale)
    return result.items.count { it.totalPriceCents > 0L } >= 2
  }

  fun parse(rawInput: String, locale: Locale = Locale.getDefault()): CartImportResult {
    val normalized = rawInput
      .removePrefix("\uFEFF")
      .take(MAX_INPUT_CHARS)
      .replace("\r\n", "\n")
      .replace('\r', '\n')
      .trim()
    if (normalized.isEmpty()) return CartImportResult()

    if (normalized.startsWith("[") || normalized.startsWith("{")) {
      val jsonItems = parseJson(normalized, locale)
      if (jsonItems.isNotEmpty()) {
        return CartImportResult(items = jsonItems.take(MAX_ITEMS), format = CartImportFormat.JSON)
      }
    }

    val csvResult = tryParseDelimited(normalized, locale)
    if (csvResult != null && csvResult.isNotEmpty()) {
      return CartImportResult(items = csvResult.take(MAX_ITEMS), format = CartImportFormat.CSV)
    }

    val textItems = parseFreeText(normalized, locale)
    return CartImportResult(items = textItems.take(MAX_ITEMS), format = CartImportFormat.TEXT)
  }

  private fun buildItem(
    index: Int,
    rawTitle: String,
    unitCents: Long,
    quantity: Int,
    explicitTotalCents: Long?,
    rawUrl: String,
    locale: Locale,
  ): CartImportItem? {
    val safeQty = quantity.coerceIn(1, 999)
    val cleanUrl = rawUrl.trim().trimEnd('.', ',', ';', ')', ']', '>', '"', '\'')
    val shortened = ProductHumor.shortenProductTitle(rawTitle)
    val finalTitle = when {
      shortened.isNotBlank() -> shortened
      rawTitle.isNotBlank() -> rawTitle.trim().take(46)
      cleanUrl.isNotBlank() -> CoolOffCalculators.extractTitleFromUrl(cleanUrl, locale)
      else -> return null
    }
    if (finalTitle.length < 2) return null

    val computedTotal = when {
      explicitTotalCents != null && explicitTotalCents > 0L -> explicitTotalCents.coerceAtMost(MAX_PRICE_CENTS)
      unitCents > 0L -> (unitCents * safeQty).coerceAtMost(MAX_PRICE_CENTS)
      else -> 0L
    }
    val computedUnit = when {
      unitCents > 0L -> unitCents.coerceAtMost(MAX_PRICE_CENTS)
      computedTotal > 0L -> (computedTotal / safeQty).coerceAtLeast(1L)
      else -> 0L
    }

    val insight = ProductHumor.analyzeProduct(finalTitle, cleanUrl, locale)
    return CartImportItem(
      id = index,
      title = finalTitle,
      unitPriceCents = computedUnit,
      quantity = safeQty,
      totalPriceCents = computedTotal,
      url = cleanUrl,
      category = insight.category,
      humorComment = insight.roast,
      selected = computedTotal > 0L,
    )
  }

  private fun parseJson(input: String, locale: Locale): List<CartImportItem> {
    val root = runCatching { MiniJsonParser(input).parseValue() }.getOrNull() ?: return emptyList()
    val rawList: List<Map<String, Any?>> = when (root) {
      is List<*> -> root.filterIsInstance<Map<String, Any?>>()
      is Map<*, *> -> {
        @Suppress("UNCHECKED_CAST")
        val map = root as Map<String, Any?>
        val listKey = listOf(
          "items", "cart", "products", "wishlist", "entries",
          "articles", "warenkorb", "line_items", "order_items", "positions",
        ).firstOrNull { key ->
          map.entries.any { it.key.equals(key, ignoreCase = true) && it.value is List<*> }
        }
        val nested = if (listKey != null) {
          map.entries.first { it.key.equals(listKey, ignoreCase = true) }.value as? List<*>
        } else {
          // Single product object fallback
          listOf(map)
        }
        nested?.filterIsInstance<Map<String, Any?>>().orEmpty()
      }
      else -> emptyList()
    }
    if (rawList.isEmpty()) return emptyList()

    // Heuristic: Shopify /cart.js and HourCost backups use integer cents
    val isShopifyLike = rawList.any { obj ->
      val keys = obj.keys.map { it.lowercase(Locale.ROOT) }.toSet()
      "final_price" in keys || "final_line_price" in keys || "variant_id" in keys || "line_price" in keys
    }

    val results = mutableListOf<CartImportItem>()
    for (obj in rawList) {
      val lower = obj.entries.associate { it.key.lowercase(Locale.ROOT).trim() to it.value }
      val title = listOf(
        "product_title", "title", "name", "produktname", "produkt",
        "artikelname", "artikel", "bezeichnung", "description", "item",
      ).firstNotNullOfOrNull { k -> (lower[k] as? String)?.trim()?.takeIf { it.isNotEmpty() } }
        .orEmpty()

      val url = listOf("url", "link", "href", "product_url", "sourceurl")
        .firstNotNullOfOrNull { k -> (lower[k] as? String)?.trim()?.takeIf { it.isNotEmpty() } }
        .orEmpty()

      val qty = listOf("quantity", "qty", "menge", "anzahl", "count")
        .firstNotNullOfOrNull { k -> parseJsonQuantity(lower[k]) } ?: 1

      val explicitTotal = parseJsonPrice(
        lower["final_line_price"], assumeCents = isShopifyLike,
      ) ?: parseJsonPrice(
        lower["line_price"], assumeCents = isShopifyLike,
      ) ?: parseJsonPrice(
        lower["total_price_cents"] ?: lower["totalcents"], assumeCents = true,
      ) ?: parseJsonPrice(
        lower["total_price"] ?: lower["total"] ?: lower["gesamtpreis"] ?: lower["summe"],
        assumeCents = false,
      )

      val unitPrice = parseJsonPrice(
        lower["pricecents"] ?: lower["price_cents"] ?: lower["unit_price_cents"],
        assumeCents = true,
      ) ?: parseJsonPrice(
        lower["final_price"] ?: lower["unit_price"] ?: lower["einzelpreis"] ?: lower["price"] ?: lower["preis"],
        assumeCents = isShopifyLike,
      ) ?: 0L

      val item = buildItem(
        index = results.size,
        rawTitle = title,
        unitCents = unitPrice,
        quantity = qty,
        explicitTotalCents = explicitTotal,
        rawUrl = url,
        locale = locale,
      ) ?: continue
      results.add(item)
    }
    return results
  }

  private fun parseJsonQuantity(value: Any?): Int? = when (value) {
    is Number -> value.toDouble().roundToLong().toInt().takeIf { it in 1..999 }
    is String -> value.trim().toIntOrNull()?.takeIf { it in 1..999 }
    else -> null
  }

  private fun parseJsonPrice(value: Any?, assumeCents: Boolean): Long? = when (value) {
    null -> null
    is String -> if (assumeCents) {
      parseCellPrice(value, unitIsCents = true)
    } else {
      CoolOffCalculators.parsePriceToCents(value)?.takeIf { it > 0L }
    }
    is Number -> {
      val d = value.toDouble()
      if (!d.isFinite() || d <= 0.0) return null
      if (assumeCents && d == d.roundToLong().toDouble()) {
        d.roundToLong().takeIf { it in 1L..MAX_PRICE_CENTS }
      } else {
        (d * 100.0).roundToLong().takeIf { it in 1L..MAX_PRICE_CENTS }
      }
    }
    else -> null
  }

  private fun tryParseDelimited(input: String, locale: Locale): List<CartImportItem>? {
    val lines = input.split('\n').map { it.trimEnd() }.filter { it.isNotBlank() }
    if (lines.size < 2) return null

    val delimiter = detectDelimiter(lines.take(8)) ?: return null
    val rows = lines.map { splitCsvLine(it, delimiter) }
    val headerRow = rows.first().map { it.trim().lowercase(Locale.ROOT).trim('"') }

    val titleCol = matchHeaderCol(headerRow, titleHeaders, listOf("produkt", "artikel", "title", "name", "bezeichnung"))
    val totalCol = matchHeaderCol(headerRow, totalPriceHeaders, listOf("gesamtpreis", "total", "line_price", "summe"), exclude = setOf(titleCol))
    val unitCol = matchHeaderCol(headerRow, unitPriceHeaders, listOf("einzelpreis", "stückpreis", "unit_price", "preis", "price"), exclude = setOf(titleCol, totalCol))
    val qtyCol = matchHeaderCol(headerRow, qtyHeaders, listOf("menge", "anzahl", "stückzahl", "stück", "stk", "quantity", "qty"), exclude = setOf(titleCol, totalCol, unitCol))
    val urlCol = matchHeaderCol(headerRow, urlHeaders, listOf("url", "link", "href"), exclude = setOf(titleCol, totalCol, unitCol, qtyCol))

    val hasHeader = titleCol >= 0 || totalCol >= 0 || unitCol >= 0
    val dataRows = if (hasHeader) rows.drop(1) else rows
    if (dataRows.isEmpty()) return null

    val resolvedTitleCol: Int
    val resolvedUnitCol: Int
    val resolvedTotalCol: Int
    val resolvedQtyCol: Int
    val resolvedUrlCol: Int

    if (hasHeader) {
      resolvedTitleCol = titleCol
      resolvedUnitCol = unitCol
      resolvedTotalCol = totalCol
      resolvedQtyCol = qtyCol
      resolvedUrlCol = urlCol
    } else {
      val colCount = dataRows.maxOfOrNull { it.size } ?: return null
      if (colCount < 2) return null
      resolvedUrlCol = (0 until colCount).firstOrNull { col ->
        dataRows.count { row -> row.getOrNull(col)?.contains("http", ignoreCase = true) == true } >= 1
      } ?: -1
      resolvedTotalCol = -1
      resolvedUnitCol = (0 until colCount).firstOrNull { col ->
        col != resolvedUrlCol && dataRows.count { row ->
          val cell = row.getOrNull(col)?.trim().orEmpty()
          currencyPriceRegex.containsMatchIn(cell) || (cell.matches(Regex("""\d+[.,]\d{2}""")) && CoolOffCalculators.parsePriceToCents(cell) != null)
        } >= (dataRows.size + 1) / 2
      } ?: return null
      resolvedQtyCol = (0 until colCount).firstOrNull { col ->
        col != resolvedUrlCol && col != resolvedUnitCol && dataRows.all { row ->
          val cell = row.getOrNull(col)?.trim().orEmpty()
          cell.isEmpty() || cell.toIntOrNull() in 1..99
        } && dataRows.any { row -> row.getOrNull(col)?.trim()?.toIntOrNull() != null }
      } ?: -1
      resolvedTitleCol = (0 until colCount)
        .filter { it != resolvedUrlCol && it != resolvedUnitCol && it != resolvedQtyCol }
        .maxByOrNull { col -> dataRows.sumOf { it.getOrNull(col)?.trim()?.length ?: 0 } }
        ?: return null
    }

    val results = mutableListOf<CartImportItem>()
    for (row in dataRows) {
      val rawTitle = row.getOrNull(resolvedTitleCol)?.trim().orEmpty()
      if (isCsvSummaryRow(rawTitle)) continue
      val rawUrl = row.getOrNull(resolvedUrlCol)?.trim().orEmpty()
        .ifEmpty { row.firstOrNull { urlRegex.containsMatchIn(it) }?.let { urlRegex.find(it)?.value }.orEmpty() }
      val qty = row.getOrNull(resolvedQtyCol)?.trim()
        ?.replace(Regex("""[x×]""", RegexOption.IGNORE_CASE), "")
        ?.trim()?.toIntOrNull()?.takeIf { it in 1..999 } ?: 1

      val totalHeaderIsCents = hasHeader && resolvedTotalCol >= 0 && headerRow[resolvedTotalCol].contains("cent")
      val unitHeaderIsCents = hasHeader && resolvedUnitCol >= 0 && headerRow[resolvedUnitCol].contains("cent")

      val explicitTotal = row.getOrNull(resolvedTotalCol)?.trim()?.let { cell ->
        parseCellPrice(cell, unitIsCents = totalHeaderIsCents)
      }
      val unitPrice = row.getOrNull(resolvedUnitCol)?.trim()?.let { cell ->
        parseCellPrice(cell, unitIsCents = unitHeaderIsCents)
      } ?: 0L

      val item = buildItem(
        index = results.size,
        rawTitle = rawTitle,
        unitCents = unitPrice,
        quantity = qty,
        explicitTotalCents = explicitTotal,
        rawUrl = rawUrl,
        locale = locale,
      ) ?: continue
      results.add(item)
    }
    return results
  }

  private fun matchHeaderCol(
    headerRow: List<String>,
    exact: Set<String>,
    substrings: List<String>,
    exclude: Set<Int> = emptySet(),
  ): Int {
    val exactIdx = headerRow.withIndex().firstOrNull { (idx, col) ->
      idx !in exclude && col in exact
    }?.index
    if (exactIdx != null) return exactIdx
    return headerRow.withIndex().firstOrNull { (idx, col) ->
      idx !in exclude && substrings.any { kw -> col.contains(kw) }
    }?.index ?: -1
  }

  private fun isSummaryText(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    val lower = trimmed.lowercase(Locale.ROOT)
    return summaryLineKeywords.any { lower.contains(it) } ||
      summaryPrefixRegex.containsMatchIn(trimmed)
  }

  private fun isCsvSummaryRow(titleCell: String): Boolean {
    val trimmed = titleCell.trim()
    if (trimmed.isEmpty()) return false
    val lower = trimmed.lowercase(Locale.ROOT)
    return summaryLineKeywords.any { lower.startsWith(it) || lower == it } ||
      summaryPrefixRegex.containsMatchIn(trimmed)
  }

  private fun parseCellPrice(cell: String, unitIsCents: Boolean): Long? {
    val trimmed = cell.trim()
    if (trimmed.isEmpty()) return null
    if (unitIsCents) {
      val cleaned = trimmed.replace(Regex("""\s+"""), "").replace(',', '.')
      cleaned.toLongOrNull()?.let { return it.takeIf { v -> v in 1L..MAX_PRICE_CENTS } }
      val asDouble = cleaned.toDoubleOrNull() ?: return null
      if (!asDouble.isFinite() || asDouble <= 0.0) return null
      return asDouble.roundToLong().takeIf { it in 1L..MAX_PRICE_CENTS }
    }
    return CoolOffCalculators.parsePriceToCents(trimmed)?.takeIf { it > 0L }
  }

  private fun detectDelimiter(sampleLines: List<String>): Char? {
    val candidates = listOf('\t', ';', ',')
    for (delim in candidates) {
      val counts = sampleLines.map { splitCsvLine(it, delim).size }
      val first = counts.first()
      val requiredMatches = sampleLines.size.coerceAtMost(3).coerceAtLeast(2)
      if (
        first >= 2 &&
        counts.count { it == first } >= requiredMatches &&
        counts.count { it >= 2 } >= (sampleLines.size + 1) / 2
      ) {
        return delim
      }
    }
    return null
  }

  internal fun splitCsvLine(line: String, delimiter: Char): List<String> {
    val fields = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
      val ch = line[i]
      when {
        ch == '"' -> {
          if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
            current.append('"')
            i += 1
          } else {
            inQuotes = !inQuotes
          }
        }
        ch == delimiter && !inQuotes -> {
          fields.add(current.toString().trim())
          current.setLength(0)
        }
        else -> current.append(ch)
      }
      i += 1
    }
    fields.add(current.toString().trim())
    return fields
  }

  private fun parseFreeText(input: String, locale: Locale): List<CartImportItem> {
    val rawLines = input.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    val results = mutableListOf<CartImportItem>()
    var pendingTitle: String? = null
    var pendingUrl = ""
    var pendingQty = 1

    for (line in rawLines) {
      if (isSummaryText(line)) {
        pendingTitle = null
        pendingUrl = ""
        pendingQty = 1
        continue
      }

      val qtyOnlyMatch = standaloneQtyRegex.matchEntire(line)
      if (qtyOnlyMatch != null) {
        pendingQty = qtyOnlyMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
        continue
      }

      val urlMatch = urlRegex.find(line)?.value.orEmpty()
      val withoutUrl = if (urlMatch.isNotEmpty()) line.replace(urlMatch, "").trim() else line

      val standalonePrice = standalonePriceRegex.matchEntire(withoutUrl)
      if (standalonePrice != null) {
        val rawPrice = standalonePrice.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty()
        val cents = CoolOffCalculators.parsePriceToCents(rawPrice) ?: 0L
        if (cents > 0L && (pendingTitle != null || pendingUrl.isNotEmpty())) {
          buildItem(
            index = results.size,
            rawTitle = pendingTitle.orEmpty(),
            unitCents = cents,
            quantity = pendingQty,
            explicitTotalCents = null,
            rawUrl = pendingUrl.ifEmpty { urlMatch },
            locale = locale,
          )?.let { results.add(it) }
          pendingTitle = null
          pendingUrl = ""
          pendingQty = 1
        }
        continue
      }

      val priceMatch = currencyPriceRegex.find(withoutUrl)
      if (priceMatch != null) {
        val rawPrice = priceMatch.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty()
        val cents = CoolOffCalculators.parsePriceToCents(rawPrice) ?: 0L
        var titleCandidate = currencyPriceRegex.replace(withoutUrl, "")
          .replace(leadingBulletRegex, "")
          .trim(' ', '-', '–', '—', '|', ':', '\t', ',')

        var qty = 1
        var hasExplicitQty = false
        leadingQtyRegex.matchEntire(titleCandidate)?.let { m ->
          qty = m.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
          hasExplicitQty = true
          titleCandidate = m.groupValues[2].trim()
        }
        trailingQtyRegex.find(titleCandidate)?.let { m ->
          qty = m.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: qty
          hasExplicitQty = true
          titleCandidate = titleCandidate.removeRange(m.range).trim()
        }

        val effectiveTitle = titleCandidate.ifBlank { pendingTitle.orEmpty() }
        val effectiveUrl = urlMatch.ifEmpty { pendingUrl }
        if (cents > 0L && (effectiveTitle.isNotBlank() || effectiveUrl.isNotBlank())) {
          buildItem(
            index = results.size,
            rawTitle = effectiveTitle,
            unitCents = cents,
            quantity = if (hasExplicitQty) qty else pendingQty,
            explicitTotalCents = null,
            rawUrl = effectiveUrl,
            locale = locale,
          )?.let { results.add(it) }
          pendingTitle = null
          pendingUrl = ""
          pendingQty = 1
        }
        continue
      }

      // Line has no price yet: remember as candidate product title for a following price line
      if (urlMatch.isNotEmpty() && withoutUrl.isBlank()) {
        pendingUrl = urlMatch
        continue
      }
      val cleanedCandidate = withoutUrl
        .replace(leadingBulletRegex, "")
        .trim(' ', '-', '–', '—', '|', ':')
      val candidateLower = cleanedCandidate.lowercase(Locale.ROOT)
      val isNoise = cleanedCandidate.length < 3 ||
        noiseLineKeywords.any { candidateLower == it || candidateLower.startsWith("$it ") }
      if (!isNoise) {
        var qty = 1
        var titlePart = cleanedCandidate
        leadingQtyRegex.matchEntire(titlePart)?.let { m ->
          qty = m.groupValues[1].toIntOrNull()?.coerceIn(1, 999) ?: 1
          titlePart = m.groupValues[2].trim()
        }
        val carriedUrl = when {
          urlMatch.isNotEmpty() -> urlMatch
          pendingTitle == null -> pendingUrl
          else -> ""
        }
        pendingTitle = titlePart
        pendingUrl = carriedUrl
        pendingQty = qty
      }
    }

    return results
  }

  /**
   * Minimal pure-Kotlin RFC 8259 JSON parser so JSON cart imports work identically
   * on Android devices and plain JVM unit tests without extra dependencies.
   */
  private class MiniJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
      skipWs()
      if (pos >= src.length) error("Unexpected end of JSON")
      return when (src[pos]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't' -> { consumeLiteral("true"); true }
        'f' -> { consumeLiteral("false"); false }
        'n' -> { consumeLiteral("null"); null }
        else -> parseNumber()
      }
    }

    private fun parseObject(): Map<String, Any?> {
      pos++ // '{'
      val map = LinkedHashMap<String, Any?>()
      skipWs()
      if (pos < src.length && src[pos] == '}') {
        pos++
        return map
      }
      while (pos < src.length) {
        skipWs()
        if (pos < src.length && src[pos] == '}') {
          pos++
          return map
        }
        val key = parseString()
        skipWs()
        if (pos >= src.length || src[pos] != ':') error("Expected ':'")
        pos++
        val value = parseValue()
        map[key] = value
        skipWs()
        if (pos >= src.length) break
        when (src[pos]) {
          ',' -> pos++
          '}' -> { pos++; return map }
          else -> error("Expected ',' or '}'")
        }
      }
      return map
    }

    private fun parseArray(): List<Any?> {
      pos++ // '['
      val list = mutableListOf<Any?>()
      skipWs()
      if (pos < src.length && src[pos] == ']') {
        pos++
        return list
      }
      while (pos < src.length) {
        skipWs()
        if (pos < src.length && src[pos] == ']') {
          pos++
          return list
        }
        list.add(parseValue())
        skipWs()
        if (pos >= src.length) break
        when (src[pos]) {
          ',' -> pos++
          ']' -> { pos++; return list }
          else -> error("Expected ',' or ']'")
        }
      }
      return list
    }

    private fun parseString(): String {
      if (pos >= src.length || src[pos] != '"') error("Expected '\"'")
      pos++
      val sb = StringBuilder()
      while (pos < src.length) {
        val ch = src[pos++]
        when {
          ch == '"' -> return sb.toString()
          ch == '\\' && pos < src.length -> {
            when (val esc = src[pos++]) {
              '"', '\\', '/' -> sb.append(esc)
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (pos + 4 <= src.length) {
                  val hex = src.substring(pos, pos + 4)
                  hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                  pos += 4
                }
              }
              else -> sb.append(esc)
            }
          }
          else -> sb.append(ch)
        }
      }
      error("Unterminated string")
    }

    private fun parseNumber(): Number {
      val start = pos
      if (pos < src.length && src[pos] == '-') pos++
      while (pos < src.length && src[pos] in '0'..'9') pos++
      var isFloat = false
      if (pos < src.length && src[pos] == '.') {
        isFloat = true
        pos++
        while (pos < src.length && src[pos] in '0'..'9') pos++
      }
      if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
        isFloat = true
        pos++
        if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
        while (pos < src.length && src[pos] in '0'..'9') pos++
      }
      val token = src.substring(start, pos)
      return if (isFloat) {
        token.toDouble()
      } else {
        token.toLongOrNull() ?: token.toDouble()
      }
    }

    private fun consumeLiteral(lit: String) {
      if (!src.startsWith(lit, pos)) error("Expected $lit")
      pos += lit.length
    }

    private fun skipWs() {
      while (pos < src.length && src[pos] <= ' ') pos++
    }
  }
}
