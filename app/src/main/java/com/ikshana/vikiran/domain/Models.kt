package com.ikshana.vikiran.domain

enum class SourceCategory {
    CELLULAR,
    WIFI,
    BLUETOOTH,
}

data class RfSource(
    val id: String,
    val name: String,
    val category: SourceCategory,
    val technology: String,
    val band: String,
    val frequencyHz: Double?,
    val frequencyAssumed: Boolean,
    val signalDbm: Double,
    val signalKind: String,
    val powerDensityWm2: Double?,
    val electricFieldVm: Double?,
    val referencePercent: Double?,
    val registered: Boolean,
    val detail: String?,
)

data class SarEntry(
    val manufacturers: List<String>,
    val marketingName: String,
    val modelPrefixes: List<String>,
    val sarHeadWkg: Double,
    val sarBodyWkg: Double,
    val standard: String,
    val source: String,
    val note: String,
)

data class CustomSar(
    val headWkg: Double,
    val bodyWkg: Double,
)

data class RawScan(
    val sources: List<RfSource>,
    val inCall: Boolean,
    val callStateKnown: Boolean,
    val canReadCells: Boolean,
    val hasServingCell: Boolean,
    val servingSignalDbm: Double?,
    val servingSignalKind: String?,
    val onCellularNetwork: Boolean,
    val onWifiNetwork: Boolean,
    val messages: List<String>,
    val manufacturer: String,
    val model: String,
    val timeMillis: Long,
)

enum class PhoneSarSource {
    CATALOG,
    USER,
    /** Model was not recognized. Declared value is the FCC 1.6 W/kg limit, so the result is not shown as lower than a phone tested at the legal maximum. */
    FCC_LIMIT_STAND_IN,
}

data class OwnPhoneEstimate(
    val marketingName: String?,
    val sarHeadWkg: Double,
    val sarBodyWkg: Double,
    val standard: String,
    val sourceLabel: String,
    val note: String?,
    val sarSource: PhoneSarSource,
    val activity: RadioActivity,
    val useHeadSar: Boolean,
    val declaredSarWkg: Double,
    val servingSignalDbm: Double?,
    val servingSignalKind: String?,
    val transmitFraction: Double,
    val transmitFractionAssumed: Boolean,
    val dutyCycle: Double,
    val estimatedSarWkg: Double,
    val percentOfLimit: Double,
    val activityNote: String?,
)

data class DashboardState(
    val outsidePercent: Double,
    val cellularPercent: Double,
    val wifiPercent: Double,
    val bluetoothPercent: Double,
    val ownPhone: OwnPhoneEstimate,
    val combinedPercent: Double,
    val zone: ExposureZone,
    val sources: List<RfSource>,
    val messages: List<String>,
    val manufacturer: String,
    val model: String,
    val updatedAtMillis: Long,
    val standard: ExposureStandard = ExposureStandard.FCC,
)

object SourceEvaluation {
    fun evaluate(
        id: String,
        name: String,
        category: SourceCategory,
        technology: String,
        band: String,
        frequencyHz: Double?,
        frequencyAssumed: Boolean,
        signalDbm: Double,
        signalKind: String,
        registered: Boolean = false,
        detail: String? = null,
    ): RfSource? {
        if (!ExposureMath.isPlausibleDbm(signalDbm)) return null
        val density = frequencyHz?.let { ExposureMath.powerDensityWattsPerM2(signalDbm, it) }
        val field = density?.let { ExposureMath.electricFieldVoltsPerMeter(it) }
        val percent = if (frequencyHz != null) {
            val value = ExposureMath.referenceLevelPercent(signalDbm, frequencyHz)
            if (value.isNaN()) null else value
        } else {
            null
        }
        return RfSource(
            id = id,
            name = name,
            category = category,
            technology = technology,
            band = band,
            frequencyHz = frequencyHz,
            frequencyAssumed = frequencyAssumed,
            signalDbm = signalDbm,
            signalKind = signalKind,
            powerDensityWm2 = density,
            electricFieldVm = field,
            referencePercent = percent,
            registered = registered,
            detail = detail,
        )
    }
}

