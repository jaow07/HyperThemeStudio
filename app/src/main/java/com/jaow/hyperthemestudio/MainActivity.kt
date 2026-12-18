package com.jaow.hyperthemestudio

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.jaow.hyperthemestudio.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var selectedUri: Uri? = null
    private var selectedName: String = ""

    private val shizukuPermListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        updateShizukuStatus()
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Shizuku autorizado!", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = queryFileName(uri)
            binding.tvSelectedFile.text = "Selecionado: $selectedName"
            val guessedTitle = selectedName
                .removeSuffix(".zip").removeSuffix(".ZIP")
                .removeSuffix(".mtz").removeSuffix(".MTZ")
                .replace("_", " ")
            if (guessedTitle.isNotBlank()) {
                binding.etThemeName.setText(guessedTitle)
            }
            binding.btnInstallTheme.isEnabled = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Shizuku.addRequestPermissionResultListener(shizukuPermListener)
        ensureStoragePermission()
        updateShizukuStatus()

        binding.btnExtractIcons.setOnClickListener {
            if (!hasStoragePermission()) {
                ensureStoragePermission()
                return@setOnClickListener
            }
            val filter = when (binding.chipGroupFilter.checkedChipId) {
                R.id.chipUser -> IconExtractor.Filter.USER
                R.id.chipSystem -> IconExtractor.Filter.SYSTEM
                else -> IconExtractor.Filter.ALL
            }
            runExtraction(filter)
        }

        binding.btnAuthShizuku.setOnClickListener {
            try {
                if (!Shizuku.pingBinder()) {
                    Toast.makeText(this, "Abra o app Shizuku e inicie o serviço primeiro!", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    Shizuku.requestPermission(1001)
                } else {
                    updateShizukuStatus()
                }
            } catch (e: Throwable) {
                Toast.makeText(this, "Shizuku indisponível: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        binding.btnPickSource.setOnClickListener {
            pickFileLauncher.launch(arrayOf("*/*"))
        }

        binding.btnInstallTheme.setOnClickListener {
            val uri = selectedUri ?: return@setOnClickListener
            if (!isShizukuReady()) {
                Toast.makeText(this, "Autorize o Shizuku primeiro!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val title = binding.etThemeName.text?.toString()?.trim().orEmpty().ifBlank { "HyperIcons Custom" }
            runInstall(uri, selectedName, title)
        }

        binding.btnOpenThemes.setOnClickListener {
            val intent = packageManager.getLaunchIntentForPackage("com.android.thememanager")
            if (intent != null) {
                startActivity(intent)
            } else {
                Toast.makeText(this, "App Temas não encontrado", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateShizukuStatus()
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermListener)
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    private fun ensureStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } catch (_: Throwable) {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }
    }

    private fun isShizukuReady(): Boolean {
        return try {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    private fun updateShizukuStatus() {
        val (text, color) = try {
            when {
                !Shizuku.pingBinder() -> "Shizuku: serviço parado (abra o Shizuku)" to 0xFFFF6B6B.toInt()
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED ->
                    "Shizuku: conectado e autorizado ✓" to 0xFF6BCB77.toInt()
                else -> "Shizuku: rodando (toque em Autorizar)" to 0xFFFFB84D.toInt()
            }
        } catch (_: Throwable) {
            "Shizuku: não instalado/parado" to 0xFFFF6B6B.toInt()
        }
        binding.tvShizukuStatus.text = text
        binding.tvShizukuStatus.setTextColor(color)
    }

    private fun runExtraction(filter: IconExtractor.Filter) {
        binding.btnExtractIcons.isEnabled = false
        binding.progressExtract.visibility = View.VISIBLE
        binding.progressExtract.isIndeterminate = false
        binding.tvExtractStatus.text = "Listando aplicativos..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val res = IconExtractor.extract(this@MainActivity, filter) { done, total, pkg ->
                    runOnUiThread {
                        binding.progressExtract.max = total
                        binding.progressExtract.progress = done
                        binding.tvExtractStatus.text = "Extraindo $done/$total: $pkg"
                    }
                }
                withContext(Dispatchers.Main) {
                    binding.tvExtractStatus.text =
                        "Pronto! ${res.extractedCount}/${res.totalFound} PNGs salvos em:\n" +
                            "• ${res.outputDir.absolutePath}\n" +
                            "• ${res.outputZip.absolutePath}"
                    Toast.makeText(this@MainActivity, "${res.extractedCount} ícones extraídos!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Throwable) {
                withContext(Dispatchers.Main) {
                    binding.tvExtractStatus.text = "Erro: ${e.message}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    binding.btnExtractIcons.isEnabled = true
                }
            }
        }
    }

    private fun runInstall(uri: Uri, displayName: String, title: String) {
        binding.btnInstallTheme.isEnabled = false
        binding.tvInstallLog.text = ""
        fun appendLog(msg: String) {
            runOnUiThread {
                binding.tvInstallLog.append("• $msg\n")
            }
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val mtz = MtzBuilder.prepareMtz(this@MainActivity, uri, displayName, title, ::appendLog)
                ThemeInstaller.installMtzViaShizuku(this@MainActivity, mtz, title, ::appendLog)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Instalado! Abra o app Temas e aplique.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Throwable) {
                appendLog("ERRO: ${e.message}")
            } finally {
                withContext(Dispatchers.Main) {
                    binding.btnInstallTheme.isEnabled = true
                }
            }
        }
    }

    private fun queryFileName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: "arquivo"
        }
        return uri.lastPathSegment ?: "arquivo"
    }
}
