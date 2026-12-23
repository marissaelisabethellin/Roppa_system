package roppa;

import java.util.Objects;

public class BarItem {
    private final String namaItem;
    private final KategoriProduk kategori;

    public BarItem(Produk produk) {
        Produk sumber = Objects.requireNonNull(produk, "Produk tidak boleh null.");
        this.namaItem = sumber.getNamaProduk();
        this.kategori = sumber.getKategori();
    }

    public String getNamaItem() { return namaItem; }
    public KategoriProduk getKategori() { return kategori; }
}