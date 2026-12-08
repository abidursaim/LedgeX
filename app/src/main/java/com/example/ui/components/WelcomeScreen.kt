package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CountryMarketProfile
import com.example.domain.CountrySuggestionsCatalog
import com.example.ui.theme.StockFolioThemeTokens

@Composable
fun WelcomeOnboardingOverlay(
  initialCountryCode: String = CountrySuggestionsCatalog.detectCountryCode(),
  onSelectCurrencyForCountry: (currencySymbol: String) -> Unit = {},
  onOpenMarketTerms: () -> Unit = {},
  onComplete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var currentStep by remember { mutableIntStateOf(0) }
  var selectedCountryCode by remember { mutableStateOf(initialCountryCode) }
  val countryProfile =
    remember(selectedCountryCode) { CountrySuggestionsCatalog.resolveProfile(selectedCountryCode) }
  val supportedCountries = remember { CountrySuggestionsCatalog.supportedCountries() }

  Surface(
    color = MaterialTheme.colorScheme.background,
    modifier = modifier.fillMaxSize().testTag("welcome_screen"),
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      Column(
        modifier =
          Modifier.widthIn(max = 680.dp)
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top Header Bar with Brand & Skip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_ledgex_monogram),
              contentDescription = "Ledgex logo",
              modifier = Modifier.size(34.dp).clip(CircleShape),
            )
            Column {
              Text(
                text = "Ledgex",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Step ${currentStep + 1} of 3",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          TextButton(
            onClick = onComplete,
            modifier = Modifier.testTag("welcome_skip_button"),
          ) {
            Text("Skip")
          }
        }

        // Scrollable Step Content
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)) {
          AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
              val forward = targetState >= initialState
              (fadeIn(tween(240)) +
                slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) {
                  if (forward) it / 4 else -it / 4
                })
                .togetherWith(
                  fadeOut(tween(180)) +
                    slideOutHorizontally(tween(200)) { if (forward) -it / 5 else it / 5 }
                )
            },
            label = "welcomeStepAnimation",
          ) { step ->
            when (step) {
              0 -> WelcomeOverviewStep(profile = countryProfile)
              1 ->
                WelcomeRegionalSuggestionsStep(
                  selectedCountryCode = selectedCountryCode,
                  supportedCountries = supportedCountries,
                  profile = countryProfile,
                  onSelectCountry = { code ->
                    selectedCountryCode = code
                    val chosen = CountrySuggestionsCatalog.resolveProfile(code)
                    onSelectCurrencyForCountry(chosen.currencySymbol)
                  },
                )
              else ->
                WelcomeSecurityAndTermsStep(
                  onOpenMarketTerms = onOpenMarketTerms,
                )
            }
          }
        }

        // Bottom Controls: Step Indicator Dots + Navigation Buttons
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(3) { idx ->
              val active = idx == currentStep
              Box(
                modifier =
                  Modifier.padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(if (active) 24.dp else 8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(
                      if (active) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant
                    )
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (currentStep > 0) {
              OutlinedButton(
                onClick = { currentStep-- },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.height(50.dp).testTag("welcome_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Back")
              }
            }

            Button(
              onClick = {
                if (currentStep < 2) currentStep++ else onComplete()
              },
              shape = RoundedCornerShape(100.dp),
              modifier =
                Modifier.weight(1f)
                  .height(50.dp)
                  .testTag(
                    if (currentStep < 2) "welcome_next_button" else "welcome_get_started_button"
                  ),
            ) {
              Text(
                text = if (currentStep < 2) "Continue" else "Get Started",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.size(6.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WelcomeOverviewStep(profile: CountryMarketProfile) {
  val financial = StockFolioThemeTokens.financial
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(28.dp))
          .background(Brush.linearGradient(listOf(financial.heroStart, financial.heroEnd)))
          .padding(22.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(100.dp),
        ) {
          Text(
            text = "WELCOME TO LEDGEX",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Text(
          text = "Your Offline-First Stock Portfolio & Market Ledger",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
        Text(
          text =
            "Track every deposit, trade, commission, and live market price across multiple exchanges and brokerage accounts — stored locally on your device.",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.86f),
        )
      }
    }

    WelcomeFeatureCard(
      icon = Icons.Rounded.Storage,
      title = "Multi-Exchange Offline Databases",
      description =
        "Pull DSE, CSE, NASDAQ, NYSE or custom stock lists once so lookup, autocomplete, and historical price snapshots work even offline.",
    )
    WelcomeFeatureCard(
      icon = Icons.Rounded.Insights,
      title = "Realized, Unrealized & Fee Analytics",
      description =
        "Automatic weighted cost basis, net equity curve charts, sector/category breakdowns, win rate, and capital deployment.",
    )
    WelcomeFeatureCard(
      icon = Icons.Rounded.Public,
      title = "Detected Region: ${profile.countryName} (${profile.currencySymbol})",
      description =
        "Ledgex automatically tailors your default currency, local stock exchanges, and popular brokerage suggestions.",
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeRegionalSuggestionsStep(
  selectedCountryCode: String,
  supportedCountries: List<CountryMarketProfile>,
  profile: CountryMarketProfile,
  onSelectCountry: (String) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Tailored to Your Country",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          "Choose your region to tailor exchange databases, currency (${profile.currencySymbol} ${profile.currencyCode}), and suggested brokerage firms.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      supportedCountries.forEach { country ->
        FilterChip(
          selected = country.countryCode.equals(selectedCountryCode, ignoreCase = true),
          onClick = { onSelectCountry(country.countryCode) },
          label = { Text("${country.countryName} (${country.currencySymbol})") },
          shape = RoundedCornerShape(100.dp),
          modifier = Modifier.testTag("welcome_country_${country.countryCode.lowercase()}"),
        )
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Storage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Suggested Exchanges (${profile.countryName})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        profile.suggestedExchanges.forEach { ex ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = ex.code,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = ex.displayName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = ex.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccountBalance,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Popular Brokerage Firms",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          profile.suggestedBrokers.forEach { broker ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(100.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            ) {
              Text(
                text = broker.name,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
        Text(
          text = "You can pick any broker in one tap when adding Brokerage Accounts in Settings, and add or remove any exchange database anytime.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun WelcomeSecurityAndTermsStep(
  onOpenMarketTerms: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = "Private Backups & Market Glossary",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          "Protect your portfolio, back up on your terms, and master key market metrics.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    WelcomeFeatureCard(
      icon = Icons.Rounded.Fingerprint,
      title = "Biometric App Lock & Local Backups",
      description =
        "Lock your portfolio with Fingerprint or Face Unlock, schedule automated local folder backups, or sync privately with Google Drive & WebDAV.",
    )

    WelcomeFeatureCard(
      icon = Icons.Rounded.CheckCircle,
      title = "Manage Databases Your Way",
      description =
        "Remove any preset or custom exchange database anytime with a single tap, or add new local and remote feeds inside Offline Markets DB.",
    )

    Surface(
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "New to Market Terms?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text =
            "Explore plain-English guides for LTP, YCP, CloseP, A/B/N/Z categories, CASPI, Cost Basis, and Realized vs Unrealized P/L.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = onOpenMarketTerms,
          shape = RoundedCornerShape(100.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.testTag("welcome_market_terms_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text("Browse Stock Market Terms")
        }
      }
    }
  }
}

@Composable
private fun WelcomeFeatureCard(
  icon: ImageVector,
  title: String,
  description: String,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
