package com.uom.vvdmc.dr.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.uom.vvdmc.dr.MainActivity
import com.uom.vvdmc.dr.R
import com.uom.vvdmc.dr.data.FirestoreSyncManager
import com.uom.vvdmc.dr.reminder.AllowanceNotificationHelper
import com.uom.vvdmc.dr.security.RoleAccessController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val KEY_IS_YEARLY = booleanPreferencesKey("allowance_widget_is_yearly")
private val KEY_HIDE_AMOUNTS = booleanPreferencesKey("allowance_widget_hide_amounts")
private val KEY_IS_REFRESHING = booleanPreferencesKey("allowance_widget_is_refreshing")
private val KEY_EMP_INDEX = intPreferencesKey("allowance_widget_emp_index")
private val KEY_REVISION = intPreferencesKey("allowance_widget_revision")
private val PARAM_DELTA = ActionParameters.Key<Int>("delta")
private val PARAM_TARGET_YEARLY = ActionParameters.Key<Boolean>("target_yearly")

private val SMALL_SIZE = DpSize(140.dp, 110.dp)
private val MEDIUM_SIZE = DpSize(250.dp, 130.dp)
private val LARGE_SIZE = DpSize(250.dp, 210.dp)

private val WidgetBgColor = ColorProvider(day = Color(0xFFF6FAFF), night = Color(0xFF0F1E33))
private val AccentBlue = ColorProvider(day = Color(0xFF0B4F8C), night = Color(0xFF4FC3F7))
private val MutedText = ColorProvider(day = Color(0xFF475569), night = Color(0xFFCBD5E1))
private val SubtleText = ColorProvider(day = Color(0xFF64748B), night = Color(0xFF94A3B8))
private val PillTrack = ColorProvider(day = Color(0xFFE3EFFD), night = Color(0xFF1E3A5F))
private val ActivePillText = ColorProvider(day = Color.White, night = Color(0xFF0B192C))
private val PaidBg = ColorProvider(day = Color(0xFFE8F5E9), night = Color(0xFF143320))
private val PaidFg = ColorProvider(day = Color(0xFF237A32), night = Color(0xFF81C784))
private val PendingBg = ColorProvider(day = Color(0xFFFFF3E0), night = Color(0xFF3A2512))
private val PendingFg = ColorProvider(day = Color(0xFFD96408), night = Color(0xFFFFB74D))
private val PendingTrack = ColorProvider(day = Color(0xFFFADBB8), night = Color(0xFF4D341C))
private val DividerColor = ColorProvider(day = Color(0xFFD5E3F5), night = Color(0xFF284160))

class AllowanceGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SMALL_SIZE, MEDIUM_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val isYearly = prefs[KEY_IS_YEARLY] ?: false
            val hideAmounts = prefs[KEY_HIDE_AMOUNTS] ?: false
            val isRefreshing = prefs[KEY_IS_REFRESHING] ?: false
            val empIndex = prefs[KEY_EMP_INDEX] ?: 0
            // Reading revision guarantees recomposition whenever state updates during an active session
            @Suppress("UNUSED_VARIABLE")
            val revision = prefs[KEY_REVISION] ?: 0

            val snapshot = AllowanceWidgetDataLoader.loadSnapshot(context, empIndex)
            val openAllowanceIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(AllowanceNotificationHelper.EXTRA_OPEN_ALLOWANCE_TAB, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val size = LocalSize.current

            if (!snapshot.isLoggedIn) {
                LockedWidgetContent(openIntent = openAllowanceIntent)
            } else {
                when {
                    size.width < 220.dp -> SmallAllowanceWidget(
                        snapshot = snapshot,
                        isYearly = isYearly,
                        hideAmounts = hideAmounts,
                        openIntent = openAllowanceIntent
                    )
                    size.height >= 200.dp -> LargeAllowanceWidget(
                        snapshot = snapshot,
                        hideAmounts = hideAmounts,
                        isRefreshing = isRefreshing,
                        openIntent = openAllowanceIntent
                    )
                    else -> MediumAllowanceWidget(
                        snapshot = snapshot,
                        isYearly = isYearly,
                        hideAmounts = hideAmounts,
                        isRefreshing = isRefreshing,
                        openIntent = openAllowanceIntent
                    )
                }
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, R.layout.allowance_widget_error_fallback)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }
}

