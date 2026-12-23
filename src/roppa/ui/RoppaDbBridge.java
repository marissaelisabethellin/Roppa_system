package roppa.ui;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import javafx.scene.control.Alert;
import roppa.KategoriProduk;
import roppa.Peran;
import roppa.StatusPesanan;
import roppa.db.LaporanDao;
import roppa.db.PenggunaDao;
import roppa.db.PesananDao;
import roppa.db.ProdukDao;

public final class RoppaDbBridge {

    private static final PenggunaDao PENGGUNA_DAO = new PenggunaDao();
    private static final ProdukDao PRODUK_DAO = new ProdukDao();
    private static final PesananDao PESANAN_DAO = new PesananDao();
    private static final LaporanDao LAPORAN_DAO = new LaporanDao();

    private RoppaDbBridge() {}

    public static PenggunaDao.HasilLogin login(String username, String password) {
        return PENGGUNA_DAO.autentikasi(username, password);
    }

    public static List<ProdukDao.ProdukItem> muatProdukAktif(boolean tampilkanAlert) {
        try {
            return PRODUK_DAO.ambilProdukAktif();
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat produk aktif", e);
            }
            return List.of();
        }
    }

    public static List<ProdukDao.ProdukItem> muatSemuaProduk(boolean tampilkanAlert) {
        try {
            return PRODUK_DAO.ambilSemuaProduk();
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat katalog produk", e);
            }
            return List.of();
        }
    }

    public static boolean tambahProduk(String nama, KategoriProduk kategori, long harga, boolean aktif) {
        try {
            PRODUK_DAO.tambahProduk(nama, kategori, harga, aktif);
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal menambah produk", e);
            return false;
        }
    }

    public static boolean ubahProduk(int idProduk, String nama, KategoriProduk kategori, long harga, boolean aktif) {
        try {
            PRODUK_DAO.ubahProduk(idProduk, nama, kategori, harga, aktif);
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal mengubah produk", e);
            return false;
        }
    }

    public static boolean ubahStatusProduk(int idProduk, boolean aktif) {
        try {
            PRODUK_DAO.ubahStatusAktif(idProduk, aktif);
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal mengubah status produk", e);
            return false;
        }
    }

    public static List<PenggunaDao.PenggunaRow> muatSemuaPengguna(boolean tampilkanAlert) {
        try {
            return PENGGUNA_DAO.ambilSemuaPengguna();
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat daftar pengguna", e);
            }
            return List.of();
        }
    }

    public static boolean tambahPengguna(String nama, String username, String password, Peran peran, boolean aktif) {
        try {
            PENGGUNA_DAO.tambahPengguna(nama, username, password, peran, aktif);
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal menambah pengguna", e);
            return false;
        }
    }

    public static boolean ubahPengguna(int idPengguna, Peran peran, boolean aktif) {
        try {
            PENGGUNA_DAO.ubahPeranDanStatus(idPengguna, peran, aktif);
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal mengubah peran/status akun", e);
            return false;
        }
    }

    public static boolean hapusPengguna(int idPengguna, int idPenggunaAktif) {
        try {
            PENGGUNA_DAO.hapusPengguna(idPengguna, idPenggunaAktif);
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal menghapus pengguna", e);
            return false;
        }
    }

    public static List<PesananDao.PesananRow> muatDaftarPesanan(boolean tampilkanAlert) {
        try {
            return PESANAN_DAO.ambilDaftarPesanan();
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat daftar pesanan", e);
            }
            return List.of();
        }
    }

    public static List<PesananDao.DetailPesananRow> muatDetailPesanan(int idPesanan, boolean tampilkanAlert) {
        try {
            return PESANAN_DAO.ambilDetailPesanan(idPesanan);
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat rincian pesanan", e);
            }
            return List.of();
        }
    }

    public static List<PesananDao.RiwayatStatusRow> muatSemuaRiwayat(boolean tampilkanAlert) {
        try {
            return PESANAN_DAO.ambilSemuaRiwayatStatus();
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat riwayat status", e);
            }
            return List.of();
        }
    }

    public static int simpanPesananBaru(String nomorPesanan, int idKasir, List<PesananDao.ItemPesananBaru> items) {
        try {
            return PESANAN_DAO.buatPesanan(nomorPesanan, idKasir, items);
        } catch (SQLException e) {
            alertDbError("Gagal menyimpan pesanan ke roppa_db", e);
            return -1;
        }
    }

    public static boolean perbaruiStatus(
        int idPesanan,
        StatusPesanan statusLama,
        StatusPesanan statusBaru,
        String keterangan,
        int idPengguna,
        boolean setBaristaJikaKosong
    ) {
        if (statusLama == null || statusBaru == null || !statusLama.bolehBertransisiKe(statusBaru)) {
            alertPeringatan("Transisi Tidak Valid",
                "Perubahan status " + statusLama + " -> " + statusBaru + " ditolak oleh aturan domain.");
            return false;
        }
        try {
            PESANAN_DAO.perbaruiStatusPesanan(
                idPesanan,
                statusLama.name(),
                statusBaru.name(),
                keterangan,
                idPengguna,
                setBaristaJikaKosong
            );
            return true;
        } catch (SQLException e) {
            alertDbError("Gagal memperbarui status pesanan", e);
            return false;
        }
    }

    public static List<LaporanDao.RiwayatPenjualanRow> muatRiwayatPenjualan(
        LocalDate mulai,
        LocalDate selesai,
        StatusPesanan statusFilter,
        boolean tampilkanAlert
    ) {
        try {
            return LAPORAN_DAO.ambilRiwayatPenjualan(mulai, selesai, statusFilter);
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat riwayat penjualan", e);
            }
            return List.of();
        }
    }

    public static List<LaporanDao.RingkasanProdukRow> muatRingkasanProduk(
        LocalDate mulai,
        LocalDate selesai,
        StatusPesanan statusFilter,
        boolean tampilkanAlert
    ) {
        try {
            return LAPORAN_DAO.ambilRingkasanPerProduk(mulai, selesai, statusFilter);
        } catch (SQLException e) {
            if (tampilkanAlert) {
                alertDbError("Gagal memuat ringkasan produk", e);
            }
            return List.of();
        }
    }

    public static void alertDbError(String judul, SQLException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Koneksi / Query MySQL Gagal");
        alert.setHeaderText(judul);
        alert.setContentText(
            "Pastikan layanan MySQL (roppa_db) aktif dan konfigurasi DbConfig benar.\nDetail: " + e.getMessage()
        );
        alert.showAndWait();
    }

    public static void alertPeringatan(String judul, String pesan) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(judul);
        alert.setHeaderText(null);
        alert.setContentText(pesan);
        alert.showAndWait();
    }
}