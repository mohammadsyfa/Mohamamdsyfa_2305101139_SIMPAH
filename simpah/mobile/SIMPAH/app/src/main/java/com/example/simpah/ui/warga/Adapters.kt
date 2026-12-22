package com.example.simpah.ui.warga

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.simpah.data.Repo
import com.example.simpah.databinding.ItemBarisBinding
import com.example.simpah.databinding.ItemJadwalBinding
import com.example.simpah.model.Jadwal
import com.example.simpah.model.Penarikan
import com.example.simpah.model.Setoran
import com.example.simpah.model.Status
import com.example.simpah.util.formatBerat
import com.example.simpah.util.hariIniUtc
import com.example.simpah.util.formatRupiah

data class BarisItem(
    val id: String,
    val judul: String,
    val detail: String,
    val nilai: String,
    val status: String
)

fun Setoran.keBaris(tampilkanWarga: Boolean): BarisItem {
    val awalan = if (status == Status.SELESAI) "+ " else "≈ "
    val jemput = if (cara == "Dijemput") " • Dijemput" else ""
    return if (tampilkanWarga) {
        BarisItem(
            id,
            Repo.namaWarga(idWarga),
            "$jenisSampah • ${formatBerat(beratKg)} • $tanggal$jemput",
            awalan + formatRupiah(total),
            status
        )
    } else {
        BarisItem(
            id,
            jenisSampah,
            "${formatBerat(beratKg)} • $tanggal$jemput",
            awalan + formatRupiah(total),
            status
        )
    }
}

fun Penarikan.keBaris(tampilkanWarga: Boolean): BarisItem {
    val judul = if (tampilkanWarga) Repo.namaWarga(idWarga) else "Penarikan saldo"
    val detail = if (tampilkanWarga) "Penarikan • $tanggal" else tanggal
    return BarisItem(id, judul, detail, "- " + formatRupiah(jumlah), status)
}

private fun warnaStatus(status: String): Int = Color.parseColor(
    when (status) {
        Status.MENUNGGU -> "#EF6C00"
        Status.SELESAI, Status.DISETUJUI -> "#2E7D32"
        Status.DITOLAK -> "#C62828"
        else -> "#757575"
    }
)

class BarisAdapter(
    private var data: List<BarisItem>,
    private val onClick: ((BarisItem) -> Unit)? = null
) : RecyclerView.Adapter<BarisAdapter.VH>() {

    class VH(val b: ItemBarisBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(baru: List<BarisItem>) {
        data = baru
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemBarisBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = data[position]
        holder.b.tvJudul.text = item.judul
        holder.b.tvDetail.text = item.detail
        holder.b.tvNilai.text = item.nilai
        holder.b.tvStatus.text = item.status
        holder.b.tvStatus.visibility = if (item.status.isEmpty()) View.GONE else View.VISIBLE
        holder.b.tvStatus.setTextColor(warnaStatus(item.status))
        holder.b.root.setOnClickListener { onClick?.invoke(item) }
    }

    override fun getItemCount() = data.size
}

class JadwalAdapter(
    private var data: List<Jadwal>,
    private val tandaiLewat: Boolean = false,
    private val onClick: ((Jadwal) -> Unit)? = null
) : RecyclerView.Adapter<JadwalAdapter.VH>() {

    class VH(val b: ItemJadwalBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(baru: List<Jadwal>) {
        data = baru
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemJadwalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = data[position]
        val lewat = tandaiLewat && item.waktu > 0L && item.waktu < hariIniUtc()
        holder.b.tvTanggal.text = item.tanggal
        holder.b.tvTanggal.setTextColor(Color.parseColor(if (lewat) "#9E9E9E" else "#2E7D32"))
        holder.b.tvLokasi.text = item.lokasi
        holder.b.tvKeterangan.text =
            if (lewat) item.keterangan + " • Sudah lewat" else item.keterangan
        holder.b.root.setOnClickListener { onClick?.invoke(item) }
    }

    override fun getItemCount() = data.size
}
