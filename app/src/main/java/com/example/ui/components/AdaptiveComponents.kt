package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.graphics.StrokeCap
import com.example.model.AppThemeStyle
import com.example.ui.theme.KomiDisplayFontFamily
import com.example.ui.theme.KomiMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.StockFolioThemeTokens

@Immutable
data class AppNavItem(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String? = null,
)

@Composable
fun adaptiveContainerShape(
  materialShape: Shape,
  fluentCorner: Dp = 8.dp,
  komiCorner: Dp = 2.dp,
): Shape {
  val tokens = LocalDesignTokens.current
  return when (tokens.style) {
    AppThemeStyle.MATERIAL -> materialShape
    AppThemeStyle.FLUENT -> RoundedCornerShape(fluentCorner)
    AppThemeStyle.KOMI -> RoundedCornerShape(komiCorner)
  }
}

@Composable
fun adaptiveShape(
  materialCorner: Dp,
  fluentCorner: Dp = 8.dp,
  komiCorner: Dp = 2.dp,
): RoundedCornerShape {
  val tokens = LocalDesignTokens.current
  return when (tokens.style) {
    AppThemeStyle.MATERIAL -> RoundedCornerShape(materialCorner)
    AppThemeStyle.FLUENT -> RoundedCornerShape(fluentCorner)
    AppThemeStyle.KOMI -> RoundedCornerShape(komiCorner)
  }
}

@Composable
fun adaptivePillShape(
  materialCorner: Dp = 100.dp,
  fluentCorner: Dp = 4.dp,
  komiCorner: Dp = 2.dp,
): RoundedCornerShape {
  val tokens = LocalDesignTokens.current
  return when (tokens.style) {
    AppThemeStyle.MATERIAL -> RoundedCornerShape(materialCorner)
    AppThemeStyle.FLUENT -> RoundedCornerShape(fluentCorner)
    AppThemeStyle.KOMI -> RoundedCornerShape(komiCorner)
  }
}

@Composable
fun adaptiveFieldShape(materialCorner: Dp = 16.dp): RoundedCornerShape =
  adaptiveShape(materialCorner = materialCorner, fluentCorner = 4.dp, komiCorner = 2.dp)

@Composable
fun adaptiveFluentRimBrush(): Brush {
  val tokens = LocalDesignTokens.current
  return Brush.verticalGradient(
    colors =
      tokens.cardBorderGradientColors.ifEmpty {
        listOf(
          MaterialTheme.colorScheme.outlineVariant,
          MaterialTheme.colorScheme.outlineVariant,
        )
      }
  )
}

@Composable
fun adaptiveContainerBorder(
  materialBorder: BorderStroke? = null,
  selected: Boolean = false,
): BorderStroke? {
  val tokens = LocalDesignTokens.current
  return when (tokens.style) {
    AppThemeStyle.MATERIAL -> materialBorder
    AppThemeStyle.FLUENT ->
      if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      else BorderStroke(1.dp, adaptiveFluentRimBrush())
    AppThemeStyle.KOMI ->
      BorderStroke(
        width = if (selected) 2.dp else 1.5.dp,
        color = if (selected) MaterialTheme.colorScheme.primary else tokens.solidBorderColor,
      )
  }
}

fun Modifier.komiHardShadow(
  offsetDp: Dp = 3.dp,
  cornerRadius: Dp = 2.dp,
): Modifier = composed {
  val tokens = LocalDesignTokens.current
  if (tokens.style == AppThemeStyle.KOMI && offsetDp > 0.dp) {
    val shadowColor = tokens.hardShadowColor
    this.padding(end = offsetDp, bottom = offsetDp).drawBehind {
      val offsetPx = offsetDp.toPx()
      val radiusPx = cornerRadius.toPx()
      drawRoundRect(
        color = shadowColor,
        topLeft = Offset(offsetPx, offsetPx),
        size = size,
        cornerRadius = CornerRadius(radiusPx, radiusPx),
      )
    }
  } else {
    this
  }
}

