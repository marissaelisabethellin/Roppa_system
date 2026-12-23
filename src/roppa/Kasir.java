package roppa;

import java.util.ArrayList;
import java.util.List;

public class Kasir extends Pengguna {
    public Kasir(String nama, String username, String password) {
        super(nama, username, password, Peran.KASIR);
    }

    public Pesanan inputPesanan() {
        pastikanLogin();
        return new Pesanan(this);
    }

    public void pilihProduk(Pesanan pesanan, Produk produk, int jumlah) {
        pastikanLogin();
        if (produk == null || !produk.isAktif()) {
            throw new IllegalArgumentException("Produk tidak tersedia.");
        }
        pesanan.tambahDetail(new DetailPesanan(produk, jumlah));
    }

    public void ubahJumlah(Pesanan pesanan, DetailPesanan detail, int jumlah) {
        pastikanLogin();
        pesanan.ubahJumlah(detail, jumlah);
    }

    public void hapusProduk(Pesanan pesanan, DetailPesanan detail) {
        pastikanLogin();
        pesanan.hapusDetail(detail);
    }

    public void batalkanInput(Pesanan pesanan) {
        pastikanLogin();
        if (Pesanan.sudahTercatat(pesanan)) {
            throw new IllegalStateException("Pesanan sudah diteruskan ke antrean; gunakan batalkanPesanan().");
        }
        List<DetailPesanan> rincian = new ArrayList<>(pesanan.getDaftarDetail());
        for (DetailPesanan detail : rincian) {
            pesanan.hapusDetail(detail);
        }
    }

    public void konfirmasiPesanan(Pesanan pesanan) {
        pastikanLogin();
        pesanan.konfirmasi();
        teruskanKeAntrean(pesanan);
    }

    public void teruskanKeAntrean(Pesanan pesanan) {
        pastikanLogin();
        if (!pesanan.validasi() || !pesanan.isTerkonfirmasi()) {
            throw new IllegalStateException("Pesanan tidak valid dan tidak dapat diteruskan.");
        }
        if (Pesanan.sudahTercatat(pesanan)) {
            throw new IllegalStateException("Pesanan sudah diteruskan ke antrean.");
        }
        Pesanan.catat(pesanan);
    }

    public List<Pesanan> pantauStatus() {
        pastikanLogin();
        List<Pesanan> hasil = new ArrayList<>();
        for (Pesanan p : Pesanan.semuaPesanan()) {
            if (p.getKasir() == this) {
                hasil.add(p);
            }
        }
        return hasil;
    }

    public String verifikasiPesanan(Pesanan pesanan) {
        pastikanLogin();
        return pesanan.ringkasan();
    }

    public void batalkanPesanan(Pesanan pesanan, String alasan) {
        pastikanLogin();
        if (!pantauStatus().contains(pesanan)) {
            throw new IllegalArgumentException("Pesanan tidak ditemukan pada daftar status pesanan kasir ini.");
        }
        pesanan.ubahStatus(StatusPesanan.DIBATALKAN, this, alasan);
    }

    public void serahkanPesanan(Pesanan pesanan) {
        pastikanLogin();
        if (!pantauStatus().contains(pesanan)) {
            throw new IllegalArgumentException("Pesanan tidak ditemukan pada daftar status pesanan kasir ini.");
        }
        pesanan.ubahStatus(StatusPesanan.DISERAHKAN, this, "Diserahkan kepada pelanggan");
    }

    private void pastikanLogin() {
        if (!sesiAktif()) {
            throw new IllegalStateException("Kasir belum login.");
        }
    }
}