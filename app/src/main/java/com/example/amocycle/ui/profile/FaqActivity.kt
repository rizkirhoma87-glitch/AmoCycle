package com.example.amocycle.ui.profile

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.amocycle.R
import com.example.amocycle.databinding.ActivityFaqBinding
import com.example.amocycle.databinding.ItemFaqBinding

class FaqActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFaqBinding
    private lateinit var adapter: FaqAdapter

    private data class FaqItem(
        val category: String,
        val question: String,
        val answer: String,
        var expanded: Boolean = false
    )

    private val allItems = listOf(
        FaqItem(
            category = "Monitoring",
            question = "Bagaimana cara kerja pemantauan AmoCycle?",
            answer = "Data TAN, pH, dan suhu air kolam dicatat ke server Laravel AmoCycle dan disimpan di database MySQL. Backend menghitung kadar amonia bebas (NH3) secara otomatis dengan rumus kesetimbangan Emerson dan memperbarui status kolam.",
            expanded = true
        ),
        FaqItem(
            category = "Kualitas Air",
            question = "Apa arti status air Aman, Waspada, dan Bahaya?",
            answer = "Status ditentukan berdasarkan ambang batas resmi NH3 pada backend: Aman jika NH3 di bawah 0,02 mg/L, Waspada jika mencapai 0,02 mg/L hingga di bawah 0,05 mg/L, dan Bahaya jika NH3 mencapai 0,05 mg/L atau lebih."
        ),
        FaqItem(
            category = "Monitoring",
            question = "Apakah saya perlu memasukkan data sensor secara manual?",
            answer = "Tidak. Pemilik tambak cukup memantau nilai TAN, pH, suhu, dan NH3 dari Dashboard atau Detail Kolam. Nilai parameter diperbarui oleh sistem backend secara berkala."
        ),
        FaqItem(
            category = "Kelola Kolam",
            question = "Bagaimana cara menambah, mengubah, atau menghapus data kolam?",
            answer = "Buka tab Kelola Kolam di menu bawah untuk menambah kolam baru lewat tombol + Tambah. Untuk mengubah atau menghapus kolam, buka Detail Kolam lalu pilih ikon edit atau hapus di pojok kanan atas."
        ),
        FaqItem(
            category = "Monitoring",
            question = "Mengapa waktu pembaruan terakhir tidak berubah?",
            answer = "Pastikan server backend Laravel dan scheduler simulasi sensor sedang aktif, serta koneksi jaringan ponsel ke server berjalan lancar. Tarik layar ke bawah pada Dashboard untuk memuat ulang data."
        ),
        FaqItem(
            category = "Kelola Kolam",
            question = "Apa yang terjadi setelah saya menekan Tandai Sudah Ditangani?",
            answer = "Konfirmasi Anda menutup peringatan aktif kolam tersebut, mencatat riwayat penanganan beserta perkiraan volume limbah ke database, dan mengarahkan kondisi simulasi kembali ke batas normal."
        )
    )

    private var selectedCategory = "Semua"
    private var searchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFaqBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.faqRoot) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        adapter = FaqAdapter()
        binding.rvFaq.layoutManager = LinearLayoutManager(this)
        binding.rvFaq.adapter = adapter
        binding.btnBackFaq.setOnClickListener { finish() }

        setupCategoryChips()
        binding.etSearchFaq.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString().orEmpty()
                filterFaq()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        filterFaq()
    }

    private fun setupCategoryChips() {
        val chips = mapOf(
            binding.chipFaqAll to "Semua",
            binding.chipFaqMonitoring to "Monitoring",
            binding.chipFaqQuality to "Kualitas Air",
            binding.chipFaqPonds to "Kelola Kolam"
        )
        chips.forEach { (view, category) ->
            view.setOnClickListener {
                selectedCategory = category
                updateChipUi(chips.keys.toList(), view)
                filterFaq()
            }
        }
    }

    private fun updateChipUi(allChips: List<TextView>, activeChip: TextView) {
        allChips.forEach { chip ->
            val active = chip == activeChip
            chip.setBackgroundResource(if (active) R.drawable.bg_chip_active else R.drawable.bg_chip_inactive)
            chip.setTextColor(ContextCompat.getColor(this, if (active) R.color.white else R.color.amo_text_primary))
        }
    }

    private fun filterFaq() {
        val q = searchQuery.trim().lowercase()
        val filtered = allItems.filter { item ->
            val matchCat = selectedCategory == "Semua" || item.category == selectedCategory
            val matchQuery = q.isEmpty() ||
                item.question.lowercase().contains(q) ||
                item.answer.lowercase().contains(q)
            matchCat && matchQuery
        }
        adapter.submitList(filtered)
    }

    private class FaqAdapter : RecyclerView.Adapter<FaqAdapter.Holder>() {

        private val items = mutableListOf<FaqItem>()

        fun submitList(list: List<FaqItem>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        class Holder(val binding: ItemFaqBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val binding = ItemFaqBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return Holder(binding)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            val b = holder.binding
            b.tvFaqQuestion.text = item.question
            b.tvFaqAnswer.text = item.answer
            b.tvFaqAnswer.visibility = if (item.expanded) View.VISIBLE else View.GONE
            b.ivFaqChevron.rotation = if (item.expanded) 180f else 0f

            b.root.setOnClickListener {
                item.expanded = !item.expanded
                notifyItemChanged(holder.bindingAdapterPosition)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
