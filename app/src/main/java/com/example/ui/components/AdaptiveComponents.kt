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
import com.example.model.AppThemeStyle
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.PixelifySansFamily
import com.example.ui.theme.SpaceMonoFamily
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
          else contentColorFor(materialContainerColor)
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
      val shape = RoundedCornerShape(fluentCornerRadius)
      val rimBrush = adaptiveFluentRimBrush()
      val baseColor = tintColor ?: MaterialTheme.colorScheme.surface
      val resolvedContentColor =
        if (materialContentColor != Color.Unspecified && tintColor != null) materialContentColor
        else if (tintColor != null) contentColorFor(tintColor)
        else MaterialTheme.colorScheme.onSurface
      val resolvedBorder =
        if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, rimBrush)
      val surfaceModifier =
        modifier
          .clip(shape)
          .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }
      Surface(
        color = baseColor.copy(alpha = tokens.cardSurfaceAlpha),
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
      val baseColor = tintColor ?: MaterialTheme.colorScheme.surface
      val resolvedContentColor =
        if (materialContentColor != Color.Unspecified && tintColor != null) materialContentColor
        else if (tintColor != null) contentColorFor(tintColor)
        else MaterialTheme.colorScheme.onSurface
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
          targetValue = if (checked) 23.dp else 3.dp,
          animationSpec = spring(stiffness = 780f),
          label = "komiSwitchThumb",
        )
      val thumbColor =
        if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface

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
              .width(44.dp)
              .height(22.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(trackColor)
              .border(width = 1.5.dp, color = tokens.solidBorderColor, shape = RoundedCornerShape(2.dp)),
          contentAlignment = Alignment.CenterStart,
        ) {
          Box(
            modifier =
              Modifier.offset(x = thumbOffset)
                .size(15.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(thumbColor)
                .border(width = 1.5.dp, color = tokens.solidBorderColor, shape = RoundedCornerShape(1.dp))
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
      Column(
        modifier =
          modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = tokens.barSurfaceAlpha))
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
                  fontFamily = PixelifySansFamily,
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
      Column(
        modifier =
          modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = tokens.barSurfaceAlpha))
            .navigationBarsPadding()
      ) {
        HorizontalDivider(thickness = 1.dp, color = tokens.barDividerColor)
        Row(
          modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val fgColor =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
              modifier =
                Modifier.weight(1f)
                  .height(60.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .clickable { onSelect(index) }
                  .let { if (item.testTag != null) it.testTag(item.testTag) else it },
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Box(
                modifier =
                  Modifier.padding(top = 4.dp)
                    .width(20.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(
                      if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
              )
              Icon(
                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = fgColor,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = item.label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 5.dp),
              )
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
                fontFamily = if (selected) PixelifySansFamily else SpaceMonoFamily,
                fontSize = if (selected) 11.sp else 10.sp,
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
        modifier = modifier.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp),
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border = BorderStroke(1.5.dp, tokens.solidBorderColor),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = PixelifySansFamily, fontWeight = FontWeight.Bold)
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
      OutlinedButton(
        onClick = onClick,
        modifier = modifier.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp),
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border = BorderStroke(1.5.dp, tokens.solidBorderColor),
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = PixelifySansFamily, fontWeight = FontWeight.Bold)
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
        modifier = modifier.komiHardShadow(offsetDp = 2.dp, cornerRadius = 2.dp),
        enabled = enabled,
        shape = RoundedCornerShape(2.dp),
        colors = colors,
        border = BorderStroke(1.5.dp, tokens.solidBorderColor),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
      ) {
        ProvideTextStyle(
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = PixelifySansFamily, fontWeight = FontWeight.Bold)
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
          value = MaterialTheme.typography.labelLarge.copy(fontFamily = PixelifySansFamily, fontWeight = FontWeight.Bold)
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
                          fontFamily = PixelifySansFamily,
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
                      fontFamily = SpaceMonoFamily,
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
