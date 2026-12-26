package com.firstcure.app.ui.scan

import android.Manifest
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.firstcure.app.R
import com.firstcure.app.databinding.ActivityScanBinding
import com.firstcure.app.ml.DetectionResult
import com.firstcure.app.ml.ImageQualityAgent
import com.firstcure.app.ml.SkinCancerClassifier
import com.firstcure.app.ui.result.ResultActivity
import com.firstcure.app.ui.scan.adapters.PreviewStripAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScanBinding
    private lateinit var cameraExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var flashMode = ImageCapture.FLASH_MODE_OFF

    private val capturedImages = mutableListOf<Uri>()
    private lateinit var previewAdapter: PreviewStripAdapter

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
        if (cameraGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { addImageToPreview(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()

        setupPreviewStrip()
        setupClickListeners()
        checkPermissions()
    }

    private fun setupPreviewStrip() {
        previewAdapter = PreviewStripAdapter(capturedImages) { position ->
            capturedImages.removeAt(position)
            previewAdapter.notifyItemRemoved(position)
            updatePreviewStripVisibility()
        }
        binding.rvPreviewStrip.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvPreviewStrip.adapter = previewAdapter
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener { finish() }
        binding.btnCapture.setOnClickListener { takePhoto() }
        binding.btnGallery.setOnClickListener {
            galleryLauncher.launch("image/*")
        }
        binding.btnFlash.setOnClickListener { toggleFlash() }
        binding.btnSwitchCamera.setOnClickListener { switchCamera() }
        binding.btnAnalyze.setOnClickListener {
            if (capturedImages.isEmpty()) {
                Toast.makeText(
                    this,
                    "Please capture or select at least one image",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                analyzeImages()
            }
        }
    }

    private fun checkPermissions() {
        val permissions = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                permissions.add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            }
        }
        permissionsLauncher.launch(permissions.toTypedArray())
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setFlashMode(flashMode)
                .build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            } catch (e: Exception) {
                Log.e("ScanActivity", "Camera bind failed", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun toggleFlash() {
        flashMode = when (flashMode) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
        imageCapture?.flashMode = flashMode
        Toast.makeText(this, "Flash mode: ${getFlashModeName()}", Toast.LENGTH_SHORT).show()
    }

    private fun getFlashModeName() = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> "On"
        ImageCapture.FLASH_MODE_AUTO -> "Auto"
        else -> "Off"
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        startCamera()
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        binding.shutterFlash.animate()
            .alpha(1f)
            .setDuration(50)
            .withEndAction {
                binding.shutterFlash.animate().alpha(0f).setDuration(50).start()
            }.start()

        val photoFile = File(cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions, ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val uri = Uri.fromFile(photoFile)
                    addImageToPreview(uri)
                }

                override fun onError(exc: ImageCaptureException) {
                    Toast.makeText(this@ScanActivity, "Photo capture failed", Toast.LENGTH_SHORT)
                        .show()
                }
            })
    }

    private fun addImageToPreview(uri: Uri) {
        capturedImages.add(uri)
        previewAdapter.notifyItemInserted(capturedImages.size - 1)
        updatePreviewStripVisibility()
        binding.rvPreviewStrip.smoothScrollToPosition(capturedImages.size - 1)
    }

    private fun updatePreviewStripVisibility() {
        binding.previewStripContainer.visibility =
            if (capturedImages.isEmpty()) View.GONE else View.VISIBLE
        binding.btnAnalyze.isEnabled = capturedImages.isNotEmpty()
    }

    private fun analyzeImages() {
        binding.loadingOverlay.visibility = View.VISIBLE
        binding.btnAnalyze.isEnabled = false

        lifecycleScope.launch {
            try {
                val classifier = SkinCancerClassifier(this@ScanActivity)
                val qualityAgent = ImageQualityAgent()

                val results = withContext(Dispatchers.IO) {
                    val tempResults = mutableListOf<DetectionResult>()
                    
                    for ((index, uri) in capturedImages.withIndex()) {
                        val inputStream = contentResolver.openInputStream(uri)!!
                        val bitmap = BitmapFactory.decodeStream(inputStream)
                        inputStream.close()

                        // 1. Run Quality Check Locally
                        Log.d("ScanActivity", "Agent: ImageQualityAgent started for image ${index + 1}")
                        val qualityResult = qualityAgent.checkQuality(bitmap)
                        Log.d("ScanActivity", "Agent: ImageQualityAgent result: passed=${qualityResult.passed}, details=${qualityResult.details}")

                        if (!qualityResult.passed) {
                            // If quality check fails for any image, we notify and stop
                            withContext(Dispatchers.Main) {
                                showQualityErrorDialog(index + 1, qualityResult.messages)
                                binding.loadingOverlay.visibility = View.GONE
                                binding.btnAnalyze.isEnabled = true
                            }
                            classifier.close()
                            return@withContext null
                        }

                        // 2. Classify Locally (TFLite logic) - Only if quality passed
                        Log.d("ScanActivity", "Agent: SkinCancerClassifier started for image ${index + 1}")
                        val stream = contentResolver.openInputStream(uri)!!
                        val classification = classifier.classify(stream)
                        stream.close()
                        Log.d("ScanActivity", "Agent: SkinCancerClassifier result: label=${classification.label}, confidence=${classification.confidence}")

                        tempResults.add(
                            DetectionResult(
                                label = classification.label,
                                confidence = classification.confidence,
                                isCancerous = classification.isCancerous,
                                imageUri = uri.toString(),
                                qualityPassed = true,
                                qualityMessages = qualityResult.messages
                            )
                        )
                    }
                    tempResults
                }

                classifier.close()

                // If results is null, it means a quality check failed and we've already handled it
                if (results != null) {
                    val intent = Intent(this@ScanActivity, ResultActivity::class.java).apply {
                        putParcelableArrayListExtra(ResultActivity.EXTRA_RESULTS, ArrayList(results))
                    }
                    startActivity(intent)
                    binding.loadingOverlay.visibility = View.GONE
                    binding.btnAnalyze.isEnabled = true
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@ScanActivity,
                    "Analysis failed: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                Log.e("ScanActivity", "Analysis error", e)
                binding.loadingOverlay.visibility = View.GONE
                binding.btnAnalyze.isEnabled = true
            }
        }
    }

    private fun showQualityErrorDialog(imageNumber: Int, messages: List<String>) {
        val messageText = messages.joinToString("\n• ", prefix = "• ")
        AlertDialog.Builder(this)
            .setTitle("Quality Check Failed (Image $imageNumber)")
            .setMessage("The captured image does not meet the quality requirements for a reliable diagnosis:\n\n$messageText\n\nPlease recapture the image or try another one.")
            .setPositiveButton("Recapture") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