fun Modifier.adaptiveClickable(
  enabled: Boolean = true,
  role: Role? = null,
  onClick: () -> Unit,
): Modifier = this.clickable(enabled = enabled, role = role, onClick = onClick)

@Composable
fun AppCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  selected: Boolean = false,
  materialShape: Shape = CardDefaults.shape,
  materialColors: CardColors = CardDefaults.cardColors(),
  materialContainerColor: Color? = null,
  materialContentColor: Color = Color.Unspecified,
  materialBorder: BorderStroke? = null,
  materialTonalElevation: Dp = 0.dp,
  materialShadowElevation: Dp = 0.dp,
  tintColor: Color? = null,
  fluentCornerRadius: Dp = 8.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      if (materialContainerColor != null) {
        val resolvedContentColor =
          if (materialContentColor != Color.Unspecified) materialContentColor
          else contentColorFor(materialContainerColor).let {
            if (it != Color.Unspecified) it else LocalContentColor.current
          }
        if (onClick != null) {
          Surface(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = materialShape,
            color = materialContainerColor,
            contentColor = resolvedContentColor,
            tonalElevation = materialTonalElevation,
            shadowElevation = materialShadowElevation,
            border = materialBorder,
          ) {
            Column(content = content)
          }
        } else {
          Surface(
            modifier = modifier,
            shape = materialShape,
            color = materialContainerColor,
            contentColor = resolvedContentColor,
            tonalElevation = materialTonalElevation,
            shadowElevation = materialShadowElevation,
            border = materialBorder,
          ) {
            Column(content = content)
          }
        }
      } else if (onClick != null) {
        Card(
          onClick = onClick,
          modifier = modifier,
          enabled = enabled,
          shape = materialShape,
          colors = materialColors,
          border = materialBorder,
          content = content,
        )
      } else {
        Card(
          modifier = modifier,
          shape = materialShape,
          colors = materialColors,
          border = materialBorder,
          content = content,
        )
      }
    }

    AppThemeStyle.FLUENT -> {
      val isInnerSubCard =
        fluentCornerRadius <= 6.dp ||
          tintColor == MaterialTheme.colorScheme.surfaceVariant ||
          tintColor == MaterialTheme.colorScheme.surfaceContainer
      val resolvedRadius = if (isInnerSubCard) tokens.borderRadiusLarge else tokens.borderRadiusXLarge
      val shape = RoundedCornerShape(resolvedRadius)
      val baseColor =
        when {
          tintColor != null -> tintColor
          isInnerSubCard -> if (tokens.isDark) Color(0xFF323232) else Color(0xFFF9F9F9)
          materialContainerColor != null -> materialContainerColor
          materialColors.containerColor != Color.Unspecified -> materialColors.containerColor
          else -> if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFFFFFFF)
        }
      val autoContent =
        contentColorFor(baseColor).let {
          if (it != Color.Unspecified) it else MaterialTheme.colorScheme.onSurface
        }
      val resolvedContentColor =
        if (materialContentColor != Color.Unspecified) materialContentColor else autoContent
      val hairlineColor =
        when {
          isInnerSubCard -> if (tokens.isDark) Color(0xFF3A3A3A) else Color(0xFFEBEBEB)
          else -> if (tokens.isDark) Color(0xFF3D3D3D) else Color(0xFFE5E5E5)
        }
      val resolvedBorder =
        if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, hairlineColor)
      val surfaceModifier =
        modifier
          .let { base ->
            if (!isInnerSubCard) {
              base.shadow(
                elevation = 2.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.04f),
                spotColor = Color.Black.copy(alpha = 0.06f),
              )
            } else base
          }
          .clip(shape)
          .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }
      Surface(
        color = baseColor,
        contentColor = resolvedContentColor,
        shape = shape,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = resolvedBorder,
        modifier = surfaceModifier,
      ) {
        Column(content = content)
      }
    }

    AppThemeStyle.KOMI -> {
      val shape = RoundedCornerShape(2.dp)
      val baseColor =
        tintColor
          ?: materialContainerColor
          ?: materialColors.containerColor.takeIf { it != Color.Unspecified }
          ?: MaterialTheme.colorScheme.surface
      val autoContent =
        contentColorFor(baseColor).let {
          if (it != Color.Unspecified) it else MaterialTheme.colorScheme.onSurface
        }
      val resolvedContentColor =
        if (materialContentColor != Color.Unspecified) materialContentColor else autoContent
      val resolvedBorder =
        BorderStroke(
          width = if (selected) 2.dp else 1.5.dp,
          color = if (selected) MaterialTheme.colorScheme.primary else tokens.solidBorderColor,
        )
      val surfaceModifier =
        modifier
          .komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
          .clip(shape)
          .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }
      Surface(
        color = baseColor,
        contentColor = resolvedContentColor,
        shape = shape,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = resolvedBorder,
        modifier = surfaceModifier,
      ) {
        Column(content = content)
      }
    }
  }
}

