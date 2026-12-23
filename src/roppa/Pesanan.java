package roppa;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Pesanan {
    private int idPesanan;
    private String nomorPesanan;
    private LocalDateTime waktuPemesanan;
    private LocalDateTime waktuDiubah;
    private StatusPesanan statusPesanan;
    private boolean terkonfirmasi;

    private final Kasir kasir;
    private Barista barista;
    private final List<DetailPesanan> daftarDetail = new ArrayList<>();
    private final List<RiwayatStatus> daftarRiwayat = new ArrayList<>();

    private static final List<Pesanan> PESANAN_TERCATAT = new ArrayList<>();
    private static int urutanId = 0;

    public Pesanan(Kasir kasir) {
        if (kasir == null) {
            throw new IllegalArgumentException("Kasir pembuat pesanan wajib diisi.");
        }
        LocalDateTime sekarang = LocalDateTime.now();
        this.idPesanan = ++urutanId;
        this.nomorPesanan = String.format("RP-%04d", idPesanan);
        this.waktuPemesanan = sekarang;
        this.waktuDiubah = sekarang;
        this.statusPesanan = StatusPesanan.BARU;
        this.kasir = kasir;
    }

    public void tambahDetail(DetailPesanan detail) {
        pastikanBisaDiubah();
        if (detail == null) {
            throw new IllegalArgumentException("Detail pesanan wajib diisi.");
        }
        daftarDetail.add(detail);
        perbaruiWaktuDiubah();
    }

    public void hapusDetail(DetailPesanan detail) {
        pastikanBisaDiubah();
        if (!daftarDetail.remove(detail)) {
            throw new IllegalArgumentException("Detail bukan bagian dari pesanan ini.");
        }
        perbaruiWaktuDiubah();
    }

    public void ubahJumlah(DetailPesanan detail, int jumlah) {
        pastikanBisaDiubah();
        if (!daftarDetail.contains(detail)) {
            throw new IllegalArgumentException("Detail bukan bagian dari pesanan ini.");
        }
        detail.setJumlah(jumlah);
        perbaruiWaktuDiubah();
    }

    public boolean validasi() {
        return !daftarDetail.isEmpty() && hitungTotal() > 0;
    }

    public boolean bisaDiubah() {
        return statusPesanan == StatusPesanan.BARU && !terkonfirmasi && !sudahTercatat(this);
    }

    public void konfirmasi() {
        if (!validasi()) {
            throw new IllegalStateException("Pesanan tidak valid: minimal satu detail dengan total lebih dari 0.");
        }
        this.terkonfirmasi = true;
        perbaruiWaktuDiubah();
    }

    public void ubahStatus(StatusPesanan status, Pengguna pelaku, String keterangan) {
        if (status == null) {
            throw new IllegalArgumentException("Status baru wajib diisi.");
        }
        if (pelaku == null) {
            throw new IllegalArgumentException("Pelaku perubahan wajib diisi.");
        }
        if (status == statusPesanan) {
            throw new IllegalStateException("Pesanan sudah berstatus " + status + ".");
        }
        if (!statusPesanan.bolehBertransisiKe(status)) {
            throw new IllegalStateException(
                "Transisi status tidak valid: " + statusPesanan + " -> " + status + "."
            );
        }
        if (pelaku instanceof Barista baristaPelaku) {
            this.barista = baristaPelaku;
        }
        StatusPesanan lama = this.statusPesanan;
        this.statusPesanan = status;
        perbaruiWaktuDiubah();
        new RiwayatStatus(this, lama, status, keterangan, pelaku).simpan();
    }

    public double hitungTotal() {
        double total = 0;
        for (DetailPesanan detail : daftarDetail) {
            total += detail.hitungSubtotal();
        }
        return total;
    }

    public String ringkasan() {
        StringBuilder sb = new StringBuilder();
        sb.append("Pesanan ").append(nomorPesanan).append(" [").append(statusPesanan).append("]\n");
        for (DetailPesanan detail : daftarDetail) {
            sb.append(String.format("%s x%d @%,.0f = %,.0f%n",
                detail.getProduk().getNamaProduk(),
                detail.getJumlah(),
                detail.getHargaSatuan(),
                detail.hitungSubtotal()));
        }
        sb.append(String.format("Total: %,.0f", hitungTotal()));
        return sb.toString();
    }

    public List<DetailPesanan> daftarMinuman() {
        return filter(KategoriProduk.MINUMAN);
    }

    public List<DetailPesanan> daftarKue() {
        return filter(KategoriProduk.KUE);
    }

    private List<DetailPesanan> filter(KategoriProduk kategori) {
        List<DetailPesanan> hasil = new ArrayList<>();
        for (DetailPesanan detail : daftarDetail) {
            if (detail.getProduk().getKategori() == kategori) {
                hasil.add(detail);
            }
        }
        return hasil;
    }

    private void pastikanBisaDiubah() {
        if (!bisaDiubah()) {
            throw new IllegalStateException("Pesanan berstatus " + statusPesanan + " dan tidak dapat diubah.");
        }
    }

    private void perbaruiWaktuDiubah() {
        this.waktuDiubah = LocalDateTime.now();
    }

    void tambahRiwayat(RiwayatStatus riwayat) {
        if (riwayat != null && !daftarRiwayat.contains(riwayat)) {
            daftarRiwayat.add(riwayat);
        }
    }

    static void catat(Pesanan pesanan) {
        if (pesanan != null && !PESANAN_TERCATAT.contains(pesanan)) {
            PESANAN_TERCATAT.add(pesanan);
        }
    }

    static boolean sudahTercatat(Pesanan pesanan) {
        return PESANAN_TERCATAT.contains(pesanan);
    }

    public static List<Pesanan> semuaPesanan() {
        return new ArrayList<>(PESANAN_TERCATAT);
    }

    public int getIdPesanan() { return idPesanan; }
    public String getNomorPesanan() { return nomorPesanan; }
    public LocalDateTime getWaktuPemesanan() { return waktuPemesanan; }
    public LocalDateTime getWaktuDiubah() { return waktuDiubah; }
    public StatusPesanan getStatusPesanan() { return statusPesanan; }
    public boolean isTerkonfirmasi() { return terkonfirmasi; }
    public Kasir getKasir() { return kasir; }
    public Barista getBarista() { return barista; }
    public void setBarista(Barista barista) { this.barista = barista; }
    public List<DetailPesanan> getDaftarDetail() { return Collections.unmodifiableList(daftarDetail); }
    public List<RiwayatStatus> getDaftarRiwayat() { return Collections.unmodifiableList(daftarRiwayat); }
}