package roppa.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import roppa.StatusPesanan;

public class PesananDao {

    public record PesananRow(
        int idPesanan,
        String nomorPesanan,
        String statusPesanan,
        int idKasir,
        Integer idBarista,
        String waktuPemesanan,
        String waktuDiubah
    ) {}

    public record DetailPesananRow(
        int idDetail,
        int idProduk,
        String namaProduk,
        String kategori,
        int jumlah,
        long hargaSatuan,
        String catatan
    ) {}

    public record ItemPesananBaru(
        int idProduk,
        String namaProduk,
        int jumlah,
        long hargaSatuan,
        String catatan
    ) {}

    public record RiwayatStatusRow(
        int idRiwayat,
        int idPesanan,
        int idPengguna,
        String namaPengguna,
        String statusLama,
        String statusBaru,
        String keterangan,
        String waktuPerubahan
    ) {}

    public List<PesananRow> ambilDaftarPesanan() throws SQLException {
        String sql = """
            SELECT idPesanan, nomorPesanan, statusPesanan, idKasir, idBarista, waktuPemesanan, waktuDiubah
            FROM pesanan
            ORDER BY idPesanan DESC
            """;

        List<PesananRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int barRaw = rs.getInt("idBarista");
                Integer idBarista = rs.wasNull() ? null : barRaw;
                hasil.add(new PesananRow(
                    rs.getInt("idPesanan"),
                    safeString(rs.getString("nomorPesanan"), "-"),
                    safeString(rs.getString("statusPesanan"), "BARU"),
                    rs.getInt("idKasir"),
                    idBarista,
                    formatTimestamp(rs.getObject("waktuPemesanan")),
                    formatTimestamp(rs.getObject("waktuDiubah"))
                ));
            }
        }
        return hasil;
    }

    public List<DetailPesananRow> ambilDetailPesanan(int idPesanan) throws SQLException {
        String sql = """
            SELECT d.idDetail, d.idProduk,
                   COALESCE(pr.namaProduk, d.barItem, 'Item') AS namaProduk,
                   COALESCE(pr.kategori, 'MINUMAN') AS kategori,
                   d.jumlah, d.hargaSatuan, COALESCE(d.catatan, '') AS catatan
            FROM detail_pesanan d
            LEFT JOIN produk pr ON pr.idProduk = d.idProduk
            WHERE d.idPesanan = ?
            ORDER BY d.idDetail ASC
            """;
        List<DetailPesananRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new DetailPesananRow(
                        rs.getInt("idDetail"),
                        rs.getInt("idProduk"),
                        rs.getString("namaProduk"),
                        safeString(rs.getString("kategori"), "MINUMAN"),
                        rs.getInt("jumlah"),
                        Math.round(rs.getDouble("hargaSatuan")),
                        rs.getString("catatan")
                    ));
                }
            }
        }
        return hasil;
    }

    public List<RiwayatStatusRow> ambilRiwayatStatus(int idPesanan) throws SQLException {
        String sql = """
            SELECT r.idRiwayat, r.idPesanan, r.idPengguna, p.nama AS namaPengguna,
                   r.statusLama, r.statusBaru, r.keterangan, r.waktuPerubahan
            FROM riwayat_status r
            LEFT JOIN pengguna p ON p.idPengguna = r.idPengguna
            WHERE r.idPesanan = ?
            ORDER BY r.idRiwayat DESC
            """;

        List<RiwayatStatusRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPesanan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idPengguna = rs.getInt("idPengguna");
                    String nama = safeString(rs.getString("namaPengguna"), "ID #" + idPengguna);
                    hasil.add(new RiwayatStatusRow(
                        rs.getInt("idRiwayat"),
                        rs.getInt("idPesanan"),
                        idPengguna,
                        nama,
                        safeString(rs.getString("statusLama"), "-"),
                        safeString(rs.getString("statusBaru"), "-"),
                        safeString(rs.getString("keterangan"), "-"),
                        formatTimestamp(rs.getObject("waktuPerubahan"))
                    ));
                }
            }
        }
        return hasil;
    }

    public List<RiwayatStatusRow> ambilSemuaRiwayatStatus() throws SQLException {
        String sql = """
            SELECT r.idRiwayat, r.idPesanan, r.idPengguna, p.nama AS namaPengguna,
                   r.statusLama, r.statusBaru, r.keterangan, r.waktuPerubahan
            FROM riwayat_status r
            LEFT JOIN pengguna p ON p.idPengguna = r.idPengguna
            ORDER BY r.idRiwayat DESC
            """;
        List<RiwayatStatusRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idPengguna = rs.getInt("idPengguna");
                hasil.add(new RiwayatStatusRow(
                    rs.getInt("idRiwayat"),
                    rs.getInt("idPesanan"),
                    idPengguna,
                    safeString(rs.getString("namaPengguna"), "ID #" + idPengguna),
                    safeString(rs.getString("statusLama"), "-"),
                    safeString(rs.getString("statusBaru"), "-"),
                    safeString(rs.getString("keterangan"), "-"),
                    formatTimestamp(rs.getObject("waktuPerubahan"))
                ));
            }
        }
        return hasil;
    }

    public int buatPesanan(String nomorPesanan, int idKasir, List<ItemPesananBaru> items) throws SQLException {
        if (nomorPesanan == null || nomorPesanan.isBlank()) {
            throw new SQLException("Nomor pesanan wajib diisi.");
        }
        if (items == null || items.isEmpty()) {
            throw new SQLException("Pesanan harus memiliki minimal 1 item.");
        }

        String insertPesanan = """
            INSERT INTO pesanan (nomorPesanan, statusPesanan, idKasir, idBarista)
            VALUES (?, 'BARU', ?, NULL)
            """;
        String insertDetail = """
            INSERT INTO detail_pesanan (idPesanan, idProduk, jumlah, hargaSatuan, catatan, barItem)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = DbConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int idPesanan;
                try (PreparedStatement ps = conn.prepareStatement(insertPesanan, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nomorPesanan.trim());
                    ps.setInt(2, idKasir);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan ID pesanan baru.");
                        }
                        idPesanan = keys.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(insertDetail)) {
                    for (ItemPesananBaru item : items) {
                        if (item.jumlah() <= 0 || item.hargaSatuan() <= 0) {
                            throw new SQLException("Jumlah dan harga item harus lebih dari 0.");
                        }
                        ps.setInt(1, idPesanan);
                        ps.setInt(2, item.idProduk());
                        ps.setInt(3, item.jumlah());
                        ps.setDouble(4, item.hargaSatuan());
                        ps.setString(5, item.catatan() == null ? "" : item.catatan().trim());
                        ps.setString(6, item.namaProduk());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
                return idPesanan;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void perbaruiStatusPesanan(
        int idPesanan,
        String statusLama,
        String statusBaru,
        String keterangan,
        int idPengguna,
        boolean setBaristaJikaKosong
    ) throws SQLException {
        StatusPesanan lamaEnum = StatusPesanan.dariNamaAman(statusLama, StatusPesanan.BARU);
        StatusPesanan baruEnum = StatusPesanan.dariNamaAman(statusBaru, null);
        if (baruEnum == null || !lamaEnum.bolehBertransisiKe(baruEnum)) {
            throw new SQLException("Transisi status tidak valid: " + statusLama + " -> " + statusBaru);
        }

        String updateSql = setBaristaJikaKosong
            ? """
              UPDATE pesanan
              SET statusPesanan = ?,
                  idBarista = COALESCE(idBarista, ?)
              WHERE idPesanan = ?
              """
            : """
              UPDATE pesanan
              SET statusPesanan = ?
              WHERE idPesanan = ?
              """;

        String insertSql = """
            INSERT INTO riwayat_status (idPesanan, idPengguna, statusLama, statusBaru, keterangan)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection conn = DbConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                    ps.setString(1, baruEnum.name());
                    if (setBaristaJikaKosong) {
                        ps.setInt(2, idPengguna);
                        ps.setInt(3, idPesanan);
                    } else {
                        ps.setInt(2, idPesanan);
                    }
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        throw new SQLException("Pesanan #" + idPesanan + " tidak ditemukan.");
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    ps.setInt(1, idPesanan);
                    ps.setInt(2, idPengguna);
                    ps.setString(3, lamaEnum.name());
                    ps.setString(4, baruEnum.name());
                    String note = (keterangan == null || keterangan.isBlank())
                        ? "Perubahan status ke " + baruEnum.name()
                        : keterangan.trim();
                    ps.setString(5, note);
                    ps.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private String safeString(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val;
    }

    private String formatTimestamp(Object val) {
        if (val == null) return "-";
        if (val instanceof Timestamp ts) return ts.toString();
        return val.toString();
    }
}