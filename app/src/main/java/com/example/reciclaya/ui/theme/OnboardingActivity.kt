package com.example.reciclaya

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton

data class OnboardingSlide(
    val title: String,
    val description: String,
    val bgColorRes: Int,
    val iconRes: Int
)

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var dotsContainer: LinearLayout
    private lateinit var btnNext: MaterialButton
    private lateinit var btnSkip: MaterialButton

    private val slides = listOf(
        OnboardingSlide(
            "Escanea cualquier\nproducto",
            "Usa la cámara para leer el código de barras y descubre cómo reciclarlo.",
            R.color.green_primary,
            R.drawable.img_slide_1
        ),
        OnboardingSlide(
            "Registra tu impacto",
            "Cada ítem reciclado suma eco-puntos y reduce tu huella de carbono.",
            R.color.blue_slide,
            R.drawable.img_slide_2
        ),
        OnboardingSlide(
            "Únete a la comunidad",
            "Compite en retos, desbloquea logros y cuida el planeta junto a miles.",
            R.color.purple_slide,
            R.drawable.img_slide_3
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.viewPager)
        dotsContainer = findViewById(R.id.dotsContainer)
        btnNext = findViewById(R.id.btnNext)
        btnSkip = findViewById(R.id.btnSkip)

        viewPager.adapter = OnboardingAdapter(slides)
        setupDots(0)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                setupDots(position)
                if (position == slides.size - 1) {
                    btnNext.text = "Comenzar"
                    btnSkip.text = "Ya tengo cuenta"
                } else {
                    btnNext.text = "Siguiente →"
                    btnSkip.text = "Saltar"
                }
            }
        })

        btnNext.setOnClickListener {
            if (viewPager.currentItem < slides.size - 1) {
                viewPager.currentItem += 1
            } else {
                goToLogin()
            }
        }

        btnSkip.setOnClickListener {
            goToLogin()
        }
    }

    private fun setupDots(currentPos: Int) {
        dotsContainer.removeAllViews()
        for (i in slides.indices) {
            val dot = View(this).apply {
                val width = if (i == currentPos) 24 else 8
                val params = LinearLayout.LayoutParams(width * 2, 16)
                params.setMargins(8, 0, 8, 0)
                layoutParams = params
                setBackgroundColor(
                    ContextCompat.getColor(
                        this@OnboardingActivity,
                        if (i == currentPos) R.color.green_button else R.color.text_gray
                    )
                )
            }
            dotsContainer.addView(dot)
        }
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    inner class OnboardingAdapter(private val items: List<OnboardingSlide>) :
        RecyclerView.Adapter<OnboardingAdapter.SlideViewHolder>() {

        inner class SlideViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val topContainer: FrameLayout = view.findViewById(R.id.topContainer)
            val ivIcon: ImageView = view.findViewById(R.id.ivSlideIcon)
            val tvTitle: TextView = view.findViewById(R.id.tvSlideTitle)
            val tvDesc: TextView = view.findViewById(R.id.tvSlideDesc)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_onboarding_slide, parent, false)
            return SlideViewHolder(view)
        }

        override fun onBindViewHolder(holder: SlideViewHolder, position: Int) {
            val item = items[position]
            holder.topContainer.setBackgroundColor(
                ContextCompat.getColor(this@OnboardingActivity, item.bgColorRes)
            )
            holder.ivIcon.setImageResource(item.iconRes)
            holder.tvTitle.text = item.title
            holder.tvDesc.text = item.description
        }

        override fun getItemCount() = items.size
    }
}