private fun formatMasked(amount: Int, hideAmounts: Boolean): String {
    return if (hideAmounts) "₹••••" else AllowanceWidgetDataLoader.formatInr(amount)
}

@Composable
private fun LockedWidgetContent(openIntent: Intent) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBgColor)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .background(PillTrack)
                .cornerRadius(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_lock),
                contentDescription = "Locked",
                colorFilter = ColorFilter.tint(AccentBlue),
                modifier = GlanceModifier.size(18.dp)
            )
        }
        Spacer(GlanceModifier.height(8.dp))
        Text(
            text = "Daily Reports",
            style = TextStyle(color = AccentBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = "Sign in to view your allowance",
            style = TextStyle(color = MutedText, fontSize = 11.sp),
            maxLines = 2
        )
    }
}

@Composable
private fun SmallAllowanceWidget(
    snapshot: AllowanceWidgetSnapshot,
    isYearly: Boolean,
    hideAmounts: Boolean,
    openIntent: Intent
) {
    val summary = if (isYearly) snapshot.yearly else snapshot.monthly
    val progress = if (summary.earnedAmount > 0) (summary.paidPercent / 100f).coerceIn(0f, 1f) else 0f

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBgColor)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.periodLabel,
                style = TextStyle(color = MutedText, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Box(
                modifier = GlanceModifier
                    .background(PillTrack)
                    .cornerRadius(10.dp)
                    .clickable(actionRunCallback<ToggleWidgetPeriodAction>())
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isYearly) "YR" else "MO",
                    style = TextStyle(color = AccentBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = formatMasked(summary.earnedAmount, hideAmounts),
            style = TextStyle(color = AccentBlue, fontSize = 19.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = PaidFg,
            backgroundColor = PendingTrack
        )
        Spacer(GlanceModifier.height(6.dp))
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(PaidBg)
                .cornerRadius(8.dp)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Paid",
                style = TextStyle(color = PaidFg, fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${formatMasked(summary.paidAmount, hideAmounts)} · ${summary.paidPercent}%",
                style = TextStyle(color = PaidFg, fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.height(3.dp))
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(PendingBg)
                .cornerRadius(8.dp)
                .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pending",
                style = TextStyle(color = PendingFg, fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${formatMasked(summary.pendingAmount, hideAmounts)} · ${summary.pendingPercent}%",
                style = TextStyle(color = PendingFg, fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MediumAllowanceWidget(
    snapshot: AllowanceWidgetSnapshot,
    isYearly: Boolean,
    hideAmounts: Boolean,
    isRefreshing: Boolean,
    openIntent: Intent
) {
    val summary = if (isYearly) snapshot.yearly else snapshot.monthly
    val progress = if (summary.earnedAmount > 0) (summary.paidPercent / 100f).coerceIn(0f, 1f) else 0f

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBgColor)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Header: [Month | Year] toggle + Employee badge + Privacy + Refresh
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .background(PillTrack)
                    .cornerRadius(16.dp)
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(if (!isYearly) AccentBlue else PillTrack)
                        .cornerRadius(14.dp)
                        .clickable(
                            actionRunCallback<ToggleWidgetPeriodAction>(
                                actionParametersOf(PARAM_TARGET_YEARLY to false)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Month",
                        style = TextStyle(
                            color = if (!isYearly) ActivePillText else MutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = GlanceModifier
                        .background(if (isYearly) AccentBlue else PillTrack)
                        .cornerRadius(14.dp)
                        .clickable(
                            actionRunCallback<ToggleWidgetPeriodAction>(
                                actionParametersOf(PARAM_TARGET_YEARLY to true)
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Year",
                        style = TextStyle(
                            color = if (isYearly) ActivePillText else MutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(GlanceModifier.defaultWeight())
            EmployeeStepperPill(snapshot = snapshot)
            Spacer(GlanceModifier.width(5.dp))
            WidgetIconActions(hideAmounts = hideAmounts, isRefreshing = isRefreshing)
        }

        Spacer(GlanceModifier.height(6.dp))

        // Earned + Paid % Badge
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "${summary.periodLabel} • EARNED",
                    style = TextStyle(color = SubtleText, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Text(
                    text = formatMasked(summary.earnedAmount, hideAmounts),
                    style = TextStyle(color = AccentBlue, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Box(
                modifier = GlanceModifier
                    .background(PaidBg)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${summary.paidPercent}% Paid",
                    style = TextStyle(color = PaidFg, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }

        Spacer(GlanceModifier.height(5.dp))

        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier.fillMaxWidth().height(7.dp),
            color = PaidFg,
            backgroundColor = PendingTrack
        )

        Spacer(GlanceModifier.height(3.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${summary.paidPercent}% Paid • ${summary.pendingPercent}% Pending",
                style = TextStyle(color = MutedText, fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            Text(
                text = snapshot.updatedAtText,
                style = TextStyle(color = SubtleText, fontSize = 9.sp),
                maxLines = 1
            )
        }

        Spacer(GlanceModifier.height(6.dp))

        // Split Paid / Pending Cards
        SplitPaidPendingRow(summary = summary, hideAmounts = hideAmounts)
    }
}

@Composable
private fun LargeAllowanceWidget(
    snapshot: AllowanceWidgetSnapshot,
    hideAmounts: Boolean,
    isRefreshing: Boolean,
    openIntent: Intent
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBgColor)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(openIntent))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Header: Wallet + Title + Employee Stepper + Privacy + Refresh
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(24.dp)
                    .background(PillTrack)
                    .cornerRadius(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_wallet),
                    contentDescription = "Allowance",
                    colorFilter = ColorFilter.tint(AccentBlue),
                    modifier = GlanceModifier.size(14.dp)
                )
            }
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = "ALLOWANCE",
                style = TextStyle(color = MutedText, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            EmployeeStepperPill(snapshot = snapshot)
            Spacer(GlanceModifier.width(5.dp))
            WidgetIconActions(hideAmounts = hideAmounts, isRefreshing = isRefreshing)
        }

        Spacer(GlanceModifier.height(9.dp))

        // Monthly Section
        PeriodSummaryBlock(summary = snapshot.monthly, hideAmounts = hideAmounts)

        Spacer(GlanceModifier.height(8.dp))
        Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(DividerColor)) {}
        Spacer(GlanceModifier.height(8.dp))

        // Yearly Section
        PeriodSummaryBlock(summary = snapshot.yearly, hideAmounts = hideAmounts)

        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = "Updated ${snapshot.updatedAtText} • Tap to open Allowance",
            style = TextStyle(color = SubtleText, fontSize = 9.sp),
            maxLines = 1
        )
    }
}

@Composable
private fun PeriodSummaryBlock(summary: AllowancePeriodSummary, hideAmounts: Boolean) {
    val progress = if (summary.earnedAmount > 0) (summary.paidPercent / 100f).coerceIn(0f, 1f) else 0f
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = "${summary.periodLabel} • ${formatMasked(summary.earnedAmount, hideAmounts)}",
                style = TextStyle(color = AccentBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${summary.paidPercent}% Paid",
                style = TextStyle(color = PaidFg, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = PaidFg,
            backgroundColor = PendingTrack
        )
        Spacer(GlanceModifier.height(5.dp))
        SplitPaidPendingRow(summary = summary, hideAmounts = hideAmounts)
    }
}

@Composable
private fun SplitPaidPendingRow(summary: AllowancePeriodSummary, hideAmounts: Boolean) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .background(PaidBg)
                .cornerRadius(12.dp)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Paid",
                    style = TextStyle(color = PaidFg, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
                Text(
                    text = formatMasked(summary.paidAmount, hideAmounts),
                    style = TextStyle(color = PaidFg, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Text(
                text = "${summary.paidPercent}%",
                style = TextStyle(color = PaidFg, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.width(7.dp))
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .background(PendingBg)
                .cornerRadius(12.dp)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Pending",
                    style = TextStyle(color = PendingFg, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
                Text(
                    text = formatMasked(summary.pendingAmount, hideAmounts),
                    style = TextStyle(color = PendingFg, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
            Text(
                text = "${summary.pendingPercent}%",
                style = TextStyle(color = PendingFg, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmployeeStepperPill(snapshot: AllowanceWidgetSnapshot) {
    Row(
        modifier = GlanceModifier
            .background(PillTrack)
            .cornerRadius(14.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (snapshot.canSwitchEmployee) {
            Box(
                modifier = GlanceModifier
                    .size(20.dp)
                    .clickable(
                        actionRunCallback<StepWidgetEmployeeAction>(
                            actionParametersOf(PARAM_DELTA to -1)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_chevron_left),
                    contentDescription = "Previous employee",
                    colorFilter = ColorFilter.tint(AccentBlue),
                    modifier = GlanceModifier.size(14.dp)
                )
            }
        }
        Text(
            text = snapshot.displayOwnerLabel,
            style = TextStyle(color = AccentBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
            modifier = GlanceModifier.padding(horizontal = 3.dp)
        )
        if (snapshot.canSwitchEmployee) {
            Box(
                modifier = GlanceModifier
                    .size(20.dp)
                    .clickable(
                        actionRunCallback<StepWidgetEmployeeAction>(
                            actionParametersOf(PARAM_DELTA to 1)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_chevron_right),
                    contentDescription = "Next employee",
                    colorFilter = ColorFilter.tint(AccentBlue),
                    modifier = GlanceModifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun WidgetIconActions(hideAmounts: Boolean, isRefreshing: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = GlanceModifier
                .size(24.dp)
                .background(PillTrack)
                .cornerRadius(12.dp)
                .clickable(actionRunCallback<ToggleWidgetPrivacyAction>()),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(
                    if (hideAmounts) R.drawable.ic_widget_visibility_off else R.drawable.ic_widget_visibility
                ),
                contentDescription = if (hideAmounts) "Show amounts" else "Hide amounts",
                colorFilter = ColorFilter.tint(AccentBlue),
                modifier = GlanceModifier.size(13.dp)
            )
        }
        Spacer(GlanceModifier.width(4.dp))
        Box(
            modifier = GlanceModifier
                .size(24.dp)
                .background(PillTrack)
                .cornerRadius(12.dp)
                .clickable(actionRunCallback<RefreshWidgetAction>()),
            contentAlignment = Alignment.Center
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = GlanceModifier.size(13.dp),
                    color = AccentBlue
                )
            } else {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_refresh),
                    contentDescription = "Refresh widget",
                    colorFilter = ColorFilter.tint(AccentBlue),
                    modifier = GlanceModifier.size(13.dp)
                )
            }
        }
    }
}

class ToggleWidgetPeriodAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val targetYearly = parameters[PARAM_TARGET_YEARLY]
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[KEY_IS_YEARLY] = targetYearly ?: !(prefs[KEY_IS_YEARLY] ?: false)
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
        }
        AllowanceGlanceWidget().update(context, glanceId)
    }
}

class ToggleWidgetPrivacyAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[KEY_HIDE_AMOUNTS] = !(prefs[KEY_HIDE_AMOUNTS] ?: false)
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
        }
        AllowanceGlanceWidget().update(context, glanceId)
    }
}

class StepWidgetEmployeeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        if (!RoleAccessController.isAdminSession(context)) return
        val delta = parameters[PARAM_DELTA] ?: 1
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[KEY_EMP_INDEX] ?: 0
            prefs[KEY_EMP_INDEX] = current + delta
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
        }
        AllowanceGlanceWidget().update(context, glanceId)
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val widget = AllowanceGlanceWidget()
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[KEY_IS_REFRESHING] = true
            prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
        }
        widget.update(context, glanceId)

        try {
            if (RoleAccessController.isEmployeeSession(context)) {
                FirestoreSyncManager.init(context.applicationContext)
                FirestoreSyncManager.syncAllowanceAlertsOnceForEmployee(context.applicationContext)
            } else {
                delay(380)
            }
        } catch (_: Exception) {
            delay(250)
        } finally {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[KEY_IS_REFRESHING] = false
                prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
            }
            widget.update(context, glanceId)
        }
    }
}

object AllowanceWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                refreshAllSuspend(appContext)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun refreshAllSuspend(context: Context) {
        val appContext = context.applicationContext
        val manager = GlanceAppWidgetManager(appContext)
        val widget = AllowanceGlanceWidget()
        val ids = manager.getGlanceIds(AllowanceGlanceWidget::class.java)
        for (glanceId in ids) {
            updateAppWidgetState(appContext, glanceId) { prefs ->
                prefs[KEY_REVISION] = (prefs[KEY_REVISION] ?: 0) + 1
                prefs[KEY_IS_REFRESHING] = false
            }
            widget.update(appContext, glanceId)
        }
    }
}

class AllowanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AllowanceGlanceWidget()
}
