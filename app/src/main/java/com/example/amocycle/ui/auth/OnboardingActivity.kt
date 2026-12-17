package com.example.amocycle.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.amocycle.R
import com.example.amocycle.databinding.ActivityOnboardingBinding
import com.example.amocycle.databinding.ItemOnboardingPageBinding
import com.example.amocycle.utils.amoApp

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding

    private data class SlideItem(
        val imageRes: Int,
        val title: String,
        val description: String
    )

    private val slides = listOf(
        SlideItem(
            imageRes = R.drawable.img_tambak_udang,
            title = "Pemantauan Mudah",
            description = "Akses status kadar amonia secara real-time dan kelola data tambak Anda kapan saja, di mana saja, langsung dari ponsel Anda."
        ),
        SlideItem(
            imageRes = R.drawable.img_onboarding_sensor,
            title = "Terhubung & Terintegrasi",
            description = "Data pemantauan kualitas air tercatat otomatis di backend AmoCycle, menghubungkan pemilik tambak dan penanganan kolam secara cepat."
        ),
        SlideItem(
            imageRes = R.drawable.img_onboarding_fertilizer,
            title = "Solusi Pupuk Berkualitas",
            description = "Optimalkan pencatatan penanganan limbah amonia agar siap diolah menjadi pupuk organik yang bernilai dan ramah lingkungan."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.onboardingRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.viewPagerOnboarding.adapter = OnboardingAdapter(slides)
        renderDots(0)
        updateNextButton(0)

        binding.viewPagerOnboarding.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                renderDots(position)
                updateNextButton(position)
            }
        })

        binding.btnNextOnboarding.setOnClickListener {
            val current = binding.viewPagerOnboarding.currentItem
            if (current < slides.lastIndex) {
                binding.viewPagerOnboarding.currentItem = current + 1
            } else {
                finishOnboarding()
            }
        }
    }

    private fun updateNextButton(position: Int) {
        binding.btnNextOnboarding.text = if (position == slides.lastIndex) {
            "Masuk ke aplikasi"
        } else {
            "Berikutnya"
        }
    }

    private fun renderDots(activeIndex: Int) {
        binding.layoutDots.removeAllViews()
        val density = resources.displayMetrics.density
        slides.indices.forEach { index ->
            val dot = View(this)
            val isActive = index == activeIndex
            val widthPx = ((if (isActive) 22 else 8) * density).toInt()
            val heightPx = (8 * density).toInt()
            val marginPx = (4 * density).toInt()
            val params = LinearLayout.LayoutParams(widthPx, heightPx).apply {
                setMargins(0, 0, marginPx * 2, 0)
            }
            dot.layoutParams = params
            dot.setBackgroundResource(R.drawable.bg_chip_active)
            dot.background.setTint(
                ContextCompat.getColor(this, R.color.white).let { white ->
                    if (isActive) white else (white and 0x00FFFFFF) or 0x66000000
                }
            )
            binding.layoutDots.addView(dot)
        }
    }

    private fun finishOnboarding() {
        amoApp.tokenManager.setOnboardingDone(true)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private class OnboardingAdapter(
        private val items: List<SlideItem>
    ) : RecyclerView.Adapter<OnboardingAdapter.Holder>() {

        class Holder(val binding: ItemOnboardingPageBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemOnboardingPageBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.binding.ivSlideImage.setImageResource(item.imageRes)
            holder.binding.tvSlideTitle.text = item.title
            holder.binding.tvSlideDesc.text = item.description
        }

        override fun getItemCount(): Int = items.size
    }
}
