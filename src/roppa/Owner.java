package roppa;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Owner extends Pengguna {
    public Owner(String nama, String username, String password) {
        super(nama, username, password, Peran.OWNER);
    }

    public void kelolaAkun() {
        pastikanLogin();
        for (Pengguna akun : Pengguna.semuaAkun()) {
            if (akun == null) continue;
            System.out.printf("%d %s (%s) %s %s%n",
                akun.getIdPengguna(),
                akun.getNama(),
                akun.getUsername(),
                akun.getPeran(),
                labelStatusAktif(akun.isAktif()));
        }
    }

    public void aturHakAkses() {
        pastikanLogin();
        for (Pengguna akun : Pengguna.semuaAkun()) {
            if (akun == null) continue;
            System.out.printf("%s -> %s, %s%n",
                akun.getUsername(),
                akun.getPeran(),
                labelStatusAktif(akun.isAktif()));
        }
    }

    public void kelolaProduk() {
        pastikanLogin();
        for (Produk item : Produk.semuaProduk()) {
            if (item == null) continue;
            System.out.printf("#%d %s [%s] %,.0f - %s%n",
                item.getIdProduk(),
                item.getNamaProduk(),
                item.getKategori(),
                item.getHarga(),
                labelStatusAktif(item.isAktif()));
        }
    }

    public List<Pesanan> pantauPesananBerjalan() {
        pastikanLogin();
        List<Pesanan> hasil = new ArrayList<>();
        for (Pesanan pesanan : Pesanan.semuaPesanan()) {
            if (pesanan == null) continue;
            StatusPesanan status = pesanan.getStatusPesanan();
            if (status == StatusPesanan.BARU || status == StatusPesanan.DIPROSES) {
                hasil.add(pesanan);
            }
        }
        return hasil;
    }

    public List<Pesanan> lihatRiwayatPesanan(LocalDate[] periode, StatusPesanan status) {
        pastikanLogin();
        validasiPeriode(periode);
        List<Pesanan> hasil = new ArrayList<>();
        for (Pesanan pesanan : Pesanan.semuaPesanan()) {
            if (pesanan == null || pesanan.getWaktuPemesanan() == null) continue;
            LocalDate tanggalPesanan = pesanan.getWaktuPemesanan().toLocalDate();
            boolean dalamPeriode = !tanggalPesanan.isBefore(periode[0]) && !tanggalPesanan.isAfter(periode[1]);
            if (dalamPeriode && (status == null || pesanan.getStatusPesanan() == status)) {
                hasil.add(pesanan);
            }
        }
        return hasil;
    }

    private void validasiPeriode(LocalDate[] periode) {
        if (periode == null || periode.length != 2 || periode[0] == null || periode[1] == null) {
            throw new IllegalArgumentException("Periode harus berisi tanggal mulai dan tanggal selesai.");
        }
        if (periode[0].isAfter(periode[1])) {
            throw new IllegalArgumentException("Tanggal mulai tidak boleh melebihi tanggal selesai.");
        }
    }

    private String labelStatusAktif(boolean aktif) {
        return aktif ? "aktif" : "nonaktif";
    }

    private void pastikanLogin() {
        if (!sesiAktif()) {
            throw new IllegalStateException("Owner belum login.");
        }
    }
}