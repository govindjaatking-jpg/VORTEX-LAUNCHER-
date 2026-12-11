package com.movtery.zalithlauncher.ui.fragment.settings

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.movtery.anim.AnimPlayer
import com.movtery.anim.animations.Animations
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.databinding.SettingsFragmentControlBinding
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.ui.fragment.ControlButtonFragment
import com.movtery.zalithlauncher.utils.path.PathManager
import net.kdt.pojavlaunch.Tools
import java.io.File
import com.movtery.zalithlauncher.ui.fragment.CustomMouseFragment
import com.movtery.zalithlauncher.ui.fragment.FragmentWithAnim
import com.movtery.zalithlauncher.ui.fragment.settings.wrapper.BaseSettingsWrapper
import com.movtery.zalithlauncher.ui.fragment.settings.wrapper.SeekBarSettingsWrapper
import com.movtery.zalithlauncher.ui.fragment.settings.wrapper.SwitchSettingsWrapper
import com.movtery.zalithlauncher.utils.ZHTools
import fr.spse.gamepad_remapper.Remapper
import net.kdt.pojavlaunch.fragments.GamepadMapperFragment

class ControlSettingsFragment() : AbstractSettingsFragment(R.layout.settings_fragment_control, SettingCategory.CONTROL) {
    private lateinit var binding: SettingsFragmentControlBinding
    private var parentFragment: FragmentWithAnim? = null

    constructor(parentFragment: FragmentWithAnim?) : this() {
        this.parentFragment = parentFragment
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = SettingsFragmentControlBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val context = requireContext()
        SwitchSettingsWrapper(
            context,
            AllSettings.disableGestures,
            binding.disableGesturesLayout,
            binding.disableGestures
        )

        SwitchSettingsWrapper(
            context,
            AllSettings.disableDoubleTap,
            binding.disableDoubleTapLayout,
            binding.disableDoubleTap
        )

        SeekBarSettingsWrapper(
            context,
            AllSettings.timeLongPressTrigger,
            binding.timeLongPressTriggerLayout,
            binding.timeLongPressTriggerTitle,
            binding.timeLongPressTriggerSummary,
            binding.timeLongPressTriggerValue,
            binding.timeLongPressTrigger,
            "ms"
        )

        SeekBarSettingsWrapper(
            context,
            AllSettings.buttonScale,
            binding.buttonscaleLayout,
            binding.buttonscaleTitle,
            binding.buttonscaleSummary,
            binding.buttonscaleValue,
            binding.buttonscale,
            "%"
        )

        SwitchSettingsWrapper(
            context,
            AllSettings.buttonAllCaps,
            binding.buttonAllCapsLayout,
            binding.buttonAllCaps
        )

        SeekBarSettingsWrapper(
            context,
            AllSettings.mouseScale,
            binding.mousescaleLayout,
            binding.mousescaleTitle,
            binding.mousescaleSummary,
            binding.mousescaleValue,
            binding.mousescale,
            "%"
        )

        SeekBarSettingsWrapper(
            context,
            AllSettings.mouseSpeed,
            binding.mousespeedLayout,
            binding.mousespeedTitle,
            binding.mousespeedSummary,
            binding.mousespeedValue,
            binding.mousespeed,
            "%"
        )

        SwitchSettingsWrapper(
            context,
            AllSettings.virtualMouseStart,
            binding.mouseStartLayout,
            binding.mouseStart
        )

        BaseSettingsWrapper(
            context,
            binding.customMouseLayout
        ) {
            parentFragment?.apply {
                ZHTools.swapFragmentWithAnim(
                    this,
                    CustomMouseFragment::class.java,
                    CustomMouseFragment.TAG,
                    null
                )
            }
        }

        binding.controlPresetValue.text = controlPresetLabel(File(AllSettings.defaultCtrl.getValue()).name)
        BaseSettingsWrapper(context, binding.controlPresetLayout) {
            showControlPresetDialog()
        }

        BaseSettingsWrapper(context, binding.controlEditorLayout) {
            parentFragment?.apply {
                ZHTools.swapFragmentWithAnim(
                    this,
                    ControlButtonFragment::class.java,
                    ControlButtonFragment.TAG,
                    null
                )
            }
        }

        SwitchSettingsWrapper(
            context,
            AllSettings.enableGyro,
            binding.enableGyroLayout,
            binding.enableGyro
        )

        SeekBarSettingsWrapper(
            context,
            AllSettings.gyroSensitivity,
            binding.gyroSensitivityLayout,
            binding.gyroSensitivityTitle,
            binding.gyroSensitivitySummary,
            binding.gyroSensitivityValue,
            binding.gyroSensitivity,
            "%"
        )

        SeekBarSettingsWrapper(
            context,
            AllSettings.gyroSampleRate,
            binding.gyroSampleRateLayout,
            binding.gyroSampleRateTitle,
            binding.gyroSampleRateSummary,
            binding.gyroSampleRateValue,
            binding.gyroSampleRate,
            "ms"
        )

        SwitchSettingsWrapper(
            context,
            AllSettings.gyroSmoothing,
            binding.gyroSmoothingLayout,
            binding.gyroSmoothing
        )

        SwitchSettingsWrapper(
            context,
            AllSettings.gyroInvertX,
            binding.gyroInvertXLayout,
            binding.gyroInvertX
        )

        SwitchSettingsWrapper(
            context,
            AllSettings.gyroInvertY,
            binding.gyroInvertYLayout,
            binding.gyroInvertY
        )

        BaseSettingsWrapper(
            context,
            binding.changeControllerBindingsLayout
        ) {
            parentFragment?.apply {
                ZHTools.swapFragmentWithAnim(
                    this,
                    GamepadMapperFragment::class.java,
                    GamepadMapperFragment.TAG,
                    null
                )
            }
        }

        BaseSettingsWrapper(
            context,
            binding.resetControllerBindingsLayout
        ) {
            Remapper.wipePreferences(context)
            Toast.makeText(context, R.string.setting_controller_map_wiped, Toast.LENGTH_SHORT)
                .show()
        }

        SeekBarSettingsWrapper(
            context,
            AllSettings.deadZoneScale,
            binding.gamepadDeadzoneScaleLayout,
            binding.gamepadDeadzoneScaleTitle,
            binding.gamepadDeadzoneScaleSummary,
            binding.gamepadDeadzoneScaleValue,
            binding.gamepadDeadzoneScale,
            "%"
        )

        val mGyroAvailable =
            (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager).getDefaultSensor(
                Sensor.TYPE_GYROSCOPE
            ) != null
        binding.enableGyroCategory.visibility = if (mGyroAvailable) View.VISIBLE else View.GONE

        computeVisibility()
    }