object ExposureAssembler {
    fun assemble(
        raw: RawScan,
        catalog: List<SarEntry>,
        custom: CustomSar?,
        standard: ExposureStandard = ExposureStandard.FCC,
    ): DashboardState {
        val rated = raw.sources.map { source ->
            source.copy(referencePercent = percentFor(source, standard))
        }
        val outside = rated.sumOf { it.referencePercent ?: 0.0 }
        val cellular = rated
            .filter { it.category == SourceCategory.CELLULAR }
            .sumOf { it.referencePercent ?: 0.0 }
        val wifi = rated
            .filter { it.category == SourceCategory.WIFI }
            .sumOf { it.referencePercent ?: 0.0 }
        val bluetooth = rated
            .filter { it.category == SourceCategory.BLUETOOTH }
            .sumOf { it.referencePercent ?: 0.0 }

        val decision = ActivityRules.decide(
            inCall = raw.inCall,
            canReadCells = raw.canReadCells,
            hasServingCell = raw.hasServingCell,
            onCellularNetwork = raw.onCellularNetwork,
            onWifiNetwork = raw.onWifiNetwork,
        )
        val own = ownPhone(raw, catalog, custom, decision)
        val combined = outside + own.percentOfLimit
        return DashboardState(
            outsidePercent = outside,
            cellularPercent = cellular,
            wifiPercent = wifi,
            bluetoothPercent = bluetooth,
            ownPhone = own,
            combinedPercent = combined,
            zone = ExposureMath.exposureZone(combined),
            sources = rated.sortedByDescending { it.referencePercent ?: 0.0 },
            messages = raw.messages,
            manufacturer = raw.manufacturer,
            model = raw.model,
            updatedAtMillis = raw.timeMillis,
            standard = standard,
        )
    }

    private fun percentFor(source: RfSource, standard: ExposureStandard): Double? {
        val hz = source.frequencyHz ?: return null
        val density = source.powerDensityWm2 ?: return null
        val percent = ExposureMath.densityPercentOfLimit(density, hz, standard)
        return if (percent.isNaN()) null else percent
    }

    private fun ownPhone(
        raw: RawScan,
        catalog: List<SarEntry>,
        custom: CustomSar?,
        decision: ActivityDecision,
    ): OwnPhoneEstimate {
        val head: Double
        val body: Double
        val standard: String
        val sourceLabel: String
        val note: String?
        val marketingName: String?
        val sarSource: PhoneSarSource
        val matched = SarCatalog.match(catalog, raw.manufacturer, raw.model)
        if (custom != null) {
            head = custom.headWkg
            body = custom.bodyWkg
            standard = "Entered on this phone"
            sourceLabel = "Numbers you saved"
            note = "These replace the built-in table for this device."
            marketingName = matched?.marketingName
            sarSource = PhoneSarSource.USER
        } else if (matched != null) {
            head = matched.sarHeadWkg
            body = matched.sarBodyWkg
            standard = matched.standard
            sourceLabel = matched.source
            note = matched.note
            marketingName = matched.marketingName
            sarSource = PhoneSarSource.CATALOG
        } else {
            head = ExposureMath.FCC_SAR_LIMIT_W_KG
            body = ExposureMath.FCC_SAR_LIMIT_W_KG
            standard = "FCC maximum, because this model is not in the table"
            sourceLabel = "Stand-in at the FCC limit"
            note = "The result uses the highest phone rating the FCC allows, so an unrecognized phone is not shown as lower than that."
            marketingName = null
            sarSource = PhoneSarSource.FCC_LIMIT_STAND_IN
        }
        val fractionAssumed = raw.servingSignalDbm == null
        val fraction = raw.servingSignalDbm?.let(ExposureMath::transmitPowerFraction)
            ?: ExposureMath.assumedTransmitFraction(decision.activity)
        val declared = if (decision.useHeadSar) head else body
        val duty = ExposureMath.dutyCycle(decision.activity)
        val estimated = declared * fraction * duty
        return OwnPhoneEstimate(
            marketingName = marketingName,
            sarHeadWkg = head,
            sarBodyWkg = body,
            standard = standard,
            sourceLabel = sourceLabel,
            note = note,
            sarSource = sarSource,
            activity = decision.activity,
            useHeadSar = decision.useHeadSar,
            declaredSarWkg = declared,
            servingSignalDbm = raw.servingSignalDbm,
            servingSignalKind = raw.servingSignalKind,
            transmitFraction = fraction,
            transmitFractionAssumed = fractionAssumed,
            dutyCycle = duty,
            estimatedSarWkg = estimated,
            percentOfLimit = ExposureMath.sarPercentOfFcc(estimated),
            activityNote = decision.note,
        )
    }
}
