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
import com.arvex.gaming.core.domain.capability.DeviceInfoRead
import com.arvex.gaming.core.domain.capability.DeviceInfoSection
import com.arvex.gaming.core.domain.capability.DeviceMemoryInfo
import com.arvex.gaming.core.domain.capability.DeviceSensorInfo
import com.arvex.gaming.core.domain.capability.DisplayMode
import com.arvex.gaming.core.domain.capability.GraphicsInfo
import com.arvex.gaming.core.domain.capability.ProcessorInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.util.EnumMap

/**
 * Reads static device information from standard, unprivileged Android APIs.
 *
 * Facts are cached per [DeviceInfoSection] in memory. [readSections] reads and caches only the
 * requested sections, so a non-graphics read never initializes EGL. [invalidate] clears only the
 * requested sections. Display facts and the available logical processor count are read fresh on
 * every call so they never go stale.
 *
 * Concurrent requests share one computation per section through a mutex; [invalidate] increments a
 * per-section version so a read invalidated during collection is returned to its caller but not
 * cached. Transient (READ_FAILED) section results are not cached, so the next call retries.
 * Cancellation propagates.
 */
class AndroidDeviceInfoProvider(
    context: Context,
    private val eglReader: EglGraphicsInfoReader = EglGraphicsInfoReader(),
) : DeviceInfoProvider {

    private val appContext: Context = context.applicationContext

    private val mutex = Mutex()
    private val stateLock = Any()
    private val versions = EnumMap<DeviceInfoSection, Long>(DeviceInfoSection::class.java)

    @Volatile
    private var identityCache: DeviceIdentity? = null

    @Volatile
    private var processorCache: ProcessorStatic? = null

    @Volatile
    private var graphicsCache: GraphicsInfo? = null

    @Volatile
    private var memoryCache: DeviceMemoryInfo? = null

    @Volatile
    private var sensorsCache: DeviceSensorInfo? = null

    @Volatile
    private var hardwareFeaturesCache: Set<String>? = null

    override suspend fun getDeviceInfo(): DeviceInfo {
        val read = readSections(DeviceInfoSection.entries.toSet())
        return DeviceInfo(
            device = requireNotNull(read.identity),
            processor = requireNotNull(read.processor),
            graphics = requireNotNull(read.graphics),
            memory = requireNotNull(read.memory),
            display = requireNotNull(read.display),
            sensors = requireNotNull(read.sensors),
            hardwareFeatures = requireNotNull(read.hardwareFeatures),
            sampledAt = read.sampledAt,
        )
    }

    override suspend fun readSections(sections: Set<DeviceInfoSection>): DeviceInfoRead {
        val identity = if (DeviceInfoSection.IDENTITY in sections) getIdentity() else null
        val processor = if (DeviceInfoSection.PROCESSOR in sections) getProcessor() else null
        val graphics = if (DeviceInfoSection.GRAPHICS in sections) getGraphics() else null
        val memory = if (DeviceInfoSection.MEMORY in sections) getMemory() else null
        val display = if (DeviceInfoSection.DISPLAY in sections) readDisplay() else null
        val sensors = if (DeviceInfoSection.SENSORS in sections) getSensors() else null
        val features = if (DeviceInfoSection.HARDWARE_FEATURES in sections) getHardwareFeatures() else null
        return DeviceInfoRead(
            identity = identity,
            processor = processor,
            graphics = graphics,
            memory = memory,
            display = display,
            sensors = sensors,
            hardwareFeatures = features,
            sampledAt = Instant.now(),
        )
    }

    override fun invalidate() {
        invalidate(DeviceInfoSection.entries.toSet())
    }

    override fun invalidate(sections: Set<DeviceInfoSection>) {
        if (sections.isEmpty()) return
        synchronized(stateLock) {
            for (section in sections) {
                versions[section] = (versions[section] ?: 0L) + 1L
                when (section) {
                    DeviceInfoSection.IDENTITY -> identityCache = null
                    DeviceInfoSection.PROCESSOR -> processorCache = null
                    DeviceInfoSection.GRAPHICS -> graphicsCache = null
                    DeviceInfoSection.MEMORY -> memoryCache = null
                    // Display facts are read fresh on every call and are never cached.
                    DeviceInfoSection.DISPLAY -> Unit
                    DeviceInfoSection.SENSORS -> sensorsCache = null
                    DeviceInfoSection.HARDWARE_FEATURES -> hardwareFeaturesCache = null
                }
            }
        }
    }

    private suspend fun getIdentity(): DeviceIdentity = cachedSection(
        section = DeviceInfoSection.IDENTITY,
        cached = { identityCache },
        store = { identityCache = it },
        compute = { readDeviceIdentity() },
    )

    private suspend fun getProcessor(): ProcessorInfo {
        val facts = cachedSection(
            section = DeviceInfoSection.PROCESSOR,
            cached = { processorCache },
            store = { processorCache = it },
            compute = { readProcessorStatic() },
            cacheable = { !hasTransientSocFailure(it) },
        )
        return ProcessorInfo(
            socManufacturer = facts.socManufacturer,
            socModel = facts.socModel,
            hardwarePlatform = facts.hardwarePlatform,
            supportedAbis = facts.supportedAbis,
            availableLogicalProcessors = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
        )
    }

    private suspend fun getGraphics(): GraphicsInfo = cachedSection(
        section = DeviceInfoSection.GRAPHICS,
        cached = { graphicsCache },
        store = { graphicsCache = it },
        compute = { readGraphics() },
        cacheable = { !hasTransientGraphicsFailure(it) },
    )

    private suspend fun getMemory(): DeviceMemoryInfo = cachedSection(
        section = DeviceInfoSection.MEMORY,
        cached = { memoryCache },
        store = { memoryCache = it },
        compute = { readMemory() },
        cacheable = { !hasTransientMemoryFailure(it) },
    )

    private suspend fun getSensors(): DeviceSensorInfo = cachedSection(
        section = DeviceInfoSection.SENSORS,
        cached = { sensorsCache },
        store = { sensorsCache = it },
        compute = { readSensorAvailability() },
    )

    private suspend fun getHardwareFeatures(): Set<String> = cachedSection(
        section = DeviceInfoSection.HARDWARE_FEATURES,
        cached = { hardwareFeaturesCache },
        store = { hardwareFeaturesCache = it },
        compute = { readHardwareFeatures() },
    )

    private suspend fun <T> cachedSection(
        section: DeviceInfoSection,
        cached: () -> T?,
        store: (T) -> Unit,
        compute: suspend () -> T,
        cacheable: (T) -> Boolean = { true },
    ): T {
        cached()?.let { return it }
        return mutex.withLock {
            cached()?.let { return it }
            val versionAtStart = synchronized(stateLock) { versions[section] ?: 0L }
            val value = compute()
            if (cacheable(value)) {
                synchronized(stateLock) {
                    if ((versions[section] ?: 0L) == versionAtStart) {
                        store(value)
                    }
                }
            }
            value
        }
    }

    private suspend fun readGraphics(): GraphicsInfo {
        val egl = try {
            eglReader.read()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: RuntimeException) {
            EglGraphicsResult(
                gpuVendor = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                gpuRenderer = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
                openGlEsVersion = MetricReading.Unavailable(MetricUnavailability.READ_FAILED),
            )
        }
        return GraphicsInfo(
            gpuVendor = egl.gpuVendor,
            gpuRenderer = egl.gpuRenderer,
            openGlEsVersion = egl.openGlEsVersion,
            vulkanAvailable = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL),
            vulkanHardwareVersion = vulkanVersionFromFeatures(),
            vulkanLevel = vulkanLevelFromFeatures(),
            graphicsFeatureFlags = readGraphicsFeatureFlags(),
        )
    }

    private suspend fun readProcessorStatic(): ProcessorStatic = ProcessorStatic(
        socManufacturer = readSocManufacturer(),
        socModel = readSocModel(),
        hardwarePlatform = Build.HARDWARE ?: "",
        supportedAbis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
    )

    private suspend fun readMemory(): DeviceMemoryInfo = DeviceMemoryInfo(
        totalRamBytes = readTotalRam(),
        storageTotalBytes = readStorageTotal(),
    )

    private fun hasTransientSocFailure(facts: ProcessorStatic): Boolean =
        facts.socManufacturer is MetricReading.Unavailable &&
            (facts.socManufacturer as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.socModel is MetricReading.Unavailable &&
            (facts.socModel as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED

    private fun hasTransientGraphicsFailure(facts: GraphicsInfo): Boolean =
        facts.gpuVendor is MetricReading.Unavailable &&
            (facts.gpuVendor as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.gpuRenderer is MetricReading.Unavailable &&
            (facts.gpuRenderer as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.openGlEsVersion is MetricReading.Unavailable &&
            (facts.openGlEsVersion as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED

    private fun hasTransientMemoryFailure(facts: DeviceMemoryInfo): Boolean =
        facts.totalRamBytes is MetricReading.Unavailable &&
            (facts.totalRamBytes as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED ||
        facts.storageTotalBytes is MetricReading.Unavailable &&
            (facts.storageTotalBytes as MetricReading.Unavailable).reason == MetricUnavailability.READ_FAILED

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

    private data class ProcessorStatic(
        val socManufacturer: MetricReading<String>,
        val socModel: MetricReading<String>,
        val hardwarePlatform: String,
        val supportedAbis: List<String>,
    )
}