    override fun onChange() {
        super.onChange()
        computeVisibility()
    }

    override fun slideIn(animPlayer: AnimPlayer) {
        animPlayer.apply(AnimPlayer.Entry(binding.root, Animations.BounceInDown))
    }

    private fun showControlPresetDialog() {
        val context = requireContext()
        val labels = arrayOf(
            context.getString(R.string.vortex_preset_client),
            context.getString(R.string.vortex_preset_mojo),
            context.getString(R.string.vortex_preset_velocity),
            context.getString(R.string.vortex_preset_classic)
        )
        val files = arrayOf("mojo_client_controls.json", "mojo_controls.json", "vortex_controls.json", "default.json")
        val selected = files.indexOf(File(AllSettings.defaultCtrl.getValue()).name)
        AlertDialog.Builder(context, R.style.CustomAlertDialogTheme)
            .setTitle(R.string.vortex_controls_title)
            .setSingleChoiceItems(labels, selected) { dialog, which ->
                dialog.dismiss()
                if (which == 0) AlertDialog.Builder(context)
                    .setMessage(R.string.vortex_client_help)
                    .setPositiveButton(android.R.string.ok, null).show()
                try {
                    Tools.copyAssetFile(context, files[which], PathManager.DIR_CTRLMAP_PATH, false)
                    val preset = File(PathManager.DIR_CTRLMAP_PATH, files[which])
                    if (!preset.isFile) throw java.io.IOException("Preset was not copied")
                    AllSettings.defaultCtrl.put(preset.absolutePath).save()
                    binding.controlPresetValue.text = labels[which]
                    Toast.makeText(context, R.string.vortex_preset_applied, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Tools.showError(context, e)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun controlPresetLabel(fileName: String): String = when (fileName) {
        "mojo_client_controls.json" -> getString(R.string.vortex_preset_client)
        "mojo_controls.json" -> getString(R.string.vortex_preset_mojo)
        "vortex_controls.json" -> getString(R.string.vortex_preset_velocity)
        "default.json" -> getString(R.string.vortex_preset_classic)
        else -> fileName
    }

    private fun computeVisibility() {
        binding.apply {
            setViewVisibility(
                timeLongPressTriggerLayout,
                !AllSettings.disableGestures.getValue()
            )
            setViewVisibility(gyroSensitivityLayout, AllSettings.enableGyro.getValue())
            setViewVisibility(gyroSampleRateLayout, AllSettings.enableGyro.getValue())
            setViewVisibility(gyroInvertXLayout, AllSettings.enableGyro.getValue())
            setViewVisibility(gyroInvertYLayout, AllSettings.enableGyro.getValue())
            setViewVisibility(gyroSmoothingLayout, AllSettings.enableGyro.getValue())
        }
    }

    private fun setViewVisibility(view: View, visible: Boolean) {
        view.visibility = if (visible) View.VISIBLE else View.GONE
    }
}