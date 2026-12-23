package roppa.db;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import roppa.StatusPesanan;

public class LaporanDao {

    public record RiwayatPenjualanRow(
        int idPesanan,
        String nomorPesanan,
        String waktuPemesanan,
        String rincianItem,
        long totalHarga,
        String statusPesanan
    ) {}

    public record RingkasanProdukRow(
        int idProduk,
        String namaProduk,
        String kategori,
        long totalPorsi,
        long totalOmzet
    ) {}

    public List<RiwayatPenjualanRow> ambilRiwayatPenjualan(
        LocalDate tanggalMulai,
        LocalDate tanggalSelesai,
        StatusPesanan statusFilter
    ) throws SQLException {
        if (tanggalMulai != null && tanggalSelesai != null && tanggalMulai.isAfter(tanggalSelesai)) {
            throw new SQLException("Tanggal mulai tidak boleh melebihi tanggal selesai.");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT p.idPesanan,
                   p.nomorPesanan,
                   p.waktuPemesanan,
                   p.statusPesanan,
                   COALESCE(GROUP_CONCAT(
                       CONCAT(COALESCE(pr.namaProduk, d.barItem, 'Item'), ' x', d.jumlah)
                       ORDER BY d.idDetail SEPARATOR ', '
                   ), '-') AS rincianItem,
                   COALESCE(SUM(d.jumlah * d.hargaSatuan), 0) AS totalHarga
            FROM pesanan p
            LEFT JOIN detail_pesanan d ON d.idPesanan = p.idPesanan
            LEFT JOIN produk pr ON pr.idProduk = d.idProduk
            WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();
        if (tanggalMulai != null) {
            sql.append(" AND DATE(p.waktuPemesanan) >= ?");
            params.add(Date.valueOf(tanggalMulai));
        }
        if (tanggalSelesai != null) {
            sql.append(" AND DATE(p.waktuPemesanan) <= ?");
            params.add(Date.valueOf(tanggalSelesai));
        }
        if (statusFilter != null) {
            sql.append(" AND p.statusPesanan = ?");
            params.add(statusFilter.name());
        }

        sql.append("""
            GROUP BY p.idPesanan, p.nomorPesanan, p.waktuPemesanan, p.statusPesanan
            ORDER BY p.waktuPemesanan DESC, p.idPesanan DESC
            """);

        List<RiwayatPenjualanRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof Date d) {
                    ps.setDate(i + 1, d);
                } else {
                    ps.setString(i + 1, val.toString());
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new RiwayatPenjualanRow(
                        rs.getInt("idPesanan"),
                        rs.getString("nomorPesanan"),
                        formatTimestamp(rs.getObject("waktuPemesanan")),
                        rs.getString("rincianItem"),
                        Math.round(rs.getDouble("totalHarga")),
                        rs.getString("statusPesanan")
                    ));
                }
            }
        }
        return hasil;
    }

    public List<RingkasanProdukRow> ambilRingkasanPerProduk(
        LocalDate tanggalMulai,
        LocalDate tanggalSelesai,
        StatusPesanan statusFilter
    ) throws SQLException {
        if (tanggalMulai != null && tanggalSelesai != null && tanggalMulai.isAfter(tanggalSelesai)) {
            throw new SQLException("Tanggal mulai tidak boleh melebihi tanggal selesai.");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT COALESCE(pr.idProduk, 0) AS idProduk,
                   COALESCE(pr.namaProduk, d.barItem, 'Item') AS namaProduk,
                   COALESCE(pr.kategori, 'MINUMAN') AS kategori,
                   COALESCE(SUM(d.jumlah), 0) AS totalPorsi,
                   COALESCE(SUM(d.jumlah * d.hargaSatuan), 0) AS totalOmzet
            FROM detail_pesanan d
            JOIN pesanan p ON p.idPesanan = d.idPesanan
            LEFT JOIN produk pr ON pr.idProduk = d.idProduk
            WHERE p.statusPesanan <> 'DIBATALKAN'
            """);

        List<Object> params = new ArrayList<>();
        if (tanggalMulai != null) {
            sql.append(" AND DATE(p.waktuPemesanan) >= ?");
            params.add(Date.valueOf(tanggalMulai));
        }
        if (tanggalSelesai != null) {
            sql.append(" AND DATE(p.waktuPemesanan) <= ?");
            params.add(Date.valueOf(tanggalSelesai));
        }
        if (statusFilter != null) {
            sql.append(" AND p.statusPesanan = ?");
            params.add(statusFilter.name());
        }

        sql.append("""
            GROUP BY COALESCE(pr.idProduk, 0), COALESCE(pr.namaProduk, d.barItem, 'Item'), COALESCE(pr.kategori, 'MINUMAN')
            ORDER BY totalPorsi DESC, namaProduk ASC
            """);

        List<RingkasanProdukRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object val = params.get(i);
                if (val instanceof Date d) {
                    ps.setDate(i + 1, d);
                } else {
                    ps.setString(i + 1, val.toString());
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new RingkasanProdukRow(
                        rs.getInt("idProduk"),
                        rs.getString("namaProduk"),
                        rs.getString("kategori"),
                        rs.getLong("totalPorsi"),
                        Math.round(rs.getDouble("totalOmzet"))
                    ));
                }
            }
        }
        return hasil;
    }

    private String formatTimestamp(Object val) {
        if (val == null) return "-";
        if (val instanceof Timestamp ts) return ts.toString();
        return val.toString();
    }
}