@Composable
fun AppSwitch(
  checked: Boolean,
  onCheckedChange: ((Boolean) -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
      )
    }

    AppThemeStyle.FLUENT -> {
      val trackColor by
        animateColorAsState(
          targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else if (tokens.isDark) Color(0xFF2C2C2C)
            else Color(0xFFF3F3F3),
          animationSpec = tween(durationMillis = 150),
          label = "fluentSwitchTrack",
        )
      val borderColor by
        animateColorAsState(
          targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else if (tokens.isDark) Color(0xFF9E9E9E)
            else Color(0xFF616161),
          animationSpec = tween(durationMillis = 150),
          label = "fluentSwitchBorder",
        )
      val thumbColor =
        if (checked) {
          if (tokens.isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
        } else {
          if (tokens.isDark) Color(0xFFCCCCCC) else Color(0xFF5D5D5D)
        }
      val thumbOffset by
        animateDpAsState(
          targetValue = if (checked) 23.dp else 3.dp,
          animationSpec = spring(stiffness = 650f),
          label = "fluentSwitchThumb",
        )

      val containerModifier =
        modifier
          .minimumInteractiveComponentSize()
          .alpha(if (enabled) 1f else 0.45f)
          .let {
            if (onCheckedChange != null) {
              it.toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
              )
            } else {
              it
            }
          }

      Box(modifier = containerModifier, contentAlignment = Alignment.Center) {
        Box(
          modifier =
            Modifier.width(40.dp)
              .height(20.dp)
              .clip(CircleShape)
              .background(trackColor)
              .border(width = 1.dp, color = borderColor, shape = CircleShape),
          contentAlignment = Alignment.CenterStart,
        ) {
          Box(
            modifier =
              Modifier.offset(x = thumbOffset)
                .size(14.dp)
                .clip(CircleShape)
                .background(thumbColor)
          )
        }
      }
    }

    AppThemeStyle.KOMI -> {
      val trackColor by
        animateColorAsState(
          targetValue =
            if (checked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
          animationSpec = tween(durationMillis = 120),
          label = "komiSwitchTrack",
        )
      val thumbOffset by
        animateDpAsState(
          targetValue = if (checked) 24.dp else 3.dp,
          animationSpec = spring(stiffness = 780f),
          label = "komiSwitchThumb",
        )
      val thumbColor = MaterialTheme.colorScheme.surface

      val containerModifier =
        modifier
          .minimumInteractiveComponentSize()
          .alpha(if (enabled) 1f else 0.45f)
          .let {
            if (onCheckedChange != null) {
              it.toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
              )
            } else {
              it
            }
          }

      Box(modifier = containerModifier, contentAlignment = Alignment.Center) {
        Box(
          modifier =
            Modifier.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp)
              .width(48.dp)
              .height(24.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(trackColor)
              .border(width = 2.dp, color = tokens.solidBorderColor, shape = RoundedCornerShape(2.dp)),
          contentAlignment = Alignment.CenterStart,
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.width(2.dp)
                  .height(8.dp)
                  .background(
                    if (checked) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    else Color.Transparent
                  )
            )
            Box(
              modifier =
                Modifier.size(7.dp)
                  .border(
                    1.5.dp,
                    if (!checked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    else Color.Transparent,
                    RoundedCornerShape(1.dp),
                  )
            )
          }
          Box(
            modifier =
              Modifier.offset(x = thumbOffset)
                .size(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(thumbColor)
                .border(width = 1.5.dp, color = tokens.solidBorderColor, shape = RoundedCornerShape(2.dp))
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
  title: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  navigationIcon: @Composable () -> Unit = {},
  actions: @Composable RowScope.() -> Unit = {},
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      TopAppBar(
        modifier = modifier,
        windowInsets = WindowInsets.statusBars,
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          ),
        navigationIcon = navigationIcon,
        title = title,
        actions = actions,
      )
    }

    AppThemeStyle.FLUENT -> {
      val topBarColor =
        (if (tokens.isDark) Color(0xFF202020) else Color(0xFFF3F3F3)).copy(alpha = 0.96f)
      Column(
        modifier =
          modifier
            .fillMaxWidth()
            .background(topBarColor)
            .statusBarsPadding()
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          navigationIcon()
          Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
            ProvideTextStyle(
              value =
                MaterialTheme.typography.titleLarge.copy(
                  fontSize = 18.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
            ) {
              title()
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        HorizontalDivider(
          thickness = 1.dp,
          color = tokens.barDividerColor,
        )
      }
    }

    AppThemeStyle.KOMI -> {
      Column(
        modifier =
          modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          navigationIcon()
          Box(
            modifier =
              Modifier.padding(start = 4.dp, end = 6.dp)
                .size(10.dp)
                .background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(1.dp))
                .border(1.5.dp, tokens.solidBorderColor, RoundedCornerShape(1.dp))
          )
          Box(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
            ProvideTextStyle(
              value =
                MaterialTheme.typography.titleLarge.copy(
                  fontFamily = KomiDisplayFontFamily,
                  fontSize = 20.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.4.sp,
                  color = MaterialTheme.colorScheme.onSurface,
                )
            ) {
              title()
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        HorizontalDivider(
          thickness = tokens.barDividerWidth,
          color = tokens.barDividerColor,
        )
      }
    }
  }
}

@Composable
fun AppNavigationBar(
  items: List<AppNavItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = StockFolioThemeTokens.financial.navBarContainer,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      NavigationBar(
        modifier = modifier,
        windowInsets = WindowInsets.navigationBars,
        containerColor = containerColor,
      ) {
        items.forEachIndexed { index, item ->
          val selected = index == selectedIndex
          NavigationBarItem(
            selected = selected,
            onClick = { onSelect(index) },
            icon = {
              Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
              )
            },
            label = { Text(item.label, maxLines = 1) },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier =
              if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier,
          )
        }
      }
    }

    AppThemeStyle.FLUENT -> {
      val navShape = RoundedCornerShape(6.dp)
      val navColor =
        (if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFF9F9F9)).copy(alpha = 0.96f)
      val navBorderColor = if (tokens.isDark) Color(0xFF454545) else Color(0xFFD6D6D6)
      val activeBg = if (tokens.isDark) Color(0xFF383838) else Color(0xFFEAEAEA)
      val accentColor = MaterialTheme.colorScheme.primary
      Box(
        modifier =
          modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
      ) {
        Surface(
          shape = navShape,
          color = navColor,
          border = BorderStroke(1.dp, navBorderColor),
          shadowElevation = 0.dp,
          tonalElevation = 0.dp,
          modifier =
            Modifier.fillMaxWidth()
              .shadow(
                elevation = 16.dp,
                shape = navShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.14f),
              ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items.forEachIndexed { index, item ->
              val selected = index == selectedIndex
              val iconTint =
                if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
              val labelColor =
                if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) activeBg else Color.Transparent)
                    .clickable { onSelect(index) }
                    .let { if (item.testTag != null) it.testTag(item.testTag) else it },
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                  modifier = Modifier.padding(bottom = 2.dp),
                ) {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = item.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (selected) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(16.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                  )
                }
              }
            }
          }
        }
      }
    }

    AppThemeStyle.KOMI -> {
      Column(
        modifier =
          modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
      ) {
        HorizontalDivider(thickness = tokens.barDividerWidth, color = tokens.barDividerColor)
        Row(
          modifier = Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 6.dp, vertical = 5.dp),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val fgColor =
              if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant
            val bgColor =
              if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
            Column(
              modifier =
                Modifier.weight(1f)
                  .height(52.dp)
                  .let { base ->
                    if (selected) base.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp)
                    else base
                  }
                  .clip(RoundedCornerShape(2.dp))
                  .background(bgColor)
                  .let { base ->
                    if (selected) base.border(1.5.dp, tokens.solidBorderColor, RoundedCornerShape(2.dp))
                    else base
                  }
                  .clickable { onSelect(index) }
                  .let { if (item.testTag != null) it.testTag(item.testTag) else it },
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = fgColor,
                modifier = Modifier.size(19.dp),
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = item.label,
                fontFamily = if (selected) KomiDisplayFontFamily else KomiMonoFontFamily,
                fontSize = if (selected) 11.5.sp else 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AppHorizontalDivider(
  modifier: Modifier = Modifier,
  materialThickness: Dp = DividerDefaults.Thickness,
  materialColor: Color = DividerDefaults.color,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL ->
      HorizontalDivider(modifier = modifier, thickness = materialThickness, color = materialColor)
    AppThemeStyle.FLUENT ->
      HorizontalDivider(modifier = modifier, thickness = 1.dp, color = tokens.barDividerColor)
    AppThemeStyle.KOMI ->
      HorizontalDivider(modifier = modifier, thickness = tokens.barDividerWidth, color = tokens.barDividerColor)
  }
}

@Composable
fun AppButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  materialShape: Shape = RoundedCornerShape(100.dp),
  colors: ButtonColors = ButtonDefaults.buttonColors(),
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = materialShape,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.FLUENT -> {
      Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.KOMI -> {
      Button(
        onClick = onClick,
        modifier =
          modifier.let { base ->
            if (enabled) base.komiHardShadow(offsetDp = 3.dp, cornerRadius = 2.dp) else base
          },
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border = BorderStroke(2.dp, tokens.solidBorderColor.copy(alpha = if (enabled) 1f else 0.4f)),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = KomiDisplayFontFamily, fontWeight = FontWeight.Bold)
        ) {
          content()
        }
      }
    }
  }
}

