package roppa.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import roppa.KategoriProduk;

public class ProdukDao {

    public record ProdukItem(
        int idProduk,
        String namaProduk,
        String kategori,
        long harga,
        boolean aktif
    ) {
        @Override
        public String toString() {
            return namaProduk + " (Rp " + String.format("%,d", harga).replace(',', '.') + ")";
        }
    }

    public List<ProdukItem> ambilSemuaProduk() throws SQLException {
        String sql = """
            SELECT idProduk, namaProduk, kategori, harga, aktif
            FROM produk
            ORDER BY idProduk ASC
            """;
        return queryProduk(sql, null);
    }

    public List<ProdukItem> ambilProdukAktif() throws SQLException {
        String sql = """
            SELECT idProduk, namaProduk, kategori, harga, aktif
            FROM produk
            WHERE aktif = ?
            ORDER BY namaProduk ASC
            """;
        return queryProduk(sql, 1);
    }

    public int tambahProduk(String namaProduk, KategoriProduk kategori, long harga, boolean aktif) throws SQLException {
        validasiInput(namaProduk, kategori, harga);
        String sql = """
            INSERT INTO produk (namaProduk, kategori, harga, aktif)
            VALUES (?, ?, ?, ?)
            """;
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, namaProduk.trim());
            ps.setString(2, kategori.name());
            ps.setDouble(3, harga);
            ps.setInt(4, aktif ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void ubahProduk(int idProduk, String namaProduk, KategoriProduk kategori, long harga, boolean aktif)
            throws SQLException {
        validasiInput(namaProduk, kategori, harga);
        String sql = """
            UPDATE produk
            SET namaProduk = ?, kategori = ?, harga = ?, aktif = ?
            WHERE idProduk = ?
            """;
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, namaProduk.trim());
            ps.setString(2, kategori.name());
            ps.setDouble(3, harga);
            ps.setInt(4, aktif ? 1 : 0);
            ps.setInt(5, idProduk);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Produk #" + idProduk + " tidak ditemukan.");
            }
        }
    }

    public void ubahStatusAktif(int idProduk, boolean aktif) throws SQLException {
        String sql = "UPDATE produk SET aktif = ? WHERE idProduk = ?";
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, aktif ? 1 : 0);
            ps.setInt(2, idProduk);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Produk #" + idProduk + " tidak ditemukan.");
            }
        }
    }

    public void hapusProduk(int idProduk) throws SQLException {
        String sql = "DELETE FROM produk WHERE idProduk = ?";
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProduk);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Produk #" + idProduk + " tidak ditemukan.");
            }
        }
    }

    private List<ProdukItem> queryProduk(String sql, Integer aktifFilter) throws SQLException {
        List<ProdukItem> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (aktifFilter != null) {
                ps.setInt(1, aktifFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String katRaw = rs.getString("kategori");
                    String kat = katRaw == null ? "MINUMAN" : katRaw.trim().toUpperCase(Locale.ROOT);
                    hasil.add(new ProdukItem(
                        rs.getInt("idProduk"),
                        rs.getString("namaProduk"),
                        kat,
                        Math.round(rs.getDouble("harga")),
                        rs.getBoolean("aktif")
                    ));
                }
            }
        }
        return hasil;
    }

    private void validasiInput(String namaProduk, KategoriProduk kategori, long harga) throws SQLException {
        if (namaProduk == null || namaProduk.isBlank()) {
            throw new SQLException("Nama produk wajib diisi.");
        }
        if (kategori == null) {
            throw new SQLException("Kategori produk wajib diisi.");
        }
        if (harga <= 0) {
            throw new SQLException("Harga produk harus lebih dari 0.");
        }
    }
}