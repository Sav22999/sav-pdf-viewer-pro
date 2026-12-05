package com.saverio.pdfviewer.ui.settings

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.saverio.pdfviewer.R
import com.saverio.pdfviewer.ViewerDefaultsStore
import com.saverio.pdfviewer.db.DatabaseHandler
import com.saverio.pdfviewer.ui.OptionsBottomSheet
import com.saverio.pdfviewer.ui.home.RecentDocuments
import java.util.Locale

class SettingsFragment : Fragment() {

    private enum class ThreeStateMode {
        ALWAYS_ON,
        AUTO,
        OFF
    }

    private lateinit var settingsViewModel: SettingsViewModel
    private val selectedAlpha = 1.0f
    private val unselectedAlpha = 0.45f

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        settingsViewModel = ViewModelProvider(this)[SettingsViewModel::class.java]
        val root = inflater.inflate(R.layout.fragment_settings, container, false)

        // Keep the settings content below the status bar (edge-to-edge).
        val settingsScroll: View = root.findViewById(R.id.settingsScroll)
        ViewCompat.setOnApplyWindowInsetsListener(settingsScroll) { v, insets ->
            val topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            v.updatePadding(top = topInset)
            insets
        }

        val packageInfo = runCatching {
            requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
        }.getOrNull()
        val versionName = packageInfo?.versionName ?: "-"
        val versionCode = if (packageInfo == null) {
            0L
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }
        root.findViewById<TextView>(R.id.textAppVersion).text =
            getString(R.string.settings_version_label, versionName, versionCode)