@Composable
fun AppOutlinedButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  materialShape: Shape = RoundedCornerShape(100.dp),
  colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
  materialBorder: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = materialShape,
        colors = colors,
        border = materialBorder,
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.FLUENT -> {
      OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        border =
          BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.55f else 0.25f),
          ),
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.KOMI -> {
      val opaqueKomiColors =
        ButtonDefaults.outlinedButtonColors(
          containerColor =
            if (colors.containerColor == Color.Transparent) MaterialTheme.colorScheme.surface
            else colors.containerColor,
          contentColor =
            if (colors.contentColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface
            else colors.contentColor,
          disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
          disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        )
      OutlinedButton(
        onClick = onClick,
        modifier =
          modifier.let { base ->
            if (enabled) base.komiHardShadow(offsetDp = 3.dp, cornerRadius = 2.dp) else base
          },
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = opaqueKomiColors,
        border = BorderStroke(2.dp, tokens.solidBorderColor.copy(alpha = if (enabled) 1f else 0.4f)),
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = KomiDisplayFontFamily, fontWeight = FontWeight.Bold)
        ) {
          content()
        }
      }
    }
  }
}

@Composable
fun AppFilledTonalButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  materialShape: Shape = RoundedCornerShape(100.dp),
  colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = materialShape,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.FLUENT -> {
      FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.KOMI -> {
      FilledTonalButton(
        onClick = onClick,
        modifier =
          modifier.let { base ->
            if (enabled) base.komiHardShadow(offsetDp = 3.dp, cornerRadius = 2.dp) else base
          },
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border = BorderStroke(2.dp, tokens.solidBorderColor.copy(alpha = if (enabled) 1f else 0.4f)),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = KomiDisplayFontFamily, fontWeight = FontWeight.Bold)
        ) {
          content()
        }
      }
    }
  }
}

