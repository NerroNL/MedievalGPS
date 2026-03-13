package com.medievalgps

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.medievalgps.databinding.ActivityApiKeyBinding

class ApiKeyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityApiKeyBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityApiKeyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.title_api_key)

        val prefs = getSharedPreferences(MedievalGpsViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        binding.apiKeyInput.setText(prefs.getString(MedievalGpsViewModel.KEY_API_KEY, ""))

        binding.saveButton.setOnClickListener {
            val key = binding.apiKeyInput.text?.toString()?.trim() ?: ""
            prefs.edit().putString(MedievalGpsViewModel.KEY_API_KEY, key).apply()
            Toast.makeText(this, getString(R.string.msg_api_key_saved), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
