package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImpulseMood
import com.example.data.UserSettings
import com.example.domain.CartImportFormat
import com.example.domain.CartImportItem
import com.example.domain.CartImportParser
import com.example.domain.CoolOffCalculators
import com.example.ui.theme.MonoMediumStyle
import java.util.Locale

private val cartCooldownOptions = listOf(24, 48, 72, 168, 336, 720)
private const val MAX_FILE_BYTES = 512 * 1024
private const val MAX_CART_PRICE_CENTS = 100_000_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartImportSheet(
  settings: UserSettings,
  initialRawText: String? = null,
  importNonce: Int = 0,
  onDismiss: () -> Unit,
  onConfirmImport: (items: List<CartImportItem>, cooldownHours: Int, mood: ImpulseMood) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var usePasteTab by rememberSaveable { mutableStateOf(!initialRawText.isNullOrBlank()) }
  var rawInput by rememberSaveable { mutableStateOf(initialRawText.orEmpty()) }
  val initialParsed = remember {
    if (!initialRawText.isNullOrBlank()) CartImportParser.parse(initialRawText) else null
  }
  var parsedFormat by remember { mutableStateOf(initialParsed?.format) }
  var parsedItems by remember { mutableStateOf(initialParsed?.items.orEmpty()) }
  var cooldownHours by rememberSaveable(settings.defaultCooldownHours) {
    mutableIntStateOf(settings.defaultCooldownHours)
  }
  var userPickedCooldown by rememberSaveable { mutableStateOf(false) }
  var expandedItemId by remember { mutableStateOf<Int?>(null) }
  var editingPriceText by remember { mutableStateOf("") }
  var appliedNonce by rememberSaveable { mutableIntStateOf(importNonce) }

  fun formatUnitPriceForInput(unitPriceCents: Long): String {
    if (unitPriceCents <= 0L) return ""
    return String.format(Locale.getDefault(), "%.2f", unitPriceCents / 100.0)
  }

  fun openInlineEditor(item: CartImportItem) {
    if (expandedItemId == item.id) {
      expandedItemId = null
    } else {
      expandedItemId = item.id
      editingPriceText = formatUnitPriceForInput(item.unitPriceCents)
    }
  }

  fun applyRawText(text: String) {
    rawInput = text
    expandedItemId = null
    editingPriceText = ""
    userPickedCooldown = false
    if (text.isBlank()) {
      parsedItems = emptyList()
      parsedFormat = null
      return
    }
    val result = CartImportParser.parse(text)
    parsedItems = result.items
    parsedFormat = result.format
  }

  LaunchedEffect(importNonce, initialRawText) {
    if (!initialRawText.isNullOrBlank() && importNonce != appliedNonce) {
      usePasteTab = true
      applyRawText(initialRawText)
      appliedNonce = importNonce
    }
  }

  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          CartImportParser.readStreamBounded(stream, MAX_FILE_BYTES)
        } ?: error("Empty stream")
      }.onSuccess { content ->
        applyRawText(content)
      }.onFailure {
        onShowToast(context.getString(R.string.cart_file_read_error))
      }
    }
  }

  val selectedItems = remember(parsedItems) {
    parsedItems.filter { it.selected && it.totalPriceCents > 0L }
  }
  val selectedTotalCents = remember(selectedItems) {
    selectedItems.sumOf { it.totalPriceCents }
  }
  val isAutoCooldownActive = settings.autoCooldownByPrice && !userPickedCooldown && selectedTotalCents > 0L
  LaunchedEffect(selectedTotalCents, settings.autoCooldownByPrice, settings.defaultCooldownHours, userPickedCooldown) {
    if (settings.autoCooldownByPrice && !userPickedCooldown) {
      cooldownHours = if (selectedTotalCents > 0L) {
        CoolOffCalculators.recommendedCooldownHoursForPrice(selectedTotalCents)
      } else {
        settings.defaultCooldownHours
      }
    }
  }
  val allPricedSelected = remember(parsedItems) {
    val priced = parsedItems.filter { it.totalPriceCents > 0L }
    priced.isNotEmpty() && priced.all { it.selected }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.ShoppingCart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = stringResource(R.string.cart_title),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.cart_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.action_close),
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = !usePasteTab,
          onClick = { usePasteTab = false },
          leadingIcon = {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(stringResource(R.string.cart_tab_file)) },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("cart_tab_file"),
        )
        FilterChip(
          selected = usePasteTab,
          onClick = { usePasteTab = true },
          leadingIcon = {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(stringResource(R.string.cart_tab_paste)) },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("cart_tab_paste"),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))
      if (!usePasteTab) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            FilledTonalButton(
              onClick = {
                filePickerLauncher.launch(
                  arrayOf(
                    "text/csv",
                    "text/comma-separated-values",
                    "text/tab-separated-values",
                    "application/json",
                    "text/plain",
                    "*/*",
                  ),
                )
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("cart_pick_file_button"),
            ) {
              Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(stringResource(R.string.cart_pick_file_cta))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.cart_pick_file_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        OutlinedTextField(
          value = rawInput,
          onValueChange = { applyRawText(it) },
          label = { Text(stringResource(R.string.cart_paste_label)) },
          placeholder = { Text(stringResource(R.string.cart_paste_placeholder)) },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_paste_input"),
        )
        Spacer(modifier = Modifier.height(6.dp))
        TextButton(
          onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = clipboard?.primaryClip
              ?.takeIf { it.itemCount > 0 }
              ?.getItemAt(0)
              ?.coerceToText(context)
              ?.toString()
              .orEmpty()
            if (clipText.isBlank()) {
              onShowToast(context.getString(R.string.cart_clipboard_empty))
            } else {
              applyRawText(clipText)
            }
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("cart_paste_clipboard_button"),
        ) {
          Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.cart_paste_clipboard_cta))
        }
      }

      AnimatedVisibility(visible = parsedItems.isNotEmpty()) {
        Column(modifier = Modifier.padding(top = 12.dp)) {
          val formattedTotal = CoolOffCalculators.formatMoney(selectedTotalCents, settings.currencySymbol)
          val workTime = CoolOffCalculators.formatWorkTime(selectedTotalCents, settings.hourlyWageCents)
          val budgetHint = if (settings.budgetMode && selectedTotalCents > 0L) {
            CoolOffCalculators.formatBudgetShareHint(selectedTotalCents, settings.freeMonthlyBudgetCents)
          } else {
            null
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (budgetHint != null) {
                    stringResource(R.string.cart_summary_budget, selectedItems.size, formattedTotal, budgetHint)
                  } else {
                    stringResource(R.string.cart_summary_header, selectedItems.size, formattedTotal, workTime)
                  },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
                parsedFormat?.let { fmt ->
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                  ) {
                    Text(
                      text = stringResource(R.string.cart_format_badge, fmt.name),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              if (selectedItems.size >= 2) {
                Spacer(modifier = Modifier.height(4.dp))
                val totalWorkMins = CoolOffCalculators.workMinutesFor(selectedTotalCents, settings.hourlyWageCents)
                Text(
                  text = stringResource(
                    if (totalWorkMins >= 480L) R.string.cart_roast_big else R.string.cart_roast_multi,
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
              }
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(
              onClick = {
                val target = !allPricedSelected
                parsedItems = parsedItems.map { item ->
                  if (item.totalPriceCents > 0L) item.copy(selected = target) else item
                }
              },
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text(
                stringResource(if (allPricedSelected) R.string.cart_select_none else R.string.cart_select_all),
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            parsedItems.forEach { item ->
              val hasPrice = item.totalPriceCents > 0L
              val isExpanded = expandedItemId == item.id
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (item.selected && hasPrice) {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                } else {
                  MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                  width = 1.dp,
                  color = when {
                    isExpanded -> MaterialTheme.colorScheme.primary
                    item.selected && hasPrice -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                  },
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    if (!hasPrice) {
                      openInlineEditor(item)
                    } else {
                      parsedItems = parsedItems.map {
                        if (it.id == item.id) it.copy(selected = !it.selected) else it
                      }
                    }
                  },
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Checkbox(
                      checked = item.selected && hasPrice,
                      enabled = hasPrice,
                      onCheckedChange = { checked ->
                        parsedItems = parsedItems.map {
                          if (it.id == item.id) it.copy(selected = checked) else it
                        }
                      },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        if (item.quantity > 1) {
                          Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                          ) {
                            Text(
                              text = stringResource(R.string.cart_qty_badge, item.quantity),
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onPrimaryContainer,
                              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                          }
                        }
                        Text(
                          text = item.title,
                          style = MaterialTheme.typography.titleSmall,
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                          modifier = Modifier.weight(1f),
                        )
                      }
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          imageVector = categoryIcon(item.category),
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(13.dp),
                        )
                        Text(
                          text = if (hasPrice) {
                            item.category.label
                          } else {
                            stringResource(R.string.cart_missing_price_tap_hint)
                          },
                          style = MaterialTheme.typography.labelSmall,
                          color = if (hasPrice) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                          } else {
                            MaterialTheme.colorScheme.secondary
                          },
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (hasPrice) {
                        CoolOffCalculators.formatMoney(item.totalPriceCents, settings.currencySymbol)
                      } else {
                        stringResource(R.string.cart_missing_price)
                      },
                      style = MonoMediumStyle,
                      color = if (hasPrice) {
                        MaterialTheme.colorScheme.onSurface
                      } else {
                        MaterialTheme.colorScheme.error
                      },
                    )
                    IconButton(
                      onClick = { openInlineEditor(item) },
                      modifier = Modifier.testTag("cart_edit_item_${item.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_edit_cart_item),
                        tint = if (isExpanded) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }

                  AnimatedVisibility(visible = isExpanded) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    ) {
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                      Spacer(modifier = Modifier.height(10.dp))
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        OutlinedTextField(
                          value = editingPriceText,
                          onValueChange = { input ->
                            editingPriceText = input
                            val parsedUnit = CoolOffCalculators.parsePriceToCents(input)
                              ?.coerceIn(0L, MAX_CART_PRICE_CENTS) ?: 0L
                            val newTotal = (parsedUnit * item.quantity.toLong())
                              .coerceAtMost(MAX_CART_PRICE_CENTS)
                            parsedItems = parsedItems.map { current ->
                              if (current.id == item.id) {
                                val wasUnpriced = current.totalPriceCents <= 0L
                                current.copy(
                                  unitPriceCents = parsedUnit,
                                  totalPriceCents = newTotal,
                                  selected = if (newTotal <= 0L) false else if (wasUnpriced) true else current.selected,
                                )
                              } else {
                                current
                              }
                            }
                          },
                          label = {
                            Text(stringResource(R.string.cart_edit_unit_price_label, settings.currencySymbol))
                          },
                          singleLine = true,
                          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                          modifier = Modifier
                            .weight(1f)
                            .testTag("cart_edit_price_${item.id}"),
                        )
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          IconButton(
                            onClick = {
                              val nextQty = (item.quantity - 1).coerceAtLeast(1)
                              parsedItems = parsedItems.map { current ->
                                if (current.id == item.id) {
                                  val newTotal = (current.unitPriceCents * nextQty.toLong())
                                    .coerceAtMost(MAX_CART_PRICE_CENTS)
                                  current.copy(quantity = nextQty, totalPriceCents = newTotal)
                                } else {
                                  current
                                }
                              }
                            },
                            enabled = item.quantity > 1,
                            modifier = Modifier.testTag("cart_qty_minus_${item.id}"),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Remove,
                              contentDescription = stringResource(R.string.cd_decrease_quantity),
                              modifier = Modifier.size(18.dp),
                            )
                          }
                          Text(
                            text = "${item.quantity}×",
                            style = MonoMediumStyle,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                          )
                          IconButton(
                            onClick = {
                              val nextQty = (item.quantity + 1).coerceAtMost(99)
                              parsedItems = parsedItems.map { current ->
                                if (current.id == item.id) {
                                  val newTotal = (current.unitPriceCents * nextQty.toLong())
                                    .coerceAtMost(MAX_CART_PRICE_CENTS)
                                  current.copy(quantity = nextQty, totalPriceCents = newTotal)
                                } else {
                                  current
                                }
                              }
                            },
                            enabled = item.quantity < 99,
                            modifier = Modifier.testTag("cart_qty_plus_${item.id}"),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Add,
                              contentDescription = stringResource(R.string.cd_increase_quantity),
                              modifier = Modifier.size(18.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = stringResource(R.string.add_cooldown_heading),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (isAutoCooldownActive) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
              ) {
                Text(
                  text = stringResource(R.string.add_auto_cooldown_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            cartCooldownOptions.forEach { hours ->
              FilterChip(
                selected = cooldownHours == hours,
                onClick = {
                  cooldownHours = hours
                  userPickedCooldown = true
                },
                label = { Text(CoolOffCalculators.formatCooldownLabel(hours)) },
                modifier = Modifier.heightIn(min = 48.dp),
              )
            }
          }
        }
      }

      if (parsedItems.isEmpty() && rawInput.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.cart_empty_parsed),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(18.dp))
      val durationLabel = CoolOffCalculators.formatCooldownLabel(cooldownHours)
      val totalLabel = CoolOffCalculators.formatMoney(selectedTotalCents, settings.currencySymbol)
      Button(
        onClick = {
          onConfirmImport(selectedItems, cooldownHours, ImpulseMood.ANGEBOT)
        },
        enabled = selectedItems.isNotEmpty(),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .testTag("cart_confirm_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.AcUnit,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (selectedItems.size == 1) {
            stringResource(R.string.cart_confirm_single_cta, "$totalLabel · $durationLabel")
          } else {
            stringResource(R.string.cart_confirm_cta, selectedItems.size, "$totalLabel · $durationLabel")
          },
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
