package com.example.amocycle

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.amocycle.databinding.ActivityMainBinding
import com.example.amocycle.ui.dashboard.DashboardFragment
import com.example.amocycle.ui.pond.ManagePondsFragment
import com.example.amocycle.ui.profile.AboutFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentTab = TAB_HOME

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.fragmentContainer.setPadding(bars.left, bars.top, bars.right, 0)
            binding.bottomNavWrapper.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        binding.navPonds.setOnClickListener { selectTab(TAB_PONDS) }
        binding.navHome.setOnClickListener { selectTab(TAB_HOME) }
        binding.navProfile.setOnClickListener { selectTab(TAB_PROFILE) }

        val initialTab = savedInstanceState?.getInt(KEY_TAB, TAB_HOME) ?: TAB_HOME
        selectTab(initialTab)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, currentTab)
    }

    fun selectTab(tabIndex: Int) {
        currentTab = tabIndex
        val fragment: Fragment = when (tabIndex) {
            TAB_PONDS -> ManagePondsFragment()
            TAB_PROFILE -> AboutFragment()
            else -> DashboardFragment()
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()

        updateNavIndicator(tabIndex)
    }

    private fun updateNavIndicator(selected: Int) {
        val liftPx = -18f * resources.displayMetrics.density
        val boxes = listOf(binding.navPondsIconBox, binding.navHomeIconBox, binding.navProfileIconBox)
        boxes.forEachIndexed { idx, box ->
            val active = idx == selected
            if (active) {
                box.setBackgroundResource(R.drawable.bg_nav_active_circle)
                box.animate().translationY(liftPx).setDuration(160).start()
            } else {
                box.background = null
                box.animate().translationY(0f).setDuration(160).start()
            }
        }
    }

    companion object {
        const val TAB_PONDS = 0
        const val TAB_HOME = 1
        const val TAB_PROFILE = 2
        private const val KEY_TAB = "selected_tab"
    }
}