        root.findViewById<View>(R.id.buttonSettingsHelp).setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.savpdfviewer.com/help/")))
            } catch (_: ActivityNotFoundException) {
                // No browser available: nothing to open the help page with.
            }
        }

        val buttonScrollVTopToBottom: ImageView =
            root.findViewById(R.id.buttonDefaultScrollVTopToBottom)
        val buttonScrollVBottomToTop: ImageView =
            root.findViewById(R.id.buttonDefaultScrollVBottomToTop)
        val buttonScrollHLeftToRight: ImageView =
            root.findViewById(R.id.buttonDefaultScrollHLeftToRight)
        val buttonScrollHRightToLeft: ImageView =
            root.findViewById(R.id.buttonDefaultScrollHRightToLeft)

        val buttonZoomDecrease: ImageView = root.findViewById(R.id.buttonDefaultZoomDecrease)
        val buttonZoomIncrease: ImageView = root.findViewById(R.id.buttonDefaultZoomIncrease)
        val textZoomValue: TextView = root.findViewById(R.id.buttonDefaultZoomValue)

        val buttonSinglePageOn: ImageView = root.findViewById(R.id.buttonDefaultSinglePageOn)
        val buttonSinglePageOff: ImageView = root.findViewById(R.id.buttonDefaultSinglePageOff)

        val buttonRotationOn: ImageView = root.findViewById(R.id.buttonDefaultRotationLockedOn)
        val buttonRotationOff: ImageView = root.findViewById(R.id.buttonDefaultRotationLockedOff)

        val buttonToolbarTop: ImageView = root.findViewById(R.id.buttonDefaultToolbarTop)
        val buttonToolbarBottom: ImageView = root.findViewById(R.id.buttonDefaultToolbarBottom)

        val buttonFullscreenOn: ImageView = root.findViewById(R.id.buttonDefaultFullscreenOn)
        val buttonFullscreenOff: ImageView = root.findViewById(R.id.buttonDefaultFullscreenOff)

        val buttonHighContrastOn: ImageView = root.findViewById(R.id.buttonDefaultHighContrastOn)
        val buttonHighContrastOff: ImageView = root.findViewById(R.id.buttonDefaultHighContrastOff)

        val buttonRecentsOn: ImageView = root.findViewById(R.id.buttonDefaultRecentsOn)
        val buttonRecentsOff: ImageView = root.findViewById(R.id.buttonDefaultRecentsOff)

        val buttonDarkFilterOn: ImageView = root.findViewById(R.id.buttonDefaultNightModeOn)
        val buttonDarkFilterAuto: TextView = root.findViewById(R.id.buttonDefaultNightModeAuto)
        val buttonDarkFilterOff: ImageView = root.findViewById(R.id.buttonDefaultNightModeOff)
        val darkFilterScheduleContainer: LinearLayout =
            root.findViewById(R.id.containerDarkFilterSchedule)
        val buttonDarkFilterStartTime: TextView =
            root.findViewById(R.id.buttonDefaultDarkFilterStartTime)
        val buttonDarkFilterEndTime: TextView =
            root.findViewById(R.id.buttonDefaultDarkFilterEndTime)

        val buttonNightLightOn: ImageView = root.findViewById(R.id.buttonDefaultContrastOn)
        val buttonNightLightAuto: TextView = root.findViewById(R.id.buttonDefaultContrastAuto)
        val buttonNightLightOff: ImageView = root.findViewById(R.id.buttonDefaultContrastOff)
        val nightLightScheduleContainer: LinearLayout =
            root.findViewById(R.id.containerNightLightSchedule)
        val buttonNightLightStartTime: TextView =
            root.findViewById(R.id.buttonDefaultNightLightStartTime)
        val buttonNightLightEndTime: TextView =
            root.findViewById(R.id.buttonDefaultNightLightEndTime)

        val recentsMaxAgeContainer: View = root.findViewById(R.id.containerRecentsMaxAge)
        val recentsMaxAgeButton: View = root.findViewById(R.id.buttonRecentsMaxAge)
        val recentsMaxAgeValue: TextView = root.findViewById(R.id.textRecentsMaxAgeValue)

        val resetButton: View = root.findViewById(R.id.buttonResetViewerDefaults)
        val clearRecentsButton: View = root.findViewById(R.id.buttonClearRecents)

        val accentSwatches = linkedMapOf(
            ViewerDefaultsStore.ACCENT_RED to root.findViewById<View>(R.id.buttonAccentRed),
            ViewerDefaultsStore.ACCENT_GREEN to root.findViewById<View>(R.id.buttonAccentGreen),
            ViewerDefaultsStore.ACCENT_ORANGE to root.findViewById<View>(R.id.buttonAccentOrange),
            ViewerDefaultsStore.ACCENT_BLUE to root.findViewById<View>(R.id.buttonAccentBlue),
            ViewerDefaultsStore.ACCENT_PURPLE to root.findViewById<View>(R.id.buttonAccentPurple),
            ViewerDefaultsStore.ACCENT_BLACK to root.findViewById<View>(R.id.buttonAccentBlack)
        )

        val accentChecks = mapOf(
            ViewerDefaultsStore.ACCENT_RED to root.findViewById<View>(R.id.checkAccentRed),
            ViewerDefaultsStore.ACCENT_GREEN to root.findViewById<View>(R.id.checkAccentGreen),
            ViewerDefaultsStore.ACCENT_ORANGE to root.findViewById<View>(R.id.checkAccentOrange),
            ViewerDefaultsStore.ACCENT_BLUE to root.findViewById<View>(R.id.checkAccentBlue),
            ViewerDefaultsStore.ACCENT_PURPLE to root.findViewById<View>(R.id.checkAccentPurple),
            ViewerDefaultsStore.ACCENT_BLACK to root.findViewById<View>(R.id.checkAccentBlack)
        )

        val accentNames = mapOf(
            ViewerDefaultsStore.ACCENT_RED to R.string.viewer_defaults_accent_color_red,
            ViewerDefaultsStore.ACCENT_GREEN to R.string.viewer_defaults_accent_color_green,
            ViewerDefaultsStore.ACCENT_ORANGE to R.string.viewer_defaults_accent_color_orange,
            ViewerDefaultsStore.ACCENT_BLUE to R.string.viewer_defaults_accent_color_blue,
            ViewerDefaultsStore.ACCENT_PURPLE to R.string.viewer_defaults_accent_color_purple,
            ViewerDefaultsStore.ACCENT_BLACK to R.string.viewer_defaults_accent_color_black
        )

        val accentColorName: TextView = root.findViewById(R.id.textAccentColorName)
        val accentColorLabel: TextView = root.findViewById(R.id.labelAccentColor)
        val accentColorContainer: View = root.findViewById(R.id.containerAccentColor)

        var selectedScrollMode = ViewerDefaultsStore.Defaults().scrollMode
        var selectedZoomMode = ViewerDefaultsStore.ZOOM_MODE_ADAPT
        var selectedZoomPercent = 100
        var selectedSinglePage = false
        var selectedRotationLocked = false
        var selectedToolbarPlacement = ViewerDefaultsStore.TOOLBAR_PLACEMENT_TOP
        var selectedFullscreen = false
        var selectedHighContrast = false
        var selectedDisableRecents = false

        var darkFilterMode = ThreeStateMode.OFF
        var nightLightMode = ThreeStateMode.OFF

        var selectedDarkFilterStart = ViewerDefaultsStore.DEFAULT_DARK_FILTER_START_MINUTE
        var selectedDarkFilterEnd = ViewerDefaultsStore.DEFAULT_DARK_FILTER_END_MINUTE
        var selectedNightLightStart = ViewerDefaultsStore.DEFAULT_NIGHT_LIGHT_START_MINUTE
        var selectedNightLightEnd = ViewerDefaultsStore.DEFAULT_NIGHT_LIGHT_END_MINUTE

        var suppressSave = false

        fun setSelected(view: View, selected: Boolean) {
            if (selectedHighContrast) {
                // In high-contrast mode don't rely on opacity: keep every item
                // fully opaque and mark the selected one with a visible outline.
                // The outline is drawn as a FOREGROUND, not a background: an
                // inset/stroke background reports padding (= the inset), which
                // the view would apply and thereby shrink the icon. A foreground
                // is painted over the bounds and never changes the measured size.
                view.alpha = selectedAlpha
                view.foreground = if (selected) {
                    ContextCompat.getDrawable(requireContext(), R.drawable.settings_option_selected)
                } else {
                    null
                }
                view.background = null
            } else {
                view.alpha = if (selected) selectedAlpha else unselectedAlpha
                view.background = null
                view.foreground = null
            }
        }

        fun formatMinuteOfDay(totalMinutes: Int): String {
            val normalized = totalMinutes.coerceIn(0, 24 * 60 - 1)
            val hour = normalized / 60
            val minute = normalized % 60
            return String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        }

        fun persist() {
            if (suppressSave) return
            ViewerDefaultsStore.save(
                requireContext(),
                ViewerDefaultsStore.Defaults(
                    scrollMode = selectedScrollMode,
                    singlePage = selectedSinglePage,
                    rotationLocked = selectedRotationLocked,
                    zoomMode = selectedZoomMode,
                    zoomPercent = selectedZoomPercent,
                    toolbarPlacement = selectedToolbarPlacement,
                    fullscreen = selectedFullscreen,
                    nightMode = darkFilterMode == ThreeStateMode.ALWAYS_ON,
                    contrastOverlay = nightLightMode == ThreeStateMode.ALWAYS_ON,
                    darkFilterAuto = darkFilterMode == ThreeStateMode.AUTO,
                    darkFilterStartMinute = selectedDarkFilterStart,
                    darkFilterEndMinute = selectedDarkFilterEnd,
                    nightLightAuto = nightLightMode == ThreeStateMode.AUTO,
                    nightLightStartMinute = selectedNightLightStart,
                    nightLightEndMinute = selectedNightLightEnd,
                    highContrast = selectedHighContrast,
                    disableRecentFiles = selectedDisableRecents
                )
            )
        }

        fun refreshDirectionUi() {
            setSelected(buttonScrollVTopToBottom.parent as View, selectedScrollMode == "VERTICAL_TOP_TO_BOTTOM")
            setSelected(buttonScrollVBottomToTop.parent as View, selectedScrollMode == "VERTICAL_BOTTOM_TO_TOP")
            setSelected(buttonScrollHLeftToRight.parent as View, selectedScrollMode == "HORIZONTAL_LEFT_TO_RIGHT")
            setSelected(buttonScrollHRightToLeft.parent as View, selectedScrollMode == "HORIZONTAL_RIGHT_TO_LEFT")
        }

        fun refreshZoomUi() {
            val isAuto = selectedZoomMode == ViewerDefaultsStore.ZOOM_MODE_ADAPT
            textZoomValue.text = if (isAuto) {
                getString(R.string.viewer_defaults_zoom_mode_auto)
            } else {
                getString(R.string.zoom_status_perc).replace("%d", selectedZoomPercent.toString())
            }
            // Dim the whole column (icon + "Zoom in/out" label together) when the
            // stepper is inactive in Auto mode. In high-contrast mode keep full
            // opacity like every other control, which never relies on dimming.
            val zoomAlpha = if (selectedHighContrast || !isAuto) 1.0f else 0.45f
            (buttonZoomDecrease.parent as View).alpha = zoomAlpha
            (buttonZoomIncrease.parent as View).alpha = zoomAlpha
        }

        fun refreshToggleUi() {
            setSelected(buttonSinglePageOn.parent as View, selectedSinglePage)
            setSelected(buttonSinglePageOff.parent as View, !selectedSinglePage)

            setSelected(buttonRotationOn.parent as View, selectedRotationLocked)
            setSelected(buttonRotationOff.parent as View, !selectedRotationLocked)

            setSelected(
                buttonToolbarTop.parent as View,
                selectedToolbarPlacement == ViewerDefaultsStore.TOOLBAR_PLACEMENT_TOP
            )
            setSelected(
                buttonToolbarBottom.parent as View,
                selectedToolbarPlacement == ViewerDefaultsStore.TOOLBAR_PLACEMENT_BOTTOM
            )

            setSelected(buttonFullscreenOn.parent as View, selectedFullscreen)
            setSelected(buttonFullscreenOff.parent as View, !selectedFullscreen)

            setSelected(buttonHighContrastOn.parent as View, selectedHighContrast)
            setSelected(buttonHighContrastOff.parent as View, !selectedHighContrast)

            setSelected(buttonRecentsOn.parent as View, selectedDisableRecents)
            setSelected(buttonRecentsOff.parent as View, !selectedDisableRecents)

            // "Remove older than" only makes sense while recent files are kept.
            recentsMaxAgeContainer.visibility =
                if (selectedDisableRecents) View.GONE else View.VISIBLE
            val maxAgeLabel = RecentDocuments.maxAgeLabel(
                requireContext(),
                ViewerDefaultsStore.loadRecentsMaxAgeDays(requireContext())
            )
            recentsMaxAgeValue.text = maxAgeLabel
            recentsMaxAgeButton.contentDescription =
                getString(R.string.settings_recents_max_age) + ": " + maxAgeLabel
        }

        fun refreshDarkFilterUi() {
            setSelected(buttonDarkFilterOn.parent as View, darkFilterMode == ThreeStateMode.ALWAYS_ON)
            setSelected(buttonDarkFilterAuto, darkFilterMode == ThreeStateMode.AUTO)
            setSelected(buttonDarkFilterOff.parent as View, darkFilterMode == ThreeStateMode.OFF)
            darkFilterScheduleContainer.visibility =
                if (darkFilterMode == ThreeStateMode.AUTO) View.VISIBLE else View.GONE
            buttonDarkFilterStartTime.text = formatMinuteOfDay(selectedDarkFilterStart)
            buttonDarkFilterEndTime.text = formatMinuteOfDay(selectedDarkFilterEnd)
        }

        fun refreshNightLightUi() {
            setSelected(buttonNightLightOn.parent as View, nightLightMode == ThreeStateMode.ALWAYS_ON)
            setSelected(buttonNightLightAuto, nightLightMode == ThreeStateMode.AUTO)
            setSelected(buttonNightLightOff.parent as View, nightLightMode == ThreeStateMode.OFF)
            nightLightScheduleContainer.visibility =
                if (nightLightMode == ThreeStateMode.AUTO) View.VISIBLE else View.GONE
            buttonNightLightStartTime.text = formatMinuteOfDay(selectedNightLightStart)
            buttonNightLightEndTime.text = formatMinuteOfDay(selectedNightLightEnd)
        }

        fun applyDefaults(defaults: ViewerDefaultsStore.Defaults) {
            suppressSave = true

            selectedScrollMode = defaults.scrollMode
            selectedZoomMode = defaults.zoomMode
            selectedZoomPercent = defaults.zoomPercent
            selectedSinglePage = defaults.singlePage
            selectedRotationLocked = defaults.rotationLocked
            selectedToolbarPlacement = defaults.toolbarPlacement
            selectedFullscreen = defaults.fullscreen
            selectedHighContrast = defaults.highContrast
            selectedDisableRecents = defaults.disableRecentFiles

            darkFilterMode = when {
                defaults.darkFilterAuto -> ThreeStateMode.AUTO
                defaults.nightMode -> ThreeStateMode.ALWAYS_ON
                else -> ThreeStateMode.OFF
            }
            nightLightMode = when {
                defaults.nightLightAuto -> ThreeStateMode.AUTO
                defaults.contrastOverlay -> ThreeStateMode.ALWAYS_ON
                else -> ThreeStateMode.OFF
            }

            selectedDarkFilterStart = defaults.darkFilterStartMinute
            selectedDarkFilterEnd = defaults.darkFilterEndMinute
            selectedNightLightStart = defaults.nightLightStartMinute
            selectedNightLightEnd = defaults.nightLightEndMinute

            refreshDirectionUi()
            refreshZoomUi()
            refreshToggleUi()
            refreshDarkFilterUi()
            refreshNightLightUi()

            suppressSave = false
        }

        fun pickTime(initialMinute: Int, onPicked: (Int) -> Unit) {
            val hour = initialMinute / 60
            val minute = initialMinute % 60
            TimePickerDialog(requireContext(), { _, pickedHour, pickedMinute ->
                onPicked((pickedHour * 60) + pickedMinute)
            }, hour, minute, true).show()
        }

        applyDefaults(ViewerDefaultsStore.load(requireContext()))

        fun refreshAccentUi(selectedAccent: String) {
            accentSwatches.keys.forEach { key ->
                val isSelected = key == selectedAccent
                accentChecks[key]?.visibility = if (isSelected) View.VISIBLE else View.INVISIBLE
            }
            accentNames[selectedAccent]?.let { accentColorName.setText(it) }
        }

        fun refreshAccentSectionVisibility() {
            // When high-contrast mode is enabled the accent color is forced to
            // black, so hiding the picker avoids a misleading choice.
            val visibility = if (selectedHighContrast) View.GONE else View.VISIBLE
            accentColorLabel.visibility = visibility
            accentColorContainer.visibility = visibility
            accentColorName.visibility = visibility
        }

        refreshAccentUi(ViewerDefaultsStore.loadAccentColor(requireContext()))
        refreshAccentSectionVisibility()

        accentSwatches.forEach { (key, view) ->
            view.setOnClickListener {
                if (ViewerDefaultsStore.loadAccentColor(requireContext()) == key) return@setOnClickListener
                ViewerDefaultsStore.saveAccentColor(requireContext(), key)
                refreshAccentUi(key)
                // Recreate the activity so the new accent theme is applied everywhere.
                requireActivity().recreate()
            }
        }

        (buttonScrollVTopToBottom.parent as View).setOnClickListener {
            selectedScrollMode = "VERTICAL_TOP_TO_BOTTOM"
            refreshDirectionUi()
            persist()
        }
        (buttonScrollVBottomToTop.parent as View).setOnClickListener {
            selectedScrollMode = "VERTICAL_BOTTOM_TO_TOP"
            refreshDirectionUi()
            persist()
        }
        (buttonScrollHLeftToRight.parent as View).setOnClickListener {
            selectedScrollMode = "HORIZONTAL_LEFT_TO_RIGHT"
            refreshDirectionUi()
            persist()
        }
        (buttonScrollHRightToLeft.parent as View).setOnClickListener {
            selectedScrollMode = "HORIZONTAL_RIGHT_TO_LEFT"
            refreshDirectionUi()
            persist()
        }

        buttonZoomDecrease.setOnClickListener {
            if (selectedZoomMode == ViewerDefaultsStore.ZOOM_MODE_ADAPT) {
                selectedZoomMode = ViewerDefaultsStore.ZOOM_MODE_PERCENT
                selectedZoomPercent = 100
            }
            selectedZoomPercent = (selectedZoomPercent - 10).coerceAtLeast(10)
            refreshZoomUi()
            persist()
        }
        buttonZoomIncrease.setOnClickListener {
            if (selectedZoomMode == ViewerDefaultsStore.ZOOM_MODE_ADAPT) {
                selectedZoomMode = ViewerDefaultsStore.ZOOM_MODE_PERCENT
                selectedZoomPercent = 100
            }
            selectedZoomPercent = (selectedZoomPercent + 10).coerceAtMost(500)
            refreshZoomUi()
            persist()
        }
        textZoomValue.setOnClickListener {
            selectedZoomMode = if (selectedZoomMode == ViewerDefaultsStore.ZOOM_MODE_ADAPT) {
                ViewerDefaultsStore.ZOOM_MODE_PERCENT
            } else {
                ViewerDefaultsStore.ZOOM_MODE_ADAPT
            }
            if (selectedZoomMode == ViewerDefaultsStore.ZOOM_MODE_PERCENT && selectedZoomPercent !in 10..500) {
                selectedZoomPercent = 100
            }
            refreshZoomUi()
            persist()
        }

        buttonSinglePageOn.setOnClickListener {
            selectedSinglePage = true
            refreshToggleUi()
            persist()
        }
        buttonSinglePageOff.setOnClickListener {
            selectedSinglePage = false
            refreshToggleUi()
            persist()
        }

        buttonRotationOn.setOnClickListener {
            selectedRotationLocked = true
            refreshToggleUi()
            persist()
        }
        buttonRotationOff.setOnClickListener {
            selectedRotationLocked = false
            refreshToggleUi()
            persist()
        }

        buttonToolbarTop.setOnClickListener {
            selectedToolbarPlacement = ViewerDefaultsStore.TOOLBAR_PLACEMENT_TOP
            refreshToggleUi()
            persist()
        }
        buttonToolbarBottom.setOnClickListener {
            selectedToolbarPlacement = ViewerDefaultsStore.TOOLBAR_PLACEMENT_BOTTOM
            refreshToggleUi()
            persist()
        }

        buttonFullscreenOn.setOnClickListener {
            selectedFullscreen = true
            refreshToggleUi()
            persist()
        }
        buttonFullscreenOff.setOnClickListener {
            selectedFullscreen = false
            refreshToggleUi()
            persist()
        }

        fun applyHighContrast(enabled: Boolean) {
            if (selectedHighContrast == enabled) return
            selectedHighContrast = enabled
            refreshToggleUi()
            persist()
            // Recreate the activity so the high-contrast theme is applied everywhere.
            requireActivity().recreate()
        }
        buttonHighContrastOn.setOnClickListener { applyHighContrast(true) }
        buttonHighContrastOff.setOnClickListener { applyHighContrast(false) }

        buttonRecentsOn.setOnClickListener {
            selectedDisableRecents = true
            refreshToggleUi()
            persist()
        }
        buttonRecentsOff.setOnClickListener {
            selectedDisableRecents = false
            refreshToggleUi()
            persist()
        }

        recentsMaxAgeButton.setOnClickListener {
            val context = requireContext()
            val options = ViewerDefaultsStore.RECENTS_MAX_AGE_OPTIONS_DAYS
            val current = ViewerDefaultsStore.loadRecentsMaxAgeDays(context)
            OptionsBottomSheet.show(
                context = context,
                title = getString(R.string.settings_recents_max_age),
                options = options.map { RecentDocuments.maxAgeLabel(context, it) },
                selectedIndex = options.indexOf(current)
            ) { index ->
                if (!isAdded) return@show
                ViewerDefaultsStore.saveRecentsMaxAgeDays(requireContext(), options[index])
                RecentDocuments.removeExpired(requireContext())
                refreshToggleUi()
            }
        }

        buttonDarkFilterOn.setOnClickListener {
            darkFilterMode = ThreeStateMode.ALWAYS_ON
            refreshDarkFilterUi()
            persist()
        }
        buttonDarkFilterAuto.setOnClickListener {
            darkFilterMode = ThreeStateMode.AUTO
            refreshDarkFilterUi()
            persist()
        }
        buttonDarkFilterOff.setOnClickListener {
            darkFilterMode = ThreeStateMode.OFF
            refreshDarkFilterUi()
            persist()
        }

        buttonNightLightOn.setOnClickListener {
            nightLightMode = ThreeStateMode.ALWAYS_ON
            refreshNightLightUi()
            persist()
        }
        buttonNightLightAuto.setOnClickListener {
            nightLightMode = ThreeStateMode.AUTO
            refreshNightLightUi()
            persist()
        }
        buttonNightLightOff.setOnClickListener {
            nightLightMode = ThreeStateMode.OFF
            refreshNightLightUi()
            persist()
        }

        buttonDarkFilterStartTime.setOnClickListener {
            if (darkFilterMode != ThreeStateMode.AUTO) return@setOnClickListener
            pickTime(selectedDarkFilterStart) {
                selectedDarkFilterStart = it
                refreshDarkFilterUi()
                persist()
            }
        }
        buttonDarkFilterEndTime.setOnClickListener {
            if (darkFilterMode != ThreeStateMode.AUTO) return@setOnClickListener
            pickTime(selectedDarkFilterEnd) {
                selectedDarkFilterEnd = it
                refreshDarkFilterUi()
                persist()
            }
        }
        buttonNightLightStartTime.setOnClickListener {
            if (nightLightMode != ThreeStateMode.AUTO) return@setOnClickListener
            pickTime(selectedNightLightStart) {
                selectedNightLightStart = it
                refreshNightLightUi()
                persist()
            }
        }
        buttonNightLightEndTime.setOnClickListener {
            if (nightLightMode != ThreeStateMode.AUTO) return@setOnClickListener
            pickTime(selectedNightLightEnd) {
                selectedNightLightEnd = it
                refreshNightLightUi()
                persist()
            }
        }

        resetButton.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.viewer_defaults_reset_confirm_title))
                .setMessage(getString(R.string.viewer_defaults_reset_confirm_message))
                .setPositiveButton(getString(R.string.button_ok)) { _, _ ->
                    ViewerDefaultsStore.reset(requireContext())
                    applyDefaults(ViewerDefaultsStore.defaultDefaults())
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.viewer_defaults_reset_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton(getString(R.string.button_close), null)
                .show()
        }

        clearRecentsButton.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.viewer_defaults_clear_recents_confirm_title))
                .setMessage(getString(R.string.viewer_defaults_clear_recents_confirm_message))
                .setPositiveButton(getString(R.string.button_ok)) { _, _ ->
                    DatabaseHandler(requireContext()).deleteAllFiles()
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.viewer_defaults_clear_recents_done),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton(getString(R.string.button_close), null)
                .show()
        }

        return root
    }
}