package roppa;

import java.time.LocalDateTime;

public class RiwayatStatus {
    private int idRiwayat;
    private StatusPesanan statusLama;
    private StatusPesanan statusBaru;
    private LocalDateTime waktuPerubahan;
    private String keterangan;
    private final Pesanan pesanan;
    private final Pengguna pelaku;

    private static int urutanId = 0;

    public RiwayatStatus(
        Pesanan pesanan,
        StatusPesanan statusLama,
        StatusPesanan statusBaru,
        String keterangan,
        Pengguna pelaku
    ) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan wajib diisi.");
        }
        if (statusBaru == null) {
            throw new IllegalArgumentException("Status baru wajib diisi.");
        }
        if (pelaku == null) {
            throw new IllegalArgumentException("Pelaku perubahan wajib diisi.");
        }
        this.pesanan = pesanan;
        this.idRiwayat = ++urutanId;
        this.statusLama = statusLama;
        this.statusBaru = statusBaru;
        this.waktuPerubahan = LocalDateTime.now();
        this.keterangan = (keterangan == null) ? "" : keterangan.trim();
        this.pelaku = pelaku;
    }

    public void simpan() {
        pesanan.tambahRiwayat(this);
    }

    public int getIdRiwayat() { return idRiwayat; }
    public StatusPesanan getStatusLama() { return statusLama; }
    public StatusPesanan getStatusBaru() { return statusBaru; }
    public LocalDateTime getWaktuPerubahan() { return waktuPerubahan; }
    public String getKeterangan() { return keterangan; }
    public Pesanan getPesanan() { return pesanan; }
    public Pengguna getPelaku() { return pelaku; }
}