package com.research.edgeids

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.research.edgeids.telemetry.BenchmarkExecutionState
import com.research.edgeids.telemetry.BenchmarkModelDisplayItem
import com.research.edgeids.telemetry.BenchmarkSuite
import com.research.edgeids.telemetry.CpuProfiler
import com.research.edgeids.telemetry.CsvReportItem
import com.research.edgeids.telemetry.CsvReportManager
import com.research.edgeids.telemetry.HardwareProfiler
import com.research.edgeids.telemetry.LiveTelemetryGraphView
import com.research.edgeids.telemetry.MemoryProfiler
import com.research.edgeids.vpn.IdsVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // Tab Navigation (Facebook style, no emojis)
    private lateinit var tabLive: TextView
    private lateinit var tabBenchmark: TextView
    private lateinit var tabReports: TextView

    // Pages
    private lateinit var pageLive: ScrollView
    private lateinit var pageBenchmark: ScrollView
    private lateinit var pageReports: ScrollView

    // Badges & Headers
    private lateinit var tvHeaderPageBadge: TextView
    private lateinit var tvHwPageBadge: TextView
    private lateinit var tvStatusBadge: TextView

    // Page 1: Dashboard
    private lateinit var tvStatus: TextView
    private lateinit var tvLatencyBreakdown: TextView
    private lateinit var tvMemoryInfo: TextView
    private lateinit var btnToggle: Button
    private lateinit var tvRecentCount: TextView
    private lateinit var llRecentModelsContainer: LinearLayout

    // Page 2: Benchmarks & Live Telemetry Graphs
    private lateinit var graphCpu: LiveTelemetryGraphView
    private lateinit var graphRam: LiveTelemetryGraphView

    // Page 2: Benchmark Runner UI & Controls
    private lateinit var tvBenchmarkStateBadge: TextView
    private lateinit var tvLiveModelName: TextView
    private lateinit var tvLiveModelPrecision: TextView
    private lateinit var tvLiveModelDataset: TextView
    private lateinit var tvLiveLatencyHero: TextView
    private lateinit var tvLiveThroughputIps: TextView
    private lateinit var tvLiveMedianMs: TextView
    private lateinit var tvLiveMaxMs: TextView
    private lateinit var tvLiveWeightMb: TextView
    private lateinit var tvBenchmarkProgressText: TextView
    private lateinit var tvBenchmarkEta: TextView
    private lateinit var tvBenchmarkStatus: TextView
    private lateinit var pbBenchmark: ProgressBar
    private lateinit var btnStartBenchmark: Button
    private lateinit var btnPauseBenchmark: Button
    private lateinit var btnStopBenchmark: Button

    // Page 3: Hardware & Reports
    private lateinit var tvHardwareDetails: TextView
    private lateinit var tvCsvSummary: TextView
    private lateinit var tvCsvLocation: TextView
    private lateinit var btnSaveDownloads: Button
    private lateinit var btnShareCsv: Button
    private lateinit var btnManageCsvs: Button
    private lateinit var btnDeleteCsvs: Button

    // Benchmark Suite state
    private lateinit var suite: BenchmarkSuite
    private var benchmarkJob: Job? = null

    private val vpnLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = Intent(this, IdsVpnService::class.java).apply {
                action = IdsVpnService.ACTION_START
                putExtra("MODEL_PATH", "models/ssl_logistic_rl_int8.onnx")
            }
            startService(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Find Tab views
        tabLive = findViewById(R.id.tabLive)
        tabBenchmark = findViewById(R.id.tabBenchmark)
        tabReports = findViewById(R.id.tabReports)

        // Find Page views
        pageLive = findViewById(R.id.pageLive)
        pageBenchmark = findViewById(R.id.pageBenchmark)
        pageReports = findViewById(R.id.pageReports)

        // Badges
        tvHeaderPageBadge = findViewById(R.id.tvHeaderPageBadge)
        tvHwPageBadge = findViewById(R.id.tvHwPageBadge)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)

        // Page 1: Dashboard
        tvStatus = findViewById(R.id.tvStatus)
        tvLatencyBreakdown = findViewById(R.id.tvLatencyBreakdown)
        tvMemoryInfo = findViewById(R.id.tvMemoryInfo)
        btnToggle = findViewById(R.id.btnToggle)
        tvRecentCount = findViewById(R.id.tvRecentCount)
        llRecentModelsContainer = findViewById(R.id.llRecentModelsContainer)

        // Page 2: Benchmarks & Live Telemetry Graphs
        graphCpu = findViewById(R.id.graphCpu)
        graphCpu.lineColor = Color.parseColor("#2D88FF")
        graphCpu.graphTitle = "Model CPU"
        graphCpu.unit = "%"
        graphCpu.maxCeiling = 30f

        graphRam = findViewById(R.id.graphRam)
        graphRam.lineColor = Color.parseColor("#31A24C")
        graphRam.graphTitle = "Model RAM"
        graphRam.unit = "MB"
        graphRam.maxCeiling = 35f

        // Page 2: Benchmark Runner UI & Controls
        tvBenchmarkStateBadge = findViewById(R.id.tvBenchmarkStateBadge)
        tvLiveModelName = findViewById(R.id.tvLiveModelName)
        tvLiveModelPrecision = findViewById(R.id.tvLiveModelPrecision)
        tvLiveModelDataset = findViewById(R.id.tvLiveModelDataset)
        tvLiveLatencyHero = findViewById(R.id.tvLiveLatencyHero)
        tvLiveThroughputIps = findViewById(R.id.tvLiveThroughputIps)
        tvLiveMedianMs = findViewById(R.id.tvLiveMedianMs)
        tvLiveMaxMs = findViewById(R.id.tvLiveMaxMs)
        tvLiveWeightMb = findViewById(R.id.tvLiveWeightMb)
        tvBenchmarkProgressText = findViewById(R.id.tvBenchmarkProgressText)
        tvBenchmarkEta = findViewById(R.id.tvBenchmarkEta)
        tvBenchmarkStatus = findViewById(R.id.tvBenchmarkStatus)
        pbBenchmark = findViewById(R.id.pbBenchmark)
        btnStartBenchmark = findViewById(R.id.btnStartBenchmark)
        btnPauseBenchmark = findViewById(R.id.btnPauseBenchmark)
        btnStopBenchmark = findViewById(R.id.btnStopBenchmark)

        // Page 3: Reports & HW
        tvHardwareDetails = findViewById(R.id.tvHardwareDetails)
        tvCsvSummary = findViewById(R.id.tvCsvSummary)
        tvCsvLocation = findViewById(R.id.tvCsvLocation)
        btnSaveDownloads = findViewById(R.id.btnSaveDownloads)
        btnShareCsv = findViewById(R.id.btnShareCsv)
        btnManageCsvs = findViewById(R.id.btnManageCsvs)
        btnDeleteCsvs = findViewById(R.id.btnDeleteCsvs)

        // Setup Tab switching
        setupTabNavigation()

        // 1. Auto-detect and display hardware profile & 16 KB page size
        displayHardwareInfo()

        // 2. Discover models and auto-download model weights on first launch
        suite = BenchmarkSuite(this)
        val downloader = com.research.edgeids.telemetry.ModelDownloader(this)

        lifecycleScope.launch {
            if (!downloader.isModelsInstalled()) {
                tvBenchmarkStatus.text = "First Launch: Initializing ONNX Model Weights..."
                downloader.autoDownloadAndInstallModels(
                    onProgress = { _, _, msg ->
                        tvBenchmarkStatus.text = msg
                    },
                    onComplete = { success, count ->
                        val discovered = suite.discoverModels()
                        resetBenchmarkUi(discovered.size)
                        populateRecentModels(suite)
                        Toast.makeText(this@MainActivity, "Ready! Initialized $count ONNX models.", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                val discovered = suite.discoverModels()
                resetBenchmarkUi(discovered.size)
                populateRecentModels(suite)
            }
        }

        // 3. Benchmark Runner Controls (Start/Resume, Pause, Stop/Restart)
        btnStartBenchmark.setOnClickListener {
            startOrResumeBenchmark()
        }
        btnPauseBenchmark.setOnClickListener {
            pauseBenchmark()
        }
        btnStopBenchmark.setOnClickListener {
            stopBenchmark()
        }

        // 5. Live VPN Toggle
        btnToggle.setOnClickListener {
            if (IdsVpnService.isRunning.get()) {
                val intent = Intent(this, IdsVpnService::class.java).apply {
                    action = IdsVpnService.ACTION_STOP
                }
                startService(intent)
            } else {
                prepareVpn()
            }
        }

        // 6. CSV Management Actions
        updateCsvSection()

        btnSaveDownloads.setOnClickListener {
            val reports = CsvReportManager.listReports(this)
            if (reports.isNotEmpty()) {
                CsvReportManager.saveToDownloads(this, reports.first().file)
            } else {
                Toast.makeText(this, "No CSV reports found yet", Toast.LENGTH_SHORT).show()
            }
        }

        btnShareCsv.setOnClickListener {
            val reports = CsvReportManager.listReports(this)
            if (reports.isNotEmpty()) {
                CsvReportManager.shareReport(this, reports.first().file)
            } else {
                Toast.makeText(this, "No CSV reports found yet", Toast.LENGTH_SHORT).show()
            }
        }

        btnManageCsvs.setOnClickListener {
            showCsvManagerDialog()
        }

        btnDeleteCsvs.setOnClickListener {
            showDeleteConfirmDialog()
        }

        // 7. Start live telemetry ticker
        startUiUpdater()

        // 8. Check intent for automated triggers
        val targetTab = intent?.getIntExtra("TAB_INDEX", 0) ?: 0
        switchToTab(targetTab)
        if (intent?.getBooleanExtra("AUTO_BENCHMARK", false) == true) {
            switchToTab(1)
            startOrResumeBenchmark()
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        runOnUiThread {
            if (intent?.hasExtra("TAB_INDEX") == true) {
                switchToTab(intent.getIntExtra("TAB_INDEX", 0))
            }
            if (intent?.getBooleanExtra("AUTO_BENCHMARK", false) == true) {
                switchToTab(1)
                startOrResumeBenchmark()
            }
        }
    }

    private fun setupTabNavigation() {
        tabLive.setOnClickListener { switchToTab(0) }
        tabBenchmark.setOnClickListener { switchToTab(1) }
        tabReports.setOnClickListener { switchToTab(2) }
    }

    private fun switchToTab(index: Int) {
        val activeBg = Color.parseColor("#2D88FF")
        val inactiveBg = Color.parseColor("#242526")
        val activeText = Color.WHITE
        val inactiveText = Color.parseColor("#B0B3B8")

        when (index) {
            0 -> {
                pageLive.visibility = View.VISIBLE
                pageBenchmark.visibility = View.GONE
                pageReports.visibility = View.GONE

                tabLive.setBackgroundColor(activeBg)
                tabLive.setTextColor(activeText)
                tabBenchmark.setBackgroundColor(inactiveBg)
                tabBenchmark.setTextColor(inactiveText)
                tabReports.setBackgroundColor(inactiveBg)
                tabReports.setTextColor(inactiveText)
            }
            1 -> {
                pageLive.visibility = View.GONE
                pageBenchmark.visibility = View.VISIBLE
                pageReports.visibility = View.GONE

                tabLive.setBackgroundColor(inactiveBg)
                tabLive.setTextColor(inactiveText)
                tabBenchmark.setBackgroundColor(activeBg)
                tabBenchmark.setTextColor(activeText)
                tabReports.setBackgroundColor(inactiveBg)
                tabReports.setTextColor(inactiveText)
            }
            2 -> {
                pageLive.visibility = View.GONE
                pageBenchmark.visibility = View.GONE
                pageReports.visibility = View.VISIBLE

                tabLive.setBackgroundColor(inactiveBg)
                tabLive.setTextColor(inactiveText)
                tabBenchmark.setBackgroundColor(inactiveBg)
                tabBenchmark.setTextColor(inactiveText)
                tabReports.setBackgroundColor(activeBg)
                tabReports.setTextColor(activeText)
            }
        }
    }

    private fun displayHardwareInfo() {
        val hw = HardwareProfiler.getDeviceInfo(this)
        val pageSizeKb = hw.pageSizeBytes / 1024
        val pageText = if (hw.is16KbPage) "16 KB NATIVE" else "16 KB READY (${pageSizeKb}KB MODE)"
        tvHeaderPageBadge.text = pageText
        tvHwPageBadge.text = pageText

        tvHardwareDetails.text = """
            - SoC / Platform:      ${hw.cpuSoC}
            - CPU Architecture:    ${hw.supportedAbis} (${hw.cpuCores} Cores)
            - Kernel Page Size:    ${hw.pageSizeBytes} Bytes (${if (hw.is16KbPage) "16 KB Android 15+" else "4 KB Standard / 16 KB Aligned"})
            - GPU Renderer:        ${hw.gpuRenderer}
            - GPU Vendor:          ${hw.gpuVendor}
            - System RAM:          ${hw.totalRamMb} MB Total
            - Android Version:     ${hw.androidVersion} (API ${hw.apiLevel})
            - Device Hardware:     ${hw.deviceCode}
        """.trimIndent()
    }

    /**
     * Starts or Resumes the automated 96-model benchmark run.
     */
    private fun startOrResumeBenchmark() {
        val models = suite.discoverModels()
        if (models.isEmpty()) {
            tvBenchmarkStatus.text = "No models found in /sdcard/Android/data/.../models/"
            return
        }

        pbBenchmark.max = models.size

        // Update button states for RUNNING
        tvBenchmarkStateBadge.text = "RUNNING"
        tvBenchmarkStateBadge.setBackgroundResource(R.drawable.badge_green)

        btnStartBenchmark.isEnabled = false
        btnStartBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

        btnPauseBenchmark.isEnabled = true
        btnPauseBenchmark.text = "PAUSE"
        btnPauseBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F59E0B"))

        btnStopBenchmark.isEnabled = true
        btnStopBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FA383E"))

        benchmarkJob = lifecycleScope.launch {
            suite.runBenchmark(
                models = models,
                warmupRuns = 20,
                benchmarkRuns = 100,
                onLiveTelemetry = { cpu, ram ->
                    lifecycleScope.launch(Dispatchers.Main) {
                        graphCpu.addDataPoint(cpu)
                        graphRam.addDataPoint(ram)
                    }
                },
                onLiveModelStats = { stats ->
                    lifecycleScope.launch(Dispatchers.Main) {
                        tvLiveModelName.text = stats.modelName
                        tvLiveModelPrecision.text = stats.precision
                        tvLiveModelPrecision.setBackgroundResource(
                            if (stats.precision == "INT8") R.drawable.badge_green else R.drawable.badge_purple
                        )
                        tvLiveModelDataset.text = stats.dataset
                        tvLiveLatencyHero.text = String.format(Locale.US, "%.2f ms", stats.currentLatencyMs)
                        tvLiveThroughputIps.text = String.format(Locale.US, "%,.0f IPS", stats.throughputIps)
                        tvLiveMedianMs.text = String.format(Locale.US, "%.2f ms", stats.medianLatencyMs)
                        tvLiveMaxMs.text = String.format(Locale.US, "%.2f ms", stats.maxLatencyMs)
                        tvLiveWeightMb.text = String.format(Locale.US, "%.2f MB", stats.weightMb)

                        pbBenchmark.progress = stats.index
                        val percent = if (stats.total > 0) (stats.index * 100) / stats.total else 0
                        tvBenchmarkProgressText.text = "Progress: ${stats.index} / ${stats.total} ($percent%)"
                        tvBenchmarkEta.text = "${stats.total - stats.index} remaining"
                        tvBenchmarkStatus.text = "Testing: ${stats.modelName} (Mean: ${String.format(Locale.US, "%.4f", stats.currentLatencyMs)} ms)"
                    }
                }
            )

            withContext(Dispatchers.Main) {
                when (suite.executionState) {
                    BenchmarkExecutionState.PAUSED -> {
                        tvBenchmarkStateBadge.text = "PAUSED"
                        tvBenchmarkStateBadge.setBackgroundResource(R.drawable.badge_amber)

                        btnStartBenchmark.isEnabled = true
                        btnStartBenchmark.text = "RESUME BENCHMARK"
                        btnStartBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2D88FF"))

                        btnPauseBenchmark.isEnabled = false
                        btnPauseBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

                        btnStopBenchmark.isEnabled = true
                        btnStopBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FA383E"))

                        tvBenchmarkStatus.text = "Benchmark paused at model ${suite.currentModelIndex + 1} of ${models.size}."
                    }
                    BenchmarkExecutionState.STOPPED -> {
                        resetBenchmarkUi(models.size)
                    }
                    else -> { // COMPLETED
                        tvBenchmarkStateBadge.text = "FINISHED"
                        tvBenchmarkStateBadge.setBackgroundResource(R.drawable.badge_green)

                        btnStartBenchmark.isEnabled = true
                        btnStartBenchmark.text = "START FROM NEW"
                        btnStartBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2D88FF"))

                        btnPauseBenchmark.isEnabled = false
                        btnPauseBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

                        btnStopBenchmark.isEnabled = false
                        btnStopBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

                        tvBenchmarkStatus.text = "Benchmark complete for all ${models.size} models! Single device report saved."
                        updateCsvSection()
                        populateRecentModels(suite)
                    }
                }
            }
        }
    }

    /**
     * Pauses the active benchmark run.
     */
    private fun pauseBenchmark() {
        suite.pause()
        tvBenchmarkStateBadge.text = "PAUSED"
        tvBenchmarkStateBadge.setBackgroundResource(R.drawable.badge_amber)

        btnStartBenchmark.isEnabled = true
        btnStartBenchmark.text = "RESUME BENCHMARK"
        btnStartBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2D88FF"))

        btnPauseBenchmark.isEnabled = false
        btnPauseBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

        btnStopBenchmark.isEnabled = true
        btnStopBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FA383E"))

        tvBenchmarkStatus.text = "Benchmark paused. Click Resume to continue."
    }

    /**
     * Stops the benchmark run and resets progress to start from new.
     */
    private fun stopBenchmark() {
        suite.stop()
        benchmarkJob?.cancel()
        val models = suite.discoverModels()
        resetBenchmarkUi(models.size)
        updateCsvSection()
        populateRecentModels(suite)
        Toast.makeText(this, "Benchmark stopped. Ready to start from new.", Toast.LENGTH_SHORT).show()
    }

    /**
     * Resets the Benchmark Runner UI to IDLE / clean state.
     */
    private fun resetBenchmarkUi(totalModels: Int) {
        tvBenchmarkStateBadge.text = "IDLE"
        tvBenchmarkStateBadge.setBackgroundResource(R.drawable.badge_purple)

        btnStartBenchmark.isEnabled = true
        btnStartBenchmark.text = "RUN BENCHMARK"
        btnStartBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2D88FF"))

        btnPauseBenchmark.isEnabled = false
        btnPauseBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

        btnStopBenchmark.isEnabled = false
        btnStopBenchmark.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3A3B3C"))

        pbBenchmark.progress = 0
        tvBenchmarkProgressText.text = "Progress: 0 / $totalModels (0%)"
        tvBenchmarkEta.text = "$totalModels models remaining"
        tvBenchmarkStatus.text = "Ready: Discovered $totalModels models on device"

        tvLiveModelName.text = "Ready to benchmark"
        tvLiveModelPrecision.text = "INT8"
        tvLiveModelDataset.text = "CIC IIoT 2023"
        tvLiveLatencyHero.text = "0.00 ms"
        tvLiveThroughputIps.text = "0 IPS"
        tvLiveMedianMs.text = "0.00 ms"
        tvLiveMaxMs.text = "0.00 ms"
        tvLiveWeightMb.text = "0.00 MB"

        graphCpu.addDataPoint(0f)
        graphRam.addDataPoint(0f)
    }

    /**
     * Populates all 96 tested models with their latency in ms in the scrollable Dashboard container.
     */
    private fun populateRecentModels(suite: BenchmarkSuite) {
        lifecycleScope.launch(Dispatchers.IO) {
            val records = suite.loadRecentBenchmarkRecords()
            withContext(Dispatchers.Main) {
                llRecentModelsContainer.removeAllViews()
                tvRecentCount.text = "${records.size} MODELS"

                for (item in records) {
                    val itemView = createModelLatencyRow(item)
                    llRecentModelsContainer.addView(itemView)
                }
            }
        }
    }

    private fun createModelLatencyRow(item: BenchmarkModelDisplayItem): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#242526"))
            val pad = (10 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins(0, 0, 0, (6 * resources.displayMetrics.density).toInt())
            layoutParams = lp
        }

        // Top line: Name + Precision chip
        val topLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvName = TextView(this).apply {
            text = item.modelName
            setTextColor(Color.parseColor("#E4E6EB"))
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvPrecision = TextView(this).apply {
            text = item.precision
            textSize = 9.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (item.precision == "INT8") Color.parseColor("#A7F3D0") else Color.parseColor("#BAE6FD"))
            setBackgroundResource(if (item.precision == "INT8") R.drawable.badge_green else R.drawable.badge_purple)
        }

        topLine.addView(tvName)
        topLine.addView(tvPrecision)

        // Middle line: Latency in ms (Mean / Median / Max) & Throughput IPS
        val tvLatency = TextView(this).apply {
            text = String.format(
                Locale.US,
                "Latency: %.2f ms (Median: %.2f ms | Max: %.2f ms)\nThroughput: %,.0f IPS | Size: %.2f MB | %s",
                item.meanLatencyMs, item.medianLatencyMs, item.maxLatencyMs,
                item.throughputIps, item.weightMb, item.dataset
            )
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 11.5f
            typeface = Typeface.MONOSPACE
            val topPad = (4 * resources.displayMetrics.density).toInt()
            setPadding(0, topPad, 0, 0)
        }

        // Bottom line: Deployment Verdict
        val tvVerdict = TextView(this).apply {
            text = "Verdict: ${item.verdict}"
            setTextColor(
                when {
                    item.verdict.contains("Highly practical", ignoreCase = true) -> Color.parseColor("#31A24C")
                    item.verdict.contains("Practical for low", ignoreCase = true) -> Color.parseColor("#F59E0B")
                    else -> Color.parseColor("#FA383E")
                }
            )
            textSize = 11f
            val topPad = (2 * resources.displayMetrics.density).toInt()
            setPadding(0, topPad, 0, 0)
        }

        row.addView(topLine)
        row.addView(tvLatency)
        row.addView(tvVerdict)

        return row
    }

    private fun updateCsvSection() {
        val reports = CsvReportManager.listReports(this)
        if (reports.isEmpty()) {
            tvCsvSummary.text = "No CSV reports generated on this device yet."
            tvCsvLocation.text = "Files directory: /Android/data/${packageName}/files/benchmarks/"
            btnSaveDownloads.isEnabled = false
            btnShareCsv.isEnabled = false
            btnDeleteCsvs.isEnabled = false
        } else {
            val totalKb = reports.sumOf { it.sizeKb }
            val latest = reports.first()
            tvCsvSummary.text = "- Found ${reports.size} Report(s) on device (${totalKb} KB total)\n" +
                    "- Active: ${latest.deviceTag} (${latest.recordCount} records, ${latest.sizeKb} KB)"
            tvCsvLocation.text = "Device Report:\n${latest.file.absolutePath}"
            btnSaveDownloads.isEnabled = true
            btnShareCsv.isEnabled = true
            btnDeleteCsvs.isEnabled = true
        }
    }

    private fun showCsvManagerDialog() {
        val reports = CsvReportManager.listReports(this)
        if (reports.isEmpty()) {
            Toast.makeText(this, "No CSV reports found", Toast.LENGTH_SHORT).show()
            return
        }

        val items = reports.map { r ->
            "${r.name}\nDevice: ${r.deviceTag} | ${r.recordCount} rows | ${r.sizeKb} KB\nDate: ${r.lastModifiedFormatted}"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Device Reports (${reports.size})")
            .setItems(items) { _, which ->
                showSingleReportOptionsDialog(reports[which])
            }
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showSingleReportOptionsDialog(item: CsvReportItem) {
        val options = arrayOf(
            "Preview First 18 Lines",
            "Save to Public Downloads",
            "Share via Android Sheet",
            "Delete Report"
        )
        AlertDialog.Builder(this)
            .setTitle(item.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val preview = CsvReportManager.getPreview(item.file, 18)
                        AlertDialog.Builder(this)
                            .setTitle("Preview: ${item.name}")
                            .setMessage(preview)
                            .setPositiveButton("OK", null)
                            .show()
                    }
                    1 -> {
                        CsvReportManager.saveToDownloads(this, item.file)
                    }
                    2 -> {
                        CsvReportManager.shareReport(this, item.file)
                    }
                    3 -> {
                        if (CsvReportManager.deleteReport(item.file)) {
                            Toast.makeText(this, "Deleted ${item.name}", Toast.LENGTH_SHORT).show()
                            updateCsvSection()
                        } else {
                            Toast.makeText(this, "Failed to delete file", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteConfirmDialog() {
        AlertDialog.Builder(this)
            .setTitle("Delete All Reports?")
            .setMessage("Are you sure you want to delete all benchmark CSV reports on this device?")
            .setPositiveButton("Delete All") { _, _ ->
                val reports = CsvReportManager.listReports(this)
                var count = 0
                for (r in reports) {
                    if (CsvReportManager.deleteReport(r.file)) count++
                }
                Toast.makeText(this, "Deleted $count report(s)", Toast.LENGTH_SHORT).show()
                updateCsvSection()
                val suite = BenchmarkSuite(this)
                populateRecentModels(suite)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun prepareVpn() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            vpnLauncher.launch(intent)
        } else {
            val startIntent = Intent(this, IdsVpnService::class.java).apply {
                action = IdsVpnService.ACTION_START
                putExtra("MODEL_PATH", "models/ssl_logistic_rl_int8.onnx")
            }
            startService(startIntent)
        }
    }

    private fun startUiUpdater() {
        lifecycleScope.launch(Dispatchers.Main) {
            while (true) {
                val running = IdsVpnService.isRunning.get()
                if (running) {
                    tvStatusBadge.text = "ACTIVE"
                    tvStatusBadge.setBackgroundResource(R.drawable.badge_green)
                    tvStatus.text = "Status: ACTIVE (Inspecting live traffic via tun0)"
                    btnToggle.text = "Stop Live VPN"
                    btnToggle.setBackgroundColor(Color.parseColor("#FA383E"))
                } else {
                    tvStatusBadge.text = "STOPPED"
                    tvStatusBadge.setBackgroundResource(R.drawable.badge_red)
                    tvStatus.text = "Status: STOPPED (Local VpnService in standby)"
                    btnToggle.text = "Start Live VPN"
                    btnToggle.setBackgroundColor(Color.parseColor("#2D88FF"))
                }

                // Sample live CPU and isolated model RAM during ticker
                // When idle / no active model running, strictly returns 0.0% and 0.0 MB
                val cpu = CpuProfiler.sampleProcessCpuUsage()
                val ram = CpuProfiler.sampleModelRamUsage(0L)
                graphCpu.addDataPoint(cpu)
                graphRam.addDataPoint(ram)

                val total = IdsVpnService.packetCounter.get()
                val alerts = IdsVpnService.alertCounter.get()

                tvLatencyBreakdown.text = """
                    - Total Packets Ingested: $total
                    - Threat Alerts Triggered: $alerts
                    ----------------------------------------------
                    - Stage 1 (Capture):      ${String.format(Locale.US, "%.4f", IdsVpnService.lastCaptureMs)} ms
                    - Stage 2 (Extraction):   ${String.format(Locale.US, "%.4f", IdsVpnService.lastExtractMs)} ms
                    - Stage 3 (ONNX Infer):   ${String.format(Locale.US, "%.4f", IdsVpnService.lastInferMs)} ms
                    ----------------------------------------------
                    - Total E2E Latency:      ${String.format(Locale.US, "%.4f", IdsVpnService.lastE2eMs)} ms
                """.trimIndent()

                val mem = MemoryProfiler.capture()
                tvMemoryInfo.text = """
                    - Total Process RSS:  ${String.format(Locale.US, "%.2f", mem.rssMb)} MB
                    - Peak RSS (VmHWM):   ${String.format(Locale.US, "%.2f", mem.vmHwmMb)} MB
                    - Native Heap (ORT):  ${String.format(Locale.US, "%.2f", mem.nativeHeapMb)} MB
                    - Dalvik Heap (ART):  ${String.format(Locale.US, "%.2f", mem.dalvikPssMb)} MB
                    - Kernel Page Size:   ${mem.pageSizeBytes / 1024} KB (${if (mem.pageSizeBytes >= 16384) "16KB Android 15+" else "4KB Standard / 16KB Compliant"})
                """.trimIndent()

                delay(1000)
            }
        }
    }
}
