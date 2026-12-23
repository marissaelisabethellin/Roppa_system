package roppa;

public class DetailPesanan {
    private int idDetail;
    private int jumlah;
    private double hargaSatuan;
    private String catatan;
    private Produk produk;
    private BarItem barItem;

    private static int urutanId = 0;

    public DetailPesanan(Produk produk, int jumlah) {
        if (produk == null) {
            throw new IllegalArgumentException("Produk wajib diisi.");
        }
        if (!produk.isAktif()) {
            throw new IllegalArgumentException("Produk tidak aktif.");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0.");
        }
        this.idDetail = ++urutanId;
        this.produk = produk;
        this.jumlah = jumlah;
        this.hargaSatuan = produk.getHarga();
        this.catatan = "";
        this.barItem = new BarItem(produk);
    }

    public double hitungSubtotal() {
        return jumlah * hargaSatuan;
    }

    public int getIdDetail() { return idDetail; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0.");
        }
        this.jumlah = jumlah;
    }
    public double getHargaSatuan() { return hargaSatuan; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) {
        this.catatan = (catatan == null) ? "" : catatan.trim();
    }
    public Produk getProduk() { return produk; }
    public BarItem getBarItem() { return barItem; }
}