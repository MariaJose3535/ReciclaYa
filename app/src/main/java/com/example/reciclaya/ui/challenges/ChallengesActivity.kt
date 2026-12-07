package com.example.reciclaya.ui.challenges

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.reciclaya.R
import com.example.reciclaya.databinding.ActivityChallengesBinding
import com.example.reciclaya.util.AppPrefs

class ChallengesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChallengesBinding
    private lateinit var viewModel: ChallengesViewModel
    private lateinit var adapter: RetoAdapter

    override fun onCreate(setupBundle: Bundle?) {
        super.onCreate(setupBundle)
        binding = ActivityChallengesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val factory = ChallengesViewModelFactory(application)
        viewModel = ViewModelProvider(this, factory)[ChallengesViewModel::class.java]

        setupRecyclerView()
        setupObservers()
        setupListeners()
        applyThemeAndLanguage()
    }

    override fun onResume() {
        super.onResume()
        viewModel.cargarRetos()
        applyThemeAndLanguage()
    }

    private fun setupRecyclerView() {
        adapter = RetoAdapter(emptyList()) { reto ->
            viewModel.reclamarRecompensa(reto)
        }
        binding.rvRetos.apply {
            layoutManager = LinearLayoutManager(this@ChallengesActivity)
            adapter = this@ChallengesActivity.adapter
        }
    }

    private fun setupObservers() {
        viewModel.retosState.observe(this) { retos ->
            adapter.updateData(retos)
        }

        viewModel.generalProgressState.observe(this) { progressText ->
            binding.tvGeneralProgressBadge.text = progressText
        }

        viewModel.claimSuccess.observe(this) { message ->
            if (!message.isNullOrEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupListeners() {
        binding.btnBackChallenges.setOnClickListener {
            finish()
        }
    }

    private fun applyThemeAndLanguage() {
        val isDark = AppPrefs.isDarkMode(this)
        val isEnglish = AppPrefs.getLanguage(this) == "English"

        val rootBg = if (isDark) Color.parseColor("#121212") else ContextCompat.getColor(this, R.color.bg_light)
        binding.rootLayoutChallenges.setBackgroundColor(rootBg)

        binding.tvChallengesTitle.text = if (isEnglish) "Weekly challenges" else "Retos semanales"
        binding.tvChallengesDate.text = if (isEnglish) "Week 14–20 Sep 2026" else "Semana 14–20 sep 2026"
    }
}
