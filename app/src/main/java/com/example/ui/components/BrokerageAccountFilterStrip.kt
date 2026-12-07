package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BrokerageAccount

@Composable
fun BrokerageAccountFilterStrip(
  accounts: List<BrokerageAccount>,
  selectedAccountId: String,
  onSelectAccount: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (accounts.size <= 1) return

  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilterChip(
      selected = selectedAccountId.isBlank(),
      onClick = { onSelectAccount("") },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.AccountBalance,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      },
      label = {
        Text(
          text = "All Accounts (${accounts.size})",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (selectedAccountId.isBlank()) FontWeight.Bold else FontWeight.Medium,
        )
      },
      shape = RoundedCornerShape(100.dp),
      modifier = Modifier.testTag("account_filter_all"),
    )

    accounts.forEach { account ->
      val selected = selectedAccountId == account.id
      FilterChip(
        selected = selected,
        onClick = { onSelectAccount(if (selected) "" else account.id) },
        leadingIcon = {
          Box(
            modifier =
              Modifier.size(10.dp).clip(CircleShape).background(Color(account.colorHex))
          )
        },
        label = {
          Text(
            text = account.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          )
        },
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("account_filter_${account.id}"),
      )
    }
  }
}