@Composable
fun AppTextButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  colors: ButtonColors = ButtonDefaults.textButtonColors(),
  contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
  content: @Composable RowScope.() -> Unit,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.FLUENT -> {
      TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        contentPadding = contentPadding,
        content = content,
      )
    }
    AppThemeStyle.KOMI -> {
      TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = KomiDisplayFontFamily, fontWeight = FontWeight.Bold)
        ) {
          content()
        }
      }
    }
  }
}

@Composable
fun AppFilterChip(
  selected: Boolean,
  onClick: () -> Unit,
  label: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  materialShape: Shape = RoundedCornerShape(100.dp),
  colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
  border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled, selected),
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = materialShape,
        colors = colors,
        border = border,
      )
    }
    AppThemeStyle.FLUENT -> {
      FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        border =
          FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            selectedBorderColor = MaterialTheme.colorScheme.primary,
          ),
      )
    }
    AppThemeStyle.KOMI -> {
      FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier =
          modifier.let { base ->
            if (selected) base.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp) else base
          },
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border =
          FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = tokens.solidBorderColor,
            selectedBorderColor = tokens.solidBorderColor,
            borderWidth = 1.5.dp,
            selectedBorderWidth = 2.dp,
          ),
      )
    }
  }
}

@Composable
fun AppInputChip(
  selected: Boolean,
  onClick: () -> Unit,
  label: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  materialShape: Shape = RoundedCornerShape(100.dp),
  colors: SelectableChipColors = InputChipDefaults.inputChipColors(),
  border: BorderStroke? = InputChipDefaults.inputChipBorder(enabled, selected),
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      InputChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = materialShape,
        colors = colors,
        border = border,
      )
    }
    AppThemeStyle.FLUENT -> {
      InputChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        border =
          InputChipDefaults.inputChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            selectedBorderColor = MaterialTheme.colorScheme.primary,
          ),
      )
    }
    AppThemeStyle.KOMI -> {
      InputChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier =
          modifier.let { base ->
            if (selected) base.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp) else base
          },
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border =
          InputChipDefaults.inputChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = tokens.solidBorderColor,
            selectedBorderColor = tokens.solidBorderColor,
            borderWidth = 1.5.dp,
            selectedBorderWidth = 2.dp,
          ),
      )
    }
  }
}

