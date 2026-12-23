package roppa;

import java.util.ArrayList;
import java.util.List;

public class Barista extends Pengguna {
    public Barista(String nama, String username, String password) {
        super(nama, username, password, Peran.BARISTA);
    }

    public List<Pesanan> lihatAntrean() {
        pastikanLogin();
        List<Pesanan> antrean = new ArrayList<>();
        for (Pesanan p : Pesanan.semuaPesanan()) {
            StatusPesanan status = p.getStatusPesanan();
            if (status == StatusPesanan.BARU || status == StatusPesanan.DIPROSES) {
                antrean.add(p);
            }
        }
        return antrean;
    }

    public List<DetailPesanan> lihatRincian(Pesanan pesanan) {
        pastikanLogin();
        if (pesanan == null) {
            throw new IllegalArgumentException("Pesanan wajib diisi.");
        }
        return new ArrayList<>(pesanan.getDaftarDetail());
    }

    public void perbaruiStatus(Pesanan pesanan, StatusPesanan status) {
        pastikanLogin();
        pesanan.ubahStatus(status, this, "Status diperbarui oleh barista");
    }

    private void pastikanLogin() {
        if (!sesiAktif()) {
            throw new IllegalStateException("Barista belum login.");
        }
    }
}