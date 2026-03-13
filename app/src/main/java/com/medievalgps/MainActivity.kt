package com.medievalgps

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.medievalgps.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MedievalGpsViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchLocation(this)
        } else {
            viewModel // triggers idle state; show message via snackbar
            showError(getString(R.string.error_permission_denied))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        viewModel.uiState.observe(this) { state ->
            updateUi(state)
        }

        binding.locateButton.setOnClickListener {
            checkPermissionAndLocate()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, ApiKeyActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun checkPermissionAndLocate() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            viewModel.fetchLocation(this)
        } else {
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun updateUi(state: UiState) {
        when (state) {
            is UiState.Idle -> {
                binding.progressBar.visibility = View.GONE
                binding.statusText.text = getString(R.string.hint_tap_to_locate)
                binding.statusText.visibility = View.VISIBLE
                binding.resultCard.visibility = View.GONE
                binding.locateButton.isEnabled = true
            }
            is UiState.Loading -> {
                binding.progressBar.visibility = View.VISIBLE
                binding.statusText.text = state.message
                binding.statusText.visibility = View.VISIBLE
                binding.resultCard.visibility = View.GONE
                binding.locateButton.isEnabled = false
            }
            is UiState.Success -> {
                binding.progressBar.visibility = View.GONE
                binding.statusText.visibility = View.GONE
                binding.resultCard.visibility = View.VISIBLE
                binding.locateButton.isEnabled = true

                with(state.result) {
                    binding.coordinatesText.text = getString(
                        R.string.coordinates_format, latitude, longitude
                    )
                    binding.modernNameText.text = modernName
                    binding.medievalNameText.text = medievalName
                    binding.medievalContextText.text = medievalContext
                }
            }
            is UiState.Error -> {
                binding.progressBar.visibility = View.GONE
                binding.resultCard.visibility = View.GONE
                binding.locateButton.isEnabled = true
                showError(state.message)
            }
        }
    }

    private fun showError(message: String) {
        binding.statusText.text = message
        binding.statusText.visibility = View.VISIBLE
    }
}