@Composable
fun AppAssistChip(
  onClick: () -> Unit,
  label: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
  materialShape: Shape = RoundedCornerShape(100.dp),
  colors: ChipColors = AssistChipDefaults.assistChipColors(),
  border: BorderStroke? = AssistChipDefaults.assistChipBorder(enabled),
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        shape = materialShape,
        colors = colors,
        border = border,
      )
    }
    AppThemeStyle.FLUENT -> {
      AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        shape = RoundedCornerShape(4.dp),
        colors = colors,
        border =
          AssistChipDefaults.assistChipBorder(
            enabled = enabled,
            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          ),
      )
    }
    AppThemeStyle.KOMI -> {
      AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border =
          AssistChipDefaults.assistChipBorder(
            enabled = enabled,
            borderColor = tokens.solidBorderColor,
            borderWidth = 1.5.dp,
          ),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppAlertDialog(
  onDismissRequest: () -> Unit,
  confirmButton: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  dismissButton: (@Composable () -> Unit)? = null,
  icon: (@Composable () -> Unit)? = null,
  title: (@Composable () -> Unit)? = null,
  text: (@Composable () -> Unit)? = null,
  materialShape: Shape = RoundedCornerShape(28.dp),
  materialContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
  properties: DialogProperties = DialogProperties(),
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = materialShape,
        containerColor = materialContainerColor,
        properties = properties,
      )
    }

    AppThemeStyle.FLUENT -> {
      val rimBrush = adaptiveFluentRimBrush()
      Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          contentColor = MaterialTheme.colorScheme.onSurface,
          border = BorderStroke(1.dp, rimBrush),
          shadowElevation = 0.dp,
          tonalElevation = 0.dp,
          modifier = modifier.fillMaxWidth(0.90f).widthIn(max = 520.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (icon != null || title != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (icon != null) {
                  CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.primary
                  ) {
                    icon()
                  }
                }
                if (title != null) {
                  Box(modifier = Modifier.weight(1f)) {
                    ProvideTextStyle(
                      value =
                        MaterialTheme.typography.titleLarge.copy(
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                    ) {
                      title()
                    }
                  }
                }
              }
            }
            if (text != null) {
              Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                ProvideTextStyle(
                  value =
                    MaterialTheme.typography.bodyMedium.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                  text()
                }
              }
            }
            HorizontalDivider(thickness = 1.dp, color = tokens.barDividerColor)
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (dismissButton != null) dismissButton()
              confirmButton()
            }
          }
        }
      }
    }

    AppThemeStyle.KOMI -> {
      Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
      ) {
        Surface(
          shape = RoundedCornerShape(2.dp),
          color = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          border = BorderStroke(2.dp, tokens.solidBorderColor),
          shadowElevation = 0.dp,
          tonalElevation = 0.dp,
          modifier =
            modifier
              .fillMaxWidth(0.90f)
              .widthIn(max = 520.dp)
              .komiHardShadow(offsetDp = 4.dp, cornerRadius = 2.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (icon != null || title != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (icon != null) {
                  CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.primary
                  ) {
                    icon()
                  }
                }
                if (title != null) {
                  Box(modifier = Modifier.weight(1f)) {
                    ProvideTextStyle(
                      value =
                        MaterialTheme.typography.titleLarge.copy(
                          fontFamily = KomiDisplayFontFamily,
                          fontSize = 20.sp,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                    ) {
                      title()
                    }
                  }
                }
              }
            }
            if (text != null) {
              Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                ProvideTextStyle(
                  value =
                    MaterialTheme.typography.bodyMedium.copy(
                      fontFamily = KomiMonoFontFamily,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                ) {
                  text()
                }
              }
            }
            HorizontalDivider(thickness = 2.dp, color = tokens.solidBorderColor)
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (dismissButton != null) dismissButton()
              confirmButton()
            }
          }
        }
      }
    }
  }
}

