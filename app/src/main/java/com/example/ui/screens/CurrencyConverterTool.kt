package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

private data class CurrencyOption(
  val code: String,
  val arabicName: String,
  val symbol: String,
  val defaultRatePerUsd: Double,
)

private val offlineCurrencies =
  listOf(
    CurrencyOption("USD", "دولار أمريكي", "$", 1.0),
    CurrencyOption("EGP", "جنيه مصري", "ج.م", 50.0),
    CurrencyOption("SAR", "ريال سعودي", "ر.س", 3.75),
    CurrencyOption("AED", "درهم إماراتي", "د.إ", 3.6725),
    CurrencyOption("EUR", "يورو", "€", 0.92),
    CurrencyOption("GBP", "جنيه إسترليني", "£", 0.79),
    CurrencyOption("KWD", "دينار كويتي", "د.ك", 0.307),
    CurrencyOption("QAR", "ريال قطري", "ر.ق", 3.64),
    CurrencyOption("JOD", "دينار أردني", "د.أ", 0.709),
    CurrencyOption("TRY", "ليرة تركية", "₺", 34.5),
  )

@Composable
internal fun CurrencyConverterToolView() {
  var amountText by remember { mutableStateOf("100") }
  var fromCode by remember { mutableStateOf("USD") }
  var toCode by remember { mutableStateOf("EGP") }
  var customRateText by remember { mutableStateOf("") }

  val fromCurrency = remember(fromCode) { offlineCurrencies.first { it.code == fromCode } }
  val toCurrency = remember(toCode) { offlineCurrencies.first { it.code == toCode } }

  val defaultPairRate =
    remember(fromCurrency, toCurrency) {
      toCurrency.defaultRatePerUsd / fromCurrency.defaultRatePerUsd
    }

  val customPairRate = customRateText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }
  val activeRate = customPairRate ?: defaultPairRate
  val amount = amountText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
  val convertedValue = amount * activeRate

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "يعمل بالكامل بدون إنترنت بأسعار مرجعية قابلة للتعديل",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }
    }

    item {
      OutlinedTextField(
        value = amountText,
        onValueChange = { if (it.length <= 14) amountText = it },
        label = { Text("المبلغ (${fromCurrency.arabicName})") },
        suffix = { Text(fromCurrency.code, fontWeight = FontWeight.SemiBold) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("currency_amount_input"),
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "من عملة",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(offlineCurrencies, key = { "from_${it.code}" }) { currency ->
            FilterChip(
              selected = fromCode == currency.code,
              onClick = {
                fromCode = currency.code
                customRateText = ""
              },
              label = { Text("${currency.code} • ${currency.arabicName}") },
              modifier = Modifier.testTag("currency_from_${currency.code}"),
            )
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          IconButton(
            onClick = {
              val oldFrom = fromCode
              fromCode = toCode
              toCode = oldFrom
              if (customPairRate != null && customPairRate > 0.0) {
                customRateText = formatRate(1.0 / customPairRate)
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("currency_swap_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SwapVert,
              contentDescription = "تبديل العملتين",
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "إلى عملة",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(offlineCurrencies, key = { "to_${it.code}" }) { currency ->
            FilterChip(
              selected = toCode == currency.code,
              onClick = {
                toCode = currency.code
                customRateText = ""
              },
              label = { Text("${currency.code} • ${currency.arabicName}") },
              modifier = Modifier.testTag("currency_to_${currency.code}"),
            )
          }
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth().testTag("currency_result_card"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${formatCurrency(amount)} ${fromCurrency.arabicName} يساوي",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          )
          Text(
            text = "${formatCurrency(convertedValue)} ${toCurrency.symbol}",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "سعر التحويل: 1 ${fromCurrency.code} = ${formatRate(activeRate)} ${toCurrency.code}" +
              if (customPairRate != null) " (مخصص)" else " (افتراضي)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "تعديل سعر الصرف يدوياً",
                style = MaterialTheme.typography.titleSmall,
              )
            }
            if (customRateText.isNotBlank()) {
              TextButton(
                onClick = { customRateText = "" },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("currency_reset_rate_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("الافتراضي")
              }
            }
          }

          OutlinedTextField(
            value = customRateText,
            onValueChange = { if (it.length <= 12) customRateText = it },
            placeholder = { Text(formatRate(defaultPairRate)) },
            label = { Text("1 ${fromCurrency.code} مقابل ${toCurrency.code}") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("currency_custom_rate_input"),
          )
        }
      }
    }

    item {
      Text(
        text = "مقارنة سريعة لباقي العملات",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
      )
    }

    val otherCurrencies = offlineCurrencies.filter { it.code != fromCode && it.code != toCode }
    items(otherCurrencies, key = { "compare_${it.code}" }) { target ->
      val usdAmount = amount / fromCurrency.defaultRatePerUsd
      val targetAmount = usdAmount * target.defaultRatePerUsd
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(target.arabicName, style = MaterialTheme.typography.titleSmall)
            Text(
              text = target.code,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = "${formatCurrency(targetAmount)} ${target.symbol}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

private fun formatCurrency(value: Double): String = String.format(Locale.US, "%,.2f", value)

private fun formatRate(value: Double): String =
  if (value >= 10.0) String.format(Locale.US, "%.2f", value)
  else String.format(Locale.US, "%.4f", value)
