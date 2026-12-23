package roppa;

import java.util.ArrayList;
import java.util.List;

public class Produk {
    private int idProduk;
    private String namaProduk;
    private KategoriProduk kategori;
    private double harga;
    private boolean aktif;

    private static final List<Produk> KATALOG = new ArrayList<>();
    private static int urutanId = 0;

    public Produk(String namaProduk, KategoriProduk kategori, double harga) {
        validasiNilai(namaProduk, kategori, harga);
        this.namaProduk = namaProduk.trim();
        this.kategori = kategori;
        this.harga = harga;
        this.aktif = true;
    }

    public void tambah() {
        validasiNilai(this.namaProduk, this.kategori, this.harga);
        if (idProduk != 0 || KATALOG.contains(this)) {
            throw new IllegalStateException("Produk sudah terdaftar.");
        }
        this.idProduk = ++urutanId;
        this.aktif = true;
        KATALOG.add(this);
    }

    public void ubah() {
        validasiNilai(this.namaProduk, this.kategori, this.harga);
        if (!KATALOG.contains(this)) {
            throw new IllegalStateException("Produk belum terdaftar.");
        }
    }

    public void nonaktifkan() {
        if (!KATALOG.contains(this)) {
            throw new IllegalStateException("Produk belum terdaftar.");
        }
        this.aktif = false;
    }

    public static List<Produk> semuaProduk() {
        return new ArrayList<>(KATALOG);
    }

    private static void validasiNilai(String namaProduk, KategoriProduk kategori, double harga) {
        if (namaProduk == null || namaProduk.isBlank()) {
            throw new IllegalArgumentException("Nama produk wajib diisi.");
        }
        if (kategori == null) {
            throw new IllegalArgumentException("Kategori produk wajib diisi.");
        }
        if (Double.isNaN(harga) || Double.isInfinite(harga) || harga <= 0) {
            throw new IllegalArgumentException("Harga harus lebih dari 0.");
        }
    }

    public int getIdProduk() { return idProduk; }
    public String getNamaProduk() { return namaProduk; }
    public void setNamaProduk(String namaProduk) {
        if (namaProduk == null || namaProduk.isBlank()) {
            throw new IllegalArgumentException("Nama produk wajib diisi.");
        }
        this.namaProduk = namaProduk.trim();
    }
    public KategoriProduk getKategori() { return kategori; }
    public void setKategori(KategoriProduk kategori) {
        if (kategori == null) {
            throw new IllegalArgumentException("Kategori produk wajib diisi.");
        }
        this.kategori = kategori;
    }
    public double getHarga() { return harga; }
    public void setHarga(double harga) {
        if (Double.isNaN(harga) || Double.isInfinite(harga) || harga <= 0) {
            throw new IllegalArgumentException("Harga harus lebih dari 0.");
        }
        this.harga = harga;
    }
    public boolean isAktif() { return aktif; }
}