@Immutable
data class AppSegmentedOption<T>(
  val value: T,
  val label: String,
  val icon: ImageVector? = null,
  val testTag: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> AppSegmentedButtonRow(
  options: List<AppSegmentedOption<T>>,
  selectedValue: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        options.forEachIndexed { idx, option ->
          SegmentedButton(
            selected = selectedValue == option.value,
            onClick = { onSelect(option.value) },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
            icon =
              if (option.icon != null) {
                {
                  Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else {
                { SegmentedButtonDefaults.Icon(active = selectedValue == option.value) }
              },
            modifier = if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier,
          ) {
            Text(
              text = option.label,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    AppThemeStyle.FLUENT -> {
      val trackBg = if (tokens.isDark) Color(0xFF282828) else Color(0xFFEAEAEA)
      val trackBorder = if (tokens.isDark) Color(0xFF3A3A3A) else Color(0xFFDCDCDC)
      val selectedBg = if (tokens.isDark) Color(0xFF383838) else Color(0xFFFFFFFF)
      val accentColor = MaterialTheme.colorScheme.primary
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = trackBg,
        border = BorderStroke(1.dp, trackBorder),
        modifier = modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          options.forEach { option ->
            val selected = selectedValue == option.value
            val bg by
              animateColorAsState(
                targetValue = if (selected) selectedBg else Color.Transparent,
                animationSpec = tween(140),
                label = "fluentSegBg",
              )
            val fg =
              if (selected) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant
            val itemShape = RoundedCornerShape(4.dp)
            Box(
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 42.dp)
                  .let { base ->
                    if (selected) {
                      base.shadow(
                        elevation = 2.dp,
                        shape = itemShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.04f),
                        spotColor = Color.Black.copy(alpha = 0.06f),
                      )
                    } else base
                  }
                  .clip(itemShape)
                  .background(bg)
                  .clickable { onSelect(option.value) }
                  .let { if (option.testTag != null) it.testTag(option.testTag) else it },
              contentAlignment = Alignment.Center,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (option.icon != null) {
                  Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (selected) accentColor else fg,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                  text = option.label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  color = fg,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (selected) {
                Box(
                  modifier =
                    Modifier.align(Alignment.BottomCenter)
                      .padding(bottom = 2.dp)
                      .width(20.dp)
                      .height(2.dp)
                      .clip(CircleShape)
                      .background(accentColor)
                )
              }
            }
          }
        }
      }
    }

    AppThemeStyle.KOMI -> {
      Surface(
        shape = RoundedCornerShape(2.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, tokens.solidBorderColor),
        modifier =
          modifier
            .fillMaxWidth()
            .komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          options.forEachIndexed { idx, option ->
            val selected = selectedValue == option.value
            val bg by
              animateColorAsState(
                targetValue =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surface,
                animationSpec = tween(120),
                label = "komiSegBg",
              )
            val fg =
              if (selected) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurface
            if (idx > 0) {
              Box(
                modifier =
                  Modifier.width(2.dp)
                    .height(46.dp)
                    .background(tokens.solidBorderColor)
              )
            }
            Row(
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 46.dp)
                  .background(bg)
                  .clickable { onSelect(option.value) }
                  .padding(horizontal = 8.dp, vertical = 8.dp)
                  .let { if (option.testTag != null) it.testTag(option.testTag) else it },
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (option.icon != null) {
                Icon(
                  imageVector = option.icon,
                  contentDescription = null,
                  tint = fg,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
              }
              Text(
                text = option.label,
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontFamily = KomiDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AppLinearProgressIndicator(
  progress: () -> Float,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.primary,
  trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
  val tokens = LocalDesignTokens.current
  val fraction = progress().coerceIn(0f, 1f)
  when (tokens.style) {
    AppThemeStyle.MATERIAL -> {
      LinearProgressIndicator(
        progress = { fraction },
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
        modifier = modifier,
      )
    }

    AppThemeStyle.FLUENT -> {
      Box(
        modifier =
          modifier
            .clip(RoundedCornerShape(4.dp))
            .background(trackColor)
            .border(0.75.dp, adaptiveFluentRimBrush(), RoundedCornerShape(4.dp))
      ) {
        Box(
          modifier =
            Modifier.fillMaxHeight()
              .fillMaxWidth(fraction)
              .clip(RoundedCornerShape(4.dp))
              .background(color)
        )
      }
    }

    AppThemeStyle.KOMI -> {
      Box(
        modifier =
          modifier
            .heightIn(min = 12.dp)
            .komiHardShadow(offsetDp = 1.5.dp, cornerRadius = 1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, tokens.solidBorderColor, RoundedCornerShape(2.dp))
            .padding(2.dp)
      ) {
        Box(
          modifier =
            Modifier.fillMaxHeight()
              .fillMaxWidth(fraction)
              .background(color)
        )
      }
    }
  }
}
