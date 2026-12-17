package com.arvex.gaming.core.data.capability

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.StatFs
import android.view.Display
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.capability.DeviceDisplayInfo
import com.arvex.gaming.core.domain.capability.DeviceIdentity
import com.arvex.gaming.core.domain.capability.DeviceInfo
import com.arvex.gaming.core.domain.capability.DeviceInfoProvider
import com.arvex.gaming.core.domain.capability.DeviceMemoryInfo
import com.arvex.gaming.core.domain.capability.DeviceSensorInfo
import com.arvex.gaming.core.domain.capability.DisplayMode
import com.arvex.gaming.core.domain.capability.GraphicsInfo
import com.arvex.gaming.core.domain.capability.ProcessorInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

/**
 * Reads static device information from standard, unprivileged Android APIs.
 *
 * Static facts (identity, SoC, ABI, GPU info, total RAM/storage, hardware features, sensor
 * availability) are cached in memory. Dynamic facts (active refresh rate, supported display modes,
 * available logical processors) are read fresh on every call so they never go stale.
 *
 * [invalidate] clears the static cache. Concurrent requests share one static computation. Transient
 * (READ_FAILED) results are not cached, so the next call retries. Cancellation propagates.
 */
class AndroidDeviceInfoProvider(
    context: Context,
    private val eglReader: EglGraphicsInfoReader = EglGraphicsInfoReader(),
) : DeviceInfoProvider {

    private val appContext: Context = context.applicationContext

    private val mutex = Mutex()
    @Volatile
    private var staticCache: StaticFacts? = null
    @Volatile
    private var cacheVersion: Long = 0

    override suspend fun getDeviceInfo(): DeviceInfo {
        val static = getStaticFacts()
        return assembleDeviceInfo(static)
    }

    override fun invalidate() {
        staticCache = null
        cacheVersion++
    }

    private suspend fun getStaticFacts(): StaticFacts {
        staticCache?.let { return it }
        return mutex.withLock {
            staticCache?.let { return it }
            val versionAtStart = cacheVersion
            val facts = readStaticFacts()
            // Do not publish if invalidated during collection; do not cache transient failures.
            if (cacheVersion == versionAtStart && !hasTransientFailure(facts)) {
                staticCache = facts
            }
            facts
        }
    }

    private fun hasTransientFailure(facts: StaticFacts): Boolean =
        facts.socManufacturer is MetricReading.Unavailable &&
            (facts.socManufacturer as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.socModel is MetricReading.Unavailable &&
            (facts.socModel as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.gpuVendor is MetricReading.Unavailable &&
            (facts.gpuVendor as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.gpuRenderer is MetricReading.Unavailable &&
            (facts.gpuRenderer as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.openGlEsVersion is MetricReading.Unavailable &&
            (facts.openGlEsVersion as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.totalRamBytes is MetricReading.Unavailable &&
            (facts.totalRamBytes as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.storageTotalBytes is MetricReading.Unavailable &&
            (facts.storageTotalBytes as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED

    private suspend fun readStaticFacts(): StaticFacts {
        val egl = try {
            eglReader.read()
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            EglGraphicsResult(
                gpuVendor = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                gpuRenderer = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                openGlEsVersion = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            )
        }
        return StaticFacts(
            device = readDeviceIdentity(),
            socManufacturer = readSocManufacturer(),
            socModel = readSocModel(),
            hardwarePlatform = Build.HARDWARE ?: "",
            supportedAbis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
            gpuVendor = egl.gpuVendor,
            gpuRenderer = egl.gpuRenderer,
            openGlEsVersion = egl.openGlEsVersion,
            vulkanAvailable = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL),
            vulkanHardwareVersion = vulkanVersionFromFeatures(),
            vulkanLevel = vulkanLevelFromFeatures(),
            graphicsFeatureFlags = readGraphicsFeatureFlags(),
            totalRamBytes = readTotalRam(),
            storageTotalBytes = readStorageTotal(),
            hardwareFeatures = readHardwareFeatures(),
            sensors = readSensorAvailability(),
            sampledAt = Instant.now(),
        )
    }

    private fun assembleDeviceInfo(static: StaticFacts): DeviceInfo {
        return DeviceInfo(
            device = static.device,
            processor = ProcessorInfo(
                socManufacturer = static.socManufacturer,
                socModel = static.socModel,
                hardwarePlatform = static.hardwarePlatform,
                supportedAbis = static.supportedAbis,
                availableLogicalProcessors = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            ),
            graphics = GraphicsInfo(
                gpuVendor = static.gpuVendor,
                gpuRenderer = static.gpuRenderer,
                openGlEsVersion = static.openGlEsVersion,
                vulkanAvailable = static.vulkanAvailable,
                vulkanHardwareVersion = static.vulkanHardwareVersion,
                vulkanLevel = static.vulkanLevel,
                graphicsFeatureFlags = static.graphicsFeatureFlags,
            ),
            memory = DeviceMemoryInfo(
                totalRamBytes = static.totalRamBytes,
                storageTotalBytes = static.storageTotalBytes,
            ),
            display = readDisplay(),
            sensors = static.sensors,
            hardwareFeatures = static.hardwareFeatures,
            sampledAt = Instant.now(),
        )
    }

    private fun readDeviceIdentity(): DeviceIdentity = DeviceIdentity(
        manufacturer = Build.MANUFACTURER ?: "",
        brand = Build.BRAND ?: "",
        model = Build.MODEL ?: "",
        deviceCodename = Build.DEVICE ?: "",
        androidVersion = Build.VERSION.RELEASE ?: "",
        apiLevel = Build.VERSION.SDK_INT,
    )

    private fun readSocManufacturer(): MetricReading<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
        }
        return try {
            val value = Build.SOC_MANUFACTURER
            if (value.isNullOrBlank()) MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
            else MetricReading.Available(value)
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    private fun readSocModel(): MetricReading<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
        }
        return try {
            val value = Build.SOC_MODEL
            if (value.isNullOrBlank()) MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
            else MetricReading.Available(value)
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    private fun vulkanVersionFromFeatures(): MetricReading<Int> {
        return try {
            val features = appContext.packageManager.systemAvailableFeatures ?: emptyArray()
            val feature = features.firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
            if (feature != null && feature.version > 0) MetricReading.Available(feature.version)
            else MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    private fun vulkanLevelFromFeatures(): MetricReading<Int> {
        return try {
            val features = appContext.packageManager.systemAvailableFeatures ?: emptyArray()
            val feature = features.firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL }
            if (feature == null) MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
            else if (feature.version < 0) MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
            else MetricReading.Available(feature.version)
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    private fun readGraphicsFeatureFlags(): Set<String> {
        val pm = appContext.packageManager
        val flags = mutableSetOf<String>()
        if (pm.hasSystemFeature(PackageManager.FEATURE_OPENGLES_EXTENSION_PACK)) flags += "gles_aep"
        if (pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)) flags += "vulkan"
        if (pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)) flags += "vulkan_version"
        return flags
    }

    private fun readTotalRam(): MetricReading<Long> {
        return try {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            if (info.totalMem > 0) MetricReading.Available(info.totalMem)
            else MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    private fun readStorageTotal(): MetricReading<Long> {
        return try {
            val stat = StatFs(appContext.filesDir.absolutePath)
            val total = stat.blockCountLong * stat.blockSizeLong
            if (total > 0) MetricReading.Available(total)
            else MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            MetricReading.Unavailable(MetricUnavailability.READ_FAILED)
        }
    }

    private fun readDisplay(): DeviceDisplayInfo {
        return try {
            val display = defaultDisplay()
                ?: return DeviceDisplayInfo(
                    displayId = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                    supportedModes = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                    supportedRefreshRatesHz = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                    activeRefreshRateHz = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
                )
            val modes = display.supportedModes ?: emptyArray()
            val modeList = modes.mapNotNull { mode ->
                if (mode.physicalWidth > 0 && mode.physicalHeight > 0 && mode.refreshRate > 0f) {
                    DisplayMode(mode.physicalWidth, mode.physicalHeight, mode.refreshRate)
                } else null
            }
            val refreshRates = modeList.map { it.refreshRateHz }.distinct().sorted()
            val activeRate = display.refreshRate
            DeviceDisplayInfo(
                displayId = MetricReading.Available(display.displayId.toLong()),
                supportedModes = MetricReading.Available(modeList),
                supportedRefreshRatesHz = MetricReading.Available(refreshRates),
                activeRefreshRateHz = if (activeRate > 0f) MetricReading.Available(activeRate)
                else MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            )
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            DeviceDisplayInfo(
                displayId = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                supportedModes = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                supportedRefreshRatesHz = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                activeRefreshRateHz = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            )
        }
    }

    private fun defaultDisplay(): Display? {
        val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)
    }

    private fun readSensorAvailability(): DeviceSensorInfo {
        return try {
            val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val availableTypes = sensorManager
                ?.getSensorList(Sensor.TYPE_ALL)
                ?.map { it.type }
                ?.toSet()
                ?: emptySet()
            DeviceSensorInfo(
                availableSensorTypes = availableTypes,
                ambientTemperatureAvailable = sensorManager?.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE) != null,
                accelerometerAvailable = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null,
                gyroscopeAvailable = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null,
                magnetometerAvailable = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null,
            )
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            DeviceSensorInfo(
                availableSensorTypes = emptySet(),
                ambientTemperatureAvailable = false,
                accelerometerAvailable = false,
                gyroscopeAvailable = false,
                magnetometerAvailable = false,
            )
        }
    }

    private fun readHardwareFeatures(): Set<String> {
        return try {
            val pm = appContext.packageManager
            (pm.systemAvailableFeatures ?: emptyArray()).mapNotNull { it.name }.toSet()
        } catch (error: RuntimeException) {
            if (error is CancellationException) throw error
            emptySet()
        }
    }

    private data class StaticFacts(
        val device: DeviceIdentity,
        val socManufacturer: MetricReading<String>,
        val socModel: MetricReading<String>,
        val hardwarePlatform: String,
        val supportedAbis: List<String>,
        val gpuVendor: MetricReading<String>,
        val gpuRenderer: MetricReading<String>,
        val openGlEsVersion: MetricReading<String>,
        val vulkanAvailable: Boolean,
        val vulkanHardwareVersion: MetricReading<Int>,
        val vulkanLevel: MetricReading<Int>,
        val graphicsFeatureFlags: Set<String>,
        val totalRamBytes: MetricReading<Long>,
        val storageTotalBytes: MetricReading<Long>,
        val hardwareFeatures: Set<String>,
        val sensors: DeviceSensorInfo,
        val sampledAt: Instant,
    )